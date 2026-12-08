package com.cuppie.cupfin.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import com.cuppie.cupfin.data.Account
import com.cuppie.cupfin.data.CASH_NAME
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.QuickTiles
import com.cuppie.cupfin.data.Subscription
import com.cuppie.cupfin.data.Template
import com.cuppie.cupfin.data.Transfer
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import com.cuppie.cupfin.data.Transaction as Tx

/**
 * One expense or income. Dates and times are stored as plain numbers (epoch day, second of day) so
 * sorting and range filters stay cheap integer comparisons; the direction is stored by name.
 */
@Entity(tableName = "transactions", indices = [Index("date", "time")])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val date: Long,
    val time: Int,
    val categoryId: String,
    val amount: Long,
    val direction: String,
    @ColumnInfo(defaultValue = "") val comment: String,
    @ColumnInfo(defaultValue = "1") val accountId: Long,
    val lostId: String?,
    val lostName: String?,
)

/** [nextDate] is an epoch day; 0 = not worked out yet. */
@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val amount: Long,
    val dayOfMonth: Int,
    val categoryId: String,
    val active: Boolean,
    @ColumnInfo(defaultValue = "1") val accountId: Long,
    @ColumnInfo(defaultValue = "0") val nextDate: Long,
    val lostId: String?,
    val lostName: String?,
)

/** Monthly limit of one ring segment ([com.cuppie.cupfin.data.Categories.ringSlots] index). */
@Entity(tableName = "limits")
data class LimitEntity(
    @PrimaryKey val slot: Int,
    val value: Long,
)

/** One category of the catalogue; [position] orders each direction's list. */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,
    val color: Int,
    val direction: String,
    val position: Int,
)

/** The quick tiles of one direction; [pins] is a comma-separated list of category ids. */
@Entity(tableName = "quick_tiles")
data class QuickTilesEntity(
    @PrimaryKey val direction: String,
    val pins: String,
    val lastId: String?,
    val lastOn: Boolean,
)

/** Accounts in the order they were added. */
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val icon: String,
    val start: Long,
    val main: Boolean,
)

@Entity(tableName = "transfers", indices = [Index("date", "time")])
data class TransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val date: Long,
    val time: Int,
    val fromId: Long,
    val toId: Long,
    val amount: Long,
    val comment: String,
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val direction: String,
    val categoryId: String,
    val amount: Long,
    val accountId: Long,
    val comment: String,
    val used: Long,
)

fun TransactionEntity.toModel() = Tx(
    id, LocalDate.ofEpochDay(date), LocalTime.ofSecondOfDay(time.toLong()), categoryId, amount, Direction.valueOf(direction), comment,
    accountId, lostId, lostName,
)

fun Tx.toEntity() = TransactionEntity(
    id, date.toEpochDay(), time.toSecondOfDay(), categoryId, amount, direction.name, comment, accountId, lostId, lostName,
)

fun SubscriptionEntity.toModel() = Subscription(
    id, name, amount, dayOfMonth, categoryId, active, accountId, nextDate.takeIf { it != 0L }?.let(LocalDate::ofEpochDay), lostId, lostName,
)

fun Subscription.toEntity() = SubscriptionEntity(
    id, name, amount, dayOfMonth, categoryId, active, accountId, nextDate?.toEpochDay() ?: 0L, lostId, lostName,
)

fun CategoryEntity.toModel() = Category(id, name, icon, Direction.valueOf(direction), color)

fun Category.toEntity(position: Int) = CategoryEntity(id, name, icon, color, direction.name, position)

fun QuickTilesEntity.toModel() = QuickTiles(pins.split(',').filter { it.isNotEmpty() }, lastId, lastOn)

fun QuickTiles.toEntity(dir: Direction) = QuickTilesEntity(dir.name, pins.joinToString(","), lastId, lastOn)

fun AccountEntity.toModel() = Account(id, name, icon, start, main)

fun Account.toEntity() = AccountEntity(id, name, icon, start, main)

fun TransferEntity.toModel() = Transfer(id, LocalDate.ofEpochDay(date), LocalTime.ofSecondOfDay(time.toLong()), fromId, toId, amount, comment)

fun Transfer.toEntity() = TransferEntity(id, date.toEpochDay(), time.toSecondOfDay(), from, to, amount, comment)

fun TemplateEntity.toModel() = Template(id, name, Direction.valueOf(direction), categoryId, amount, accountId, comment, used)

fun Template.toEntity() = TemplateEntity(id, name, direction.name, categoryId, amount, accountId, comment, used)

/** The one account of a fresh install, a wipe and a database from before accounts. */
private val cashAccount = AccountEntity(1, CASH_NAME, "cash", 0, true)

@Dao
abstract class FinanceDao {
    /** Newest first; on the same minute the later entry wins. */
    @Query("SELECT * FROM transactions ORDER BY date DESC, time DESC, id DESC")
    abstract fun transactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM subscriptions ORDER BY id")
    abstract fun subscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT value FROM limits ORDER BY slot")
    abstract fun limits(): Flow<List<Long>>

    @Query("SELECT * FROM categories ORDER BY direction DESC, position")
    abstract fun categories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM quick_tiles")
    abstract fun quickTiles(): Flow<List<QuickTilesEntity>>

    @Query("SELECT * FROM accounts ORDER BY id")
    abstract fun accounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM transfers ORDER BY date DESC, time DESC, id DESC")
    abstract fun transfers(): Flow<List<TransferEntity>>

    @Query("SELECT * FROM templates ORDER BY id")
    abstract fun templates(): Flow<List<TemplateEntity>>

    @Insert
    abstract suspend fun insert(t: TransactionEntity): Long

    @Update
    abstract suspend fun update(t: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    abstract suspend fun deleteTransaction(id: Long)

    @Upsert
    abstract suspend fun upsert(s: SubscriptionEntity): Long

    @Query("DELETE FROM subscriptions WHERE id = :id")
    abstract suspend fun deleteSubscription(id: Long)

    @Upsert
    abstract suspend fun upsertAccount(a: AccountEntity): Long

    @Upsert
    abstract suspend fun upsertAccounts(a: List<AccountEntity>)

    @Query("DELETE FROM accounts WHERE id = :id")
    abstract suspend fun deleteAccount(id: Long)

    @Insert
    abstract suspend fun insertTransfer(t: TransferEntity): Long

    @Query("DELETE FROM transfers WHERE id = :id")
    abstract suspend fun deleteTransfer(id: Long)

    @Upsert
    abstract suspend fun upsertTemplate(t: TemplateEntity): Long

    @Query("DELETE FROM templates WHERE id = :id")
    abstract suspend fun deleteTemplate(id: Long)

    /** Steps a limit in SQL, so quick repeated taps never read a stale value. */
    @Query("UPDATE limits SET value = MAX(:min, value + :delta) WHERE slot = :slot")
    abstract suspend fun stepLimit(slot: Int, delta: Long, min: Long)

    @Query("SELECT COUNT(*) FROM limits")
    abstract suspend fun limitCount(): Int

    @Query("SELECT COUNT(*) FROM categories")
    abstract suspend fun categoryCount(): Int

    @Upsert
    abstract suspend fun upsertCategories(c: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    protected abstract suspend fun deleteCategoryRow(id: String)

    @Query("UPDATE transactions SET categoryId = :none, lostId = :id, lostName = :name WHERE categoryId = :id")
    protected abstract suspend fun orphanTransactions(id: String, none: String, name: String)

    @Query("UPDATE subscriptions SET categoryId = :none, lostId = :id, lostName = :name WHERE categoryId = :id")
    protected abstract suspend fun orphanSubscriptions(id: String, none: String, name: String)

    /**
     * HANDOFF §12b: the category goes; its operations and subscriptions move to "Без категории" and keep
     * its id and name. [positions] is the catalogue without it.
     */
    @Transaction
    open suspend fun deleteCategory(id: String, name: String, noneTx: String, noneSub: String, positions: List<CategoryEntity>) {
        deleteCategoryRow(id)
        orphanTransactions(id, noneTx, name)
        orphanSubscriptions(id, noneSub, name)
        upsertCategories(positions)
    }

    @Query("UPDATE transactions SET categoryId = :target, lostId = NULL, lostName = NULL WHERE categoryId = :none AND lostId IN (:lostIds)")
    protected abstract suspend fun relinkTransactions(none: String, lostIds: List<String>, target: String)

    @Query("UPDATE subscriptions SET categoryId = :target, lostId = NULL, lostName = NULL WHERE categoryId = :none AND lostId IN (:lostIds)")
    protected abstract suspend fun relinkSubscriptions(none: String, lostIds: List<String>, target: String)

    /** A new category takes back what a deleted one of that name left (HANDOFF §12b, Привязать). */
    @Transaction
    open suspend fun saveCategoryRelinked(positions: List<CategoryEntity>, noneTx: String, noneSub: String, lostIds: List<String>, target: String) {
        upsertCategories(positions)
        relinkTransactions(noneTx, lostIds, target)
        relinkSubscriptions(noneSub, lostIds, target)
    }

    @Upsert
    abstract suspend fun upsertQuickTiles(q: QuickTilesEntity)

    @Insert
    protected abstract suspend fun insertLimits(l: List<LimitEntity>)

    @Insert
    protected abstract suspend fun insertTransactions(t: List<TransactionEntity>)

    @Insert
    protected abstract suspend fun insertSubscriptions(s: List<SubscriptionEntity>)

    @Insert
    protected abstract suspend fun insertTransfers(t: List<TransferEntity>)

    @Insert
    protected abstract suspend fun insertTemplates(t: List<TemplateEntity>)

    /** First launch: default limits and one cash account, or (debug builds) the whole demo data set. */
    @Transaction
    open suspend fun seed(
        limits: List<Long>,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        subscriptions: List<SubscriptionEntity>,
        transfers: List<TransferEntity>,
        templates: List<TemplateEntity>,
    ) {
        insertLimits(limits.mapIndexed { i, v -> LimitEntity(i, v) })
        upsertAccounts(accounts.ifEmpty { listOf(cashAccount) })
        insertTransactions(transactions)
        insertSubscriptions(subscriptions)
        insertTransfers(transfers)
        insertTemplates(templates)
    }

    @Query("DELETE FROM transactions")
    protected abstract suspend fun clearTransactions()

    @Query("DELETE FROM subscriptions")
    protected abstract suspend fun clearSubscriptions()

    @Query("DELETE FROM limits")
    protected abstract suspend fun clearLimits()

    @Query("DELETE FROM categories")
    protected abstract suspend fun clearCategories()

    @Query("DELETE FROM quick_tiles")
    protected abstract suspend fun clearQuickTiles()

    @Query("DELETE FROM accounts")
    protected abstract suspend fun clearAccounts()

    @Query("DELETE FROM transfers")
    protected abstract suspend fun clearTransfers()

    @Query("DELETE FROM templates")
    protected abstract suspend fun clearTemplates()

    /**
     * Удалить все данные (HANDOFF §12c): everything goes; the catalogue and limits start over and one
     * cash account remains.
     */
    @Transaction
    open suspend fun wipe(limits: List<Long>, categories: List<CategoryEntity>) {
        clearTransactions()
        clearSubscriptions()
        clearTransfers()
        clearTemplates()
        clearAccounts()
        clearLimits()
        clearCategories()
        clearQuickTiles()
        insertLimits(limits.mapIndexed { i, v -> LimitEntity(i, v) })
        upsertCategories(categories)
        upsertAccounts(listOf(cashAccount))
    }
}

/**
 * v3: accounts, transfers and templates; operations and subscriptions get an account (the one cash
 * account that existing data moves to) and keep a deleted category's name; subscriptions remember
 * their next charge day; operations lose the store title the screens no longer show.
 */
@DeleteColumn(tableName = "transactions", columnName = "title")
class V3Migration : AutoMigrationSpec {
    override fun onPostMigrate(connection: SQLiteConnection) {
        connection.prepare("INSERT OR IGNORE INTO accounts (id, name, icon, start, main) VALUES (1, ?, 'cash', 0, 1)").use {
            it.bindText(1, CASH_NAME)
            it.step()
        }
    }
}

@Database(
    entities = [
        TransactionEntity::class, SubscriptionEntity::class, LimitEntity::class, CategoryEntity::class, QuickTilesEntity::class,
        AccountEntity::class, TransferEntity::class, TemplateEntity::class,
    ],
    version = 3,
    exportSchema = true,
    // v2: transaction comments, editable categories, quick tiles. v3: see V3Migration.
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3, spec = V3Migration::class)],
)
abstract class CupFinDatabase : RoomDatabase() {
    abstract fun dao(): FinanceDao

    companion object {
        fun create(context: Context): CupFinDatabase =
            Room.databaseBuilder(context, CupFinDatabase::class.java, "cupfin.db").build()
    }
}
