package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import java.time.LocalDate

/** Everything Главная shows for a period. Income never counts as spending (HANDOFF §9). */
data class HomeStats(
    /** The period's expenses. */
    val total: Long,
    /** The period's income. */
    val income: Long,
    /** Expenses per category id: the ring's Расходы side and the monthly limits (HANDOFF §12: a limit counts exactly its category). */
    val spentBy: Map<String, Long>,
    /** Income per category id (the ring's Доходы side). */
    val incomeBy: Map<String, Long>,
    /** The period's newest transactions of either direction, at most [RECENT], newest first (HANDOFF §8.5). */
    val recent: List<Transaction>,
    /** Days elapsed in the period, counting up to today, at least 1 (for "в среднем N в день"). */
    val days: Int,
    val isMonth: Boolean,
)

/** How many recent transactions Главная lists. */
const val RECENT = 5

/**
 * [transactions] must be sorted newest first (date, then time), as the store keeps them.
 */
fun homeStats(transactions: List<Transaction>, period: Period, today: LocalDate): HomeStats {
    val range = period.range(today)
    val spentBy = HashMap<String, Long>()
    val incomeBy = HashMap<String, Long>()
    var income = 0L
    var total = 0L
    val recent = ArrayList<Transaction>(RECENT)
    for (t in transactions) {
        if (t.date !in range) continue
        if (recent.size < RECENT) recent += t
        if (t.direction == Direction.In) {
            income += t.amount
            incomeBy[t.categoryId] = (incomeBy[t.categoryId] ?: 0L) + t.amount
        } else {
            total += t.amount
            spentBy[t.categoryId] = (spentBy[t.categoryId] ?: 0L) + t.amount
        }
    }
    val end = minOf(range.endExclusive, today.plusDays(1))
    return HomeStats(
        total = total,
        income = income,
        spentBy = spentBy,
        incomeBy = incomeBy,
        recent = recent,
        days = (end.toEpochDay() - range.start.toEpochDay()).toInt().coerceAtLeast(1),
        isMonth = period is Period.Month,
    )
}

/** Monthly spending against limits always refers to the current month (HANDOFF §12). */
fun monthSpending(transactions: List<Transaction>, today: LocalDate): HomeStats =
    homeStats(transactions, defaultPeriod(today), today)
