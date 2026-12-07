package com.cuppie.cupfin.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalTime

/**
 * The single source of truth (HANDOFF §13): one transaction list, newest first, plus subscriptions
 * and limits. In memory for now; persistence comes in a later step.
 */
class FinanceStore(today: LocalDate, now: LocalTime = LocalTime.now()) {
    // Demo entries later today than "now" would be in the future: drop them.
    private val _transactions = MutableStateFlow(
        SampleData.transactions(today).filterNot { it.date == today && it.time > now },
    )
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    private val _subscriptions = MutableStateFlow(SampleData.subscriptions())
    val subscriptions: StateFlow<List<Subscription>> = _subscriptions.asStateFlow()

    /** Monthly limit per ring segment, in [Categories.ringSlots] order. */
    private val _limits = MutableStateFlow(SampleData.defaultLimits)
    val limits: StateFlow<List<Long>> = _limits.asStateFlow()

    private var nextId = (_transactions.value.maxOfOrNull { it.id } ?: 0) + 1

    /** Inserts by date and time (newest first) and returns the new id. */
    fun add(t: Transaction): Long {
        val tx = t.copy(id = nextId++)
        _transactions.update { list ->
            val at = list.indexOfFirst { it.date < tx.date || (it.date == tx.date && it.time <= tx.time) }
            if (at < 0) list + tx else list.toMutableList().apply { add(at, tx) }
        }
        return tx.id
    }

    fun setLimit(slot: Int, value: Long) = _limits.update { it.toMutableList().apply { set(slot, value) } }

    fun upsertSubscription(s: Subscription) = _subscriptions.update { list ->
        if (list.any { it.id == s.id }) list.map { if (it.id == s.id) s else it }
        else list + s.copy(id = (list.maxOfOrNull { it.id } ?: 0) + 1)
    }

    fun deleteSubscription(id: Long) = _subscriptions.update { list -> list.filterNot { it.id == id } }
}
