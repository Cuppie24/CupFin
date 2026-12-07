package com.cuppie.cupfin.data.db

import android.content.Context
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
import androidx.room.Upsert
import com.cuppie.cupfin.data.Direction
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

fun TransactionEntity.toModel() = Tx(
    id, LocalDate.ofEpochDay(date), LocalTime.ofSecondOfDay(time.toLong()), title, categoryId, amount, Direction.valueOf(direction),
)

fun Tx.toEntity() = TransactionEntity(id, date.toEpochDay(), time.toSecondOfDay(), title, categoryId, amount, direction.name)

fun SubscriptionEntity.toModel() = Subscription(id, name, amount, dayOfMonth, categoryId, active)

fun Subscription.toEntity() = SubscriptionEntity(id, name, amount, dayOfMonth, categoryId, active)

@Dao
abstract class FinanceDao {
    /** Newest first; on the same minute the later entry wins. */
    @Query("SELECT * FROM transactions ORDER BY date DESC, time DESC, id DESC")
    abstract fun transactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM subscriptions ORDER BY id")
    abstract fun subscriptions(): Flow<List<SubscriptionEntity>>

    @Query("SELECT value FROM limits ORDER BY slot")
    abstract fun limits(): Flow<List<Long>>

    @Insert
    abstract suspend fun insert(t: TransactionEntity): Long

    @Upsert
    abstract suspend fun upsert(s: SubscriptionEntity): Long

    @Query("DELETE FROM subscriptions WHERE id = :id")
    abstract suspend fun deleteSubscription(id: Long)

    /** Steps a limit in SQL, so quick repeated taps never read a stale value. */
    @Query("UPDATE limits SET value = MAX(:min, value + :delta) WHERE slot = :slot")
    abstract suspend fun stepLimit(slot: Int, delta: Long, min: Long)

    @Query("SELECT COUNT(*) FROM limits")
    abstract suspend fun limitCount(): Int

    @Insert
    protected abstract suspend fun insertLimits(l: List<LimitEntity>)

    @Insert
    protected abstract suspend fun insertTransactions(t: List<TransactionEntity>)

    @Insert
    protected abstract suspend fun insertSubscriptions(s: List<SubscriptionEntity>)

    /** First launch: default limits plus (debug builds only) the demo data, in one transaction. */
    @Transaction
    open suspend fun seed(limits: List<Long>, transactions: List<TransactionEntity>, subscriptions: List<SubscriptionEntity>) {
        insertLimits(limits.mapIndexed { i, v -> LimitEntity(i, v) })
        insertTransactions(transactions)
        insertSubscriptions(subscriptions)
    }
}

@Database(
    entities = [TransactionEntity::class, SubscriptionEntity::class, LimitEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class CupFinDatabase : RoomDatabase() {
    abstract fun dao(): FinanceDao

    companion object {
        fun create(context: Context): CupFinDatabase =
            Room.databaseBuilder(context, CupFinDatabase::class.java, "cupfin.db").build()
    }
}
