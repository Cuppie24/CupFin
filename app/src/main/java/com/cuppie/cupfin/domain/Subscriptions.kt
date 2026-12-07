package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Subscription
import java.time.LocalDate
import java.time.YearMonth

/**
 * Next charge: this month if the day is still ahead, otherwise next month (as the prototype). A
 * day the month lacks (31 in a 30-day month) falls on its last day.
 */
fun nextCharge(dayOfMonth: Int, today: LocalDate): LocalDate {
    val month = if (dayOfMonth > today.dayOfMonth) YearMonth.from(today) else YearMonth.from(today).plusMonths(1)
    return month.atDay(dayOfMonth.coerceAtMost(month.lengthOfMonth()))
}

/** "15 дек". */
fun shortDate(date: LocalDate): String = "${date.dayOfMonth} ${Ru.monthShort[date.monthValue - 1]}"

class SubscriptionsSummary(val monthlyTotal: Long, val soonest: Subscription?, val activeCount: Int)

/** Paused subscriptions are left out of the total and of "Ближайшее" (HANDOFF §11.1). */
fun subscriptionsSummary(list: List<Subscription>, today: LocalDate): SubscriptionsSummary {
    val active = list.filter { it.active }
    return SubscriptionsSummary(
        monthlyTotal = active.sumOf { it.amount },
        soonest = active.minByOrNull { nextCharge(it.dayOfMonth, today) },
        activeCount = active.size,
    )
}
