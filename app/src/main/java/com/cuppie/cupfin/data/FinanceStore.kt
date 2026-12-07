package com.cuppie.cupfin.data

import com.cuppie.cupfin.BuildConfig
import com.cuppie.cupfin.data.db.FinanceDao
import com.cuppie.cupfin.data.db.toEntity
import com.cuppie.cupfin.data.db.toModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/**
 * The single source of truth (HANDOFF §13): one transaction list, newest first, plus subscriptions
 * and limits, kept in Room and mirrored here as state for the screens.
 *
 * Writes go through one queue, so they reach the database in the order they were made. Subscription
 * edits also update the mirror at once, so a switch moves on the tap rather than a database round trip
 * later; the database then confirms the same value.
 */
class FinanceStore(private val dao: FinanceDao, scope: CoroutineScope, today: LocalDate, now: LocalTime = LocalTime.now()) {
    private val _transactions = MutableStateFlow<List<Transaction>?>(null)

    /** Emits only once the database has loaded, so nothing is ever computed from an empty placeholder. */
    val transactions: Flow<List<Transaction>> = _transactions.filterNotNull()

    /** The current list for one-off reads (empty until loaded). */
    val transactionsNow: List<Transaction> get() = _transactions.value.orEmpty()

    private val _subscriptions = MutableStateFlow<List<Subscription>>(emptyList())
    val subscriptions: StateFlow<List<Subscription>> = _subscriptions.asStateFlow()

    /** Monthly limit per ring segment, in [Categories.ringSlots] order. */
    private val _limits = MutableStateFlow(Categories.defaultLimits)
    val limits: StateFlow<List<Long>> = _limits.asStateFlow()

    private val writes = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            if (dao.limitCount() == 0) {
                if (BuildConfig.DEMO_DATA) {
                    // Demo entries later today than "now" would be in the future: drop them.
                    val demo = SampleData.transactions(today).filterNot { it.date == today && it.time > now }
                    dao.seed(Categories.defaultLimits, demo.map { it.toEntity() }, SampleData.subscriptions().map { it.toEntity() })
                } else {
                    dao.seed(Categories.defaultLimits, emptyList(), emptyList())
                }
            }
            // One consistent first snapshot; transactions last, since the screens wait for them.
            _subscriptions.value = dao.subscriptions().first().map { it.toModel() }
            _limits.value = dao.limits().first()
            _transactions.value = dao.transactions().first().map { it.toModel() }

            launch { dao.transactions().collect { list -> _transactions.value = list.map { it.toModel() } } }
            launch { dao.subscriptions().collect { list -> _subscriptions.value = list.map { it.toModel() } } }
            launch { dao.limits().collect { _limits.value = it } }
            for (write in writes) write()
        }
    }

    private fun write(block: suspend () -> Unit) {
        writes.trySend(block)
    }

    /** Saves a transaction and returns its new id once it is stored. */
    suspend fun add(t: Transaction): Long {
        val id = CompletableDeferred<Long>()
        write { id.complete(dao.insert(t.copy(id = 0).toEntity())) }
        return id.await()
    }

    /** Steps a limit by [delta], never below [min]; done in SQL so quick taps all count. */
    fun stepLimit(slot: Int, delta: Long, min: Long) = write { dao.stepLimit(slot, delta, min) }

    /** Id 0 adds a new subscription; any other id replaces that one. */
    fun upsertSubscription(s: Subscription) {
        if (s.id != 0L) _subscriptions.update { list -> list.map { if (it.id == s.id) s else it } }
        write { dao.upsert(s.toEntity()) }
    }

    fun deleteSubscription(id: Long) {
        _subscriptions.update { list -> list.filterNot { it.id == id } }
        write { dao.deleteSubscription(id) }
    }
}
