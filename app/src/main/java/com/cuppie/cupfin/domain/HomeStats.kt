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
    /** Today's transactions of either direction, newest first, whatever the period (HANDOFF §8.5). */
    val today: List<Transaction>,
    /** Today's net: income − spending. */
    val todayNet: Long,
    /** Days elapsed in the period, counting up to today, at least 1 (for "в среднем N в день"). */
    val days: Int,
    val isMonth: Boolean,
)

/**
 * [transactions] must be sorted newest first (date, then time), as the store keeps them.
 */
fun homeStats(transactions: List<Transaction>, period: Period, today: LocalDate): HomeStats {
    val range = period.range(today)
    val spentBy = HashMap<String, Long>()
    val incomeBy = HashMap<String, Long>()
    var income = 0L
    var total = 0L
    val todays = ArrayList<Transaction>()
    var todayNet = 0L
    for (t in transactions) {
        if (t.date == today) {
            todays += t
            todayNet += if (t.direction == Direction.In) t.amount else -t.amount
        }
        if (t.date !in range) continue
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
        today = todays,
        todayNet = todayNet,
        days = (end.toEpochDay() - range.start.toEpochDay()).toInt().coerceAtLeast(1),
        isMonth = period is Period.Month,
    )
}

/** Monthly spending against limits always refers to the current month (HANDOFF §12). */
fun monthSpending(transactions: List<Transaction>, today: LocalDate): HomeStats =
    homeStats(transactions, defaultPeriod(today), today)
