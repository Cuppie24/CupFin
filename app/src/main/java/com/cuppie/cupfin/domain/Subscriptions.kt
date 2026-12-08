package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Subscription
import com.cuppie.cupfin.data.Transaction
import java.time.LocalDate
import java.time.LocalTime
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

/** The day after [date]'s month on [dayOfMonth], or that month's last day when it is shorter (31 → 28 Feb). */
fun followingCharge(date: LocalDate, dayOfMonth: Int): LocalDate {
    val month = YearMonth.from(date).plusMonths(1)
    return month.atDay(dayOfMonth.coerceAtMost(month.lengthOfMonth()))
}

/** What [subscriptionCharges] found: the expenses to record and the subscriptions with their next dates moved. */
class ChargePlan(val charges: List<Transaction>, val changed: List<Subscription>)

/** Every charge is recorded at 09:00 (HANDOFF §11.2). */
val CHARGE_TIME: LocalTime = LocalTime.of(9, 0)

private const val CHARGE_PREFIX = "Подписка: "

/** The comment of an operation a subscription recorded, and the name back from it. */
fun chargeComment(name: String): String = CHARGE_PREFIX + name
fun chargeName(comment: String): String = comment.removePrefix(CHARGE_PREFIX)

/**
 * HANDOFF §11.2: every active subscription whose next date has come records an ordinary expense on
 * that date at 09:00, with "Подписка: <name>" as the comment, on its own account and category; missed months are
 * all caught up, each on its own date. A subscription without a next date (older data) only gets one,
 * the next future day, and records nothing. Paused ones are skipped.
 */
fun subscriptionCharges(subs: List<Subscription>, today: LocalDate): ChargePlan {
    val charges = ArrayList<Transaction>()
    val changed = ArrayList<Subscription>()
    for (s in subs) {
        if (!s.active) continue
        var next = s.nextDate
        if (next == null) {
            changed += s.copy(nextDate = nextCharge(s.dayOfMonth, today))
            continue
        }
        if (next > today) continue
        while (next!! <= today) {
            charges += Transaction(
                id = 0, date = next, time = CHARGE_TIME, categoryId = s.categoryId, amount = s.amount,
                direction = Direction.Out, comment = chargeComment(s.name), accountId = s.accountId,
                lostId = s.lostId, lostName = s.lostName,
            )
            next = followingCharge(next, s.dayOfMonth)
        }
        changed += s.copy(nextDate = next)
    }
    charges.sortWith(compareBy({ it.date }, { it.comment }))
    return ChargePlan(charges, changed)
}
