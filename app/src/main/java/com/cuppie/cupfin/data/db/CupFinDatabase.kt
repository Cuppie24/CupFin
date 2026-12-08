package com.cuppie.cupfin.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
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
import com.cuppie.cupfin.data.Category
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.QuickTiles
import com.cuppie.cupfin.data.Subscription
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import com.cuppie.cupfin.data.Transaction as Tx

/**
 * One money movement. Dates and times are stored as plain numbers (epoch day, second of day) so
 * sorting and range filters stay cheap integer comparisons; the direction is stored by name.
 */
@Entity(tableName = "transactions", indices = [Index("date", "time")])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val date: Long,
    val time: Int,
    val title: String,
    val categoryId: String,
    val amount: Long,
    val direction: String,
    @ColumnInfo(defaultValue = "") val comment: String,
)

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val amount: Long,
    val dayOfMonth: Int,
    val categoryId: String,
    val active: Boolean,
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

fun TransactionEntity.toModel() = Tx(
    id, LocalDate.ofEpochDay(date), LocalTime.ofSecondOfDay(time.toLong()), title, categoryId, amount, Direction.valueOf(direction), comment,
)

fun Tx.toEntity() = TransactionEntity(id, date.toEpochDay(), time.toSecondOfDay(), title, categoryId, amount, direction.name, comment)

fun SubscriptionEntity.toModel() = Subscription(id, name, amount, dayOfMonth, categoryId, active)

fun Subscription.toEntity() = SubscriptionEntity(id, name, amount, dayOfMonth, categoryId, active)

fun CategoryEntity.toModel() = Category(id, name, icon, Direction.valueOf(direction), color)

fun Category.toEntity(position: Int) = CategoryEntity(id, name, icon, color, direction.name, position)

fun QuickTilesEntity.toModel() = QuickTiles(pins.split(',').filter { it.isNotEmpty() }, lastId, lastOn)

fun QuickTiles.toEntity(dir: Direction) = QuickTilesEntity(dir.name, pins.joinToString(","), lastId, lastOn)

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

    /** Steps a limit in SQL, so quick repeated taps never read a stale value. */
    @Query("UPDATE limits SET value = MAX(:min, value + :delta) WHERE slot = :slot")
    abstract suspend fun stepLimit(slot: Int, delta: Long, min: Long)

    @Query("SELECT COUNT(*) FROM limits")
    abstract suspend fun limitCount(): Int

    @Query("SELECT COUNT(*) FROM categories")
    abstract suspend fun categoryCount(): Int

    @Upsert
    abstract suspend fun upsertCategories(c: List<CategoryEntity>)

    @Upsert
    abstract suspend fun upsertQuickTiles(q: QuickTilesEntity)

    /** Transactions titled with a category's old name follow its rename (HANDOFF §12a). */
    @Query("UPDATE transactions SET title = :new WHERE categoryId = :id AND title = :old")
    abstract suspend fun renameTitles(id: String, old: String, new: String)

    @Transaction
    open suspend fun saveCategories(c: List<CategoryEntity>, renamed: Triple<String, String, String>?) {
        upsertCategories(c)
        if (renamed != null) renameTitles(renamed.first, renamed.second, renamed.third)
    }

    @Insert
    protected abstract suspend fun insertLimits(l: List<LimitEntity>)

    @Insert
    protected abstract suspend fun insertTransactions(t: List<TransactionEntity>)

    @Insert
    protected abstract suspend fun insertSubscriptions(s: List<SubscriptionEntity>)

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

    /** Удалить все данные (HANDOFF §12): everything goes, the catalogue and limits start over. */
    @Transaction
    open suspend fun wipe(limits: List<Long>, categories: List<CategoryEntity>) {
        clearTransactions()
        clearSubscriptions()
        clearLimits()
        clearCategories()
        clearQuickTiles()
        insertLimits(limits.mapIndexed { i, v -> LimitEntity(i, v) })
        upsertCategories(categories)
    }

    /** First launch: default limits plus (debug builds only) the demo data, in one transaction. */
    @Transaction
    open suspend fun seed(limits: List<Long>, transactions: List<TransactionEntity>, subscriptions: List<SubscriptionEntity>) {
        insertLimits(limits.mapIndexed { i, v -> LimitEntity(i, v) })
        insertTransactions(transactions)
        insertSubscriptions(subscriptions)
    }
}

@Database(
    entities = [TransactionEntity::class, SubscriptionEntity::class, LimitEntity::class, CategoryEntity::class, QuickTilesEntity::class],
    version = 2,
    exportSchema = true,
    // v2: transaction comments, editable categories, quick tiles.
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class CupFinDatabase : RoomDatabase() {
    abstract fun dao(): FinanceDao

    companion object {
        fun create(context: Context): CupFinDatabase =
            Room.databaseBuilder(context, CupFinDatabase::class.java, "cupfin.db").build()
    }
}
