package com.cuppie.cupfin.data.db

import androidx.room.migration.Migration
import androidx.sqlite.execSQL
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

/** One monthly limit; [position] keeps the order they were added in. */
@Entity(tableName = "budget_limits")
data class LimitEntity(
    @PrimaryKey val categoryId: String,
    val value: Long,
    val position: Int,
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
    @ColumnInfo(defaultValue = "0") val hidden: Boolean = false,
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

fun AccountEntity.toModel() = Account(id, name, icon, start, main, hidden)

fun Account.toEntity() = AccountEntity(id, name, icon, start, main, hidden)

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

    @Query("SELECT * FROM budget_limits ORDER BY position")
    abstract fun limits(): Flow<List<LimitEntity>>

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

    @Insert
    protected abstract suspend fun insertAll(t: List<TransactionEntity>): List<Long>

    @Upsert
    protected abstract suspend fun upsertSubscriptions(s: List<SubscriptionEntity>)

    /** The recorded charges and the subscriptions' next dates, together; returns the new ids. */
    @Transaction
    open suspend fun recordCharges(charges: List<TransactionEntity>, subs: List<SubscriptionEntity>): List<Long> {
        val ids = insertAll(charges)
        upsertSubscriptions(subs)
        return ids
    }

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

    @Query("UPDATE transactions SET accountId = :to WHERE accountId = :from")
    protected abstract suspend fun moveTransactions(from: Long, to: Long)

    @Query("UPDATE subscriptions SET accountId = :to WHERE accountId = :from")
    protected abstract suspend fun moveSubscriptions(from: Long, to: Long)

    @Query("UPDATE templates SET accountId = :to WHERE accountId = :from")
    protected abstract suspend fun moveTemplates(from: Long, to: Long)

    @Query("DELETE FROM transfers WHERE (fromId = :a AND toId = :b) OR (fromId = :b AND toId = :a)")
    protected abstract suspend fun deleteTransfersBetween(a: Long, b: Long)

    @Query("UPDATE transfers SET fromId = :to WHERE fromId = :from")
    protected abstract suspend fun moveTransfersFrom(from: Long, to: Long)

    @Query("UPDATE transfers SET toId = :to WHERE toId = :from")
    protected abstract suspend fun moveTransfersTo(from: Long, to: Long)

    @Query("DELETE FROM transactions WHERE accountId = :id")
    protected abstract suspend fun deleteTransactionsOf(id: Long)

    @Query("DELETE FROM transfers WHERE fromId NOT IN (SELECT id FROM accounts) AND toId NOT IN (SELECT id FROM accounts)")
    protected abstract suspend fun deleteOrphanTransfers()

    /**
     * Перенести и удалить: everything of [source] moves to [target], transfers between the
     * two go, and [accounts] (the list without [source], with [target]'s new start) is saved.
     */
    @Transaction
    open suspend fun mergeAccount(source: Long, target: Long, accounts: List<AccountEntity>) {
        deleteTransfersBetween(source, target)
        moveTransfersFrom(source, target)
        moveTransfersTo(source, target)
        moveTransactions(source, target)
        moveSubscriptions(source, target)
        moveTemplates(source, target)
        deleteAccount(source)
        upsertAccounts(accounts)
    }

    /**
     * Удалить навсегда: the account and its operations go; transfers with an account that
     * still exists stay. Its subscriptions and templates move to [main], which [accounts] marks as main.
     */
    @Transaction
    open suspend fun deleteAccountForever(id: Long, main: Long, accounts: List<AccountEntity>) {
        deleteTransactionsOf(id)
        moveSubscriptions(id, main)
        moveTemplates(id, main)
        deleteAccount(id)
        deleteOrphanTransfers()
        upsertAccounts(accounts)
    }

    @Upsert
    abstract suspend fun upsertTemplate(t: TemplateEntity): Long

    @Query("UPDATE templates SET categoryId = :to WHERE categoryId = :from")
    abstract suspend fun moveTemplateCategory(from: String, to: String)

    @Query("DELETE FROM templates WHERE id = :id")
    abstract suspend fun deleteTemplate(id: Long)

    /** Steps a limit in SQL, so quick repeated taps never read a stale value. */
    @Query("UPDATE budget_limits SET value = MAX(:min, value + :delta) WHERE categoryId = :id")
    abstract suspend fun stepLimit(id: String, delta: Long, min: Long)

    /** A new limit goes to the end of the list. */
    @Query("INSERT OR REPLACE INTO budget_limits (categoryId, value, position) VALUES (:id, :value, (SELECT COALESCE(MAX(position), -1) + 1 FROM budget_limits))")
    abstract suspend fun addLimit(id: String, value: Long)

    @Query("DELETE FROM budget_limits WHERE categoryId = :id")
    abstract suspend fun deleteLimit(id: String)

    /** Accounts are never empty once the app has started, so none means a first launch. */
    @Query("SELECT COUNT(*) FROM accounts")
    abstract suspend fun accountCount(): Int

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
     * The category goes; its operations and subscriptions move to "Без категории" and keep
     * its id and name. Its monthly limit goes with it. [positions] is the catalogue without it.
     */
    @Transaction
    open suspend fun deleteCategory(id: String, name: String, noneTx: String, noneSub: String, positions: List<CategoryEntity>) {
        deleteCategoryRow(id)
        deleteLimit(id)
        orphanTransactions(id, noneTx, name)
        orphanSubscriptions(id, noneSub, name)
        upsertCategories(positions)
    }

    @Query("UPDATE transactions SET categoryId = :target, lostId = NULL, lostName = NULL WHERE categoryId = :none AND lostId IN (:lostIds)")
    protected abstract suspend fun relinkTransactions(none: String, lostIds: List<String>, target: String)

    @Query("UPDATE subscriptions SET categoryId = :target, lostId = NULL, lostName = NULL WHERE categoryId = :none AND lostId IN (:lostIds)")
    protected abstract suspend fun relinkSubscriptions(none: String, lostIds: List<String>, target: String)

    /** A new category takes back what a deleted one of that name left (Привязать). */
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
        limits: List<LimitEntity>,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        subscriptions: List<SubscriptionEntity>,
        transfers: List<TransferEntity>,
        templates: List<TemplateEntity>,
    ) {
        insertLimits(limits)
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

    @Query("DELETE FROM budget_limits")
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
     * Удалить все данные: everything goes, monthly limits too; the catalogue starts
     * over and one cash account remains.
     */
    @Transaction
    open suspend fun wipe(categories: List<CategoryEntity>) {
        clearTransactions()
        clearSubscriptions()
        clearTransfers()
        clearTemplates()
        clearAccounts()
        clearLimits()
        clearCategories()
        clearQuickTiles()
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

/**
 * v4: limits belong to categories instead of the seven ring places. The existing seven
 * keep their values and order; a ring category deleted before this drops its limit, as a deletion does now.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `budget_limits` (`categoryId` TEXT NOT NULL, `value` INTEGER NOT NULL, " +
                "`position` INTEGER NOT NULL, PRIMARY KEY(`categoryId`))",
        )
        connection.execSQL(
            "INSERT OR IGNORE INTO budget_limits (categoryId, value, position) " +
                "SELECT m.id, l.value, l.slot FROM limits l " +
                "JOIN (SELECT 0 AS s, 'food' AS id UNION ALL SELECT 1, 'taxi' UNION ALL SELECT 2, 'cafe' UNION ALL " +
                "SELECT 3, 'home' UNION ALL SELECT 4, 'net' UNION ALL SELECT 5, 'other' UNION ALL SELECT 6, 'fun') m ON m.s = l.slot " +
                "WHERE m.id IN (SELECT id FROM categories)",
        )
        connection.execSQL("DROP TABLE limits")
    }
}

/** v5: accounts can be hidden (the eye in Счета). */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE accounts ADD COLUMN `hidden` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v6: amounts in hundredths of a sum (two decimals after ","), so every stored amount is multiplied
 * by 100. A backup from an older version goes through this too when it is opened.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("UPDATE transactions SET amount = amount * 100")
        connection.execSQL("UPDATE subscriptions SET amount = amount * 100")
        connection.execSQL("UPDATE budget_limits SET value = value * 100")
        connection.execSQL("UPDATE accounts SET start = start * 100")
        connection.execSQL("UPDATE transfers SET amount = amount * 100")
        connection.execSQL("UPDATE templates SET amount = amount * 100")
    }
}

@Database(
    entities = [
        TransactionEntity::class, SubscriptionEntity::class, LimitEntity::class, CategoryEntity::class, QuickTilesEntity::class,
        AccountEntity::class, TransferEntity::class, TemplateEntity::class,
    ],
    version = 6,
    exportSchema = true,
    // v2: transaction comments, editable categories, quick tiles. v3: see V3Migration. v4: MIGRATION_3_4. v5: MIGRATION_4_5. v6: MIGRATION_5_6.
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3, spec = V3Migration::class)],
)
abstract class CupFinDatabase : RoomDatabase() {
    abstract fun dao(): FinanceDao

    companion object {
        fun create(context: Context): CupFinDatabase =
            Room.databaseBuilder(context, CupFinDatabase::class.java, "cupfin.db").addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6).build()
    }
}
