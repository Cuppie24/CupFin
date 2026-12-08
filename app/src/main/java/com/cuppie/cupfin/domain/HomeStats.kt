package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import java.time.LocalDate

/** One bar of the Главная bar chart: [range] is half-open. */
data class Bucket(val label: String, val full: String, val range: DateRange)

/** Everything Главная shows for a period. Income never counts as spending (HANDOFF §9). */
data class HomeStats(
    /** The period's expenses. */
    val total: Long,
    /** The period's income. */
    val income: Long,
    /** Expenses per limit slot, in [Categories.ringSlots] order (Без категории has no limit). */
    val slots: List<Long>,
    /** Amount per ring place, 0…15 (see [Categories.RING_PLACES]). */
    val ring: List<Long>,
    /** Newest transaction of either direction in the period. */
    val last: Transaction?,
    val barsTitle: String,
    val buckets: List<Bucket>,
    val bucketTotals: List<Long>,
    /** Default selected bar: the one containing today, else the last (HANDOFF §8.4). */
    val defaultBar: Int,
    /** Days elapsed in the period, counting up to today, at least 1 (for "в среднем N в день"). */
    val days: Int,
    val isMonth: Boolean,
)

const val MAX_BARS = 14

/**
 * [transactions] must be sorted newest first (date, then time), as the store keeps them.
 */
fun homeStats(transactions: List<Transaction>, period: Period, today: LocalDate): HomeStats {
    val range = period.range(today)
    val (title, buckets) = buckets(period, range, today)
    // Rolling weeks may start in the previous month: bars count by their own dates, not the period's.
    val barsFrom = buckets.firstOrNull()?.range?.start ?: range.start
    val barsTo = buckets.lastOrNull()?.range?.endExclusive ?: range.endExclusive
    val slots = LongArray(Categories.ringSlots.size)
    val ring = LongArray(2 * Categories.RING_PLACES)
    val placeOf = Categories.ringPlacer()
    var income = 0L
    val perBucket = LongArray(buckets.size)
    var total = 0L
    var last: Transaction? = null
    for (t in transactions) {
        val inPeriod = t.date in range
        if (inPeriod) {
            if (last == null) last = t
            ring[placeOf(t)] += t.amount
            if (t.direction == Direction.In) income += t.amount
        }
        if (t.direction != Direction.Out) continue
        if (inPeriod) {
            total += t.amount
            if (t.categoryId != Categories.NONE_OUT) slots[Categories.ringSlotOf(t.categoryId)] += t.amount
        }
        if (t.date >= barsFrom && t.date < barsTo) {
            val b = buckets.indexOfFirst { t.date in it.range }
            if (b >= 0) perBucket[b] += t.amount
        }
    }
    val todayBar = buckets.indexOfFirst { today in it.range }
    val end = minOf(range.endExclusive, today.plusDays(1))
    return HomeStats(
        total = total,
        income = income,
        slots = slots.toList(),
        ring = ring.toList(),
        last = last,
        barsTitle = title,
        buckets = buckets,
        bucketTotals = perBucket.toList(),
        defaultBar = if (todayBar >= 0) todayBar else buckets.lastIndex,
        days = (end.toEpochDay() - range.start.toEpochDay()).toInt().coerceAtLeast(1),
        isMonth = period is Period.Month,
    )
}

/** Monthly spending against limits always refers to the current month (HANDOFF §12). */
fun monthSpending(transactions: List<Transaction>, today: LocalDate): HomeStats =
    homeStats(transactions, defaultPeriod(today), today)

/** How the period splits into bars (HANDOFF §8.4). A single day has no chart. */
private fun buckets(period: Period, r: DateRange, today: LocalDate): Pair<String, List<Bucket>> {
    val items = mutableListOf<Bucket>()
    val sm = Ru.monthShort
    val days = r.days

    fun byDay(weekNames: Boolean) {
        for (i in 0 until days) {
            val d = r.start.plusDays(i)
            val wd = Ru.weekdayShort[d.dayOfWeek.value - 1]
            items += Bucket(
                label = if (weekNames) wd else d.dayOfMonth.toString(),
                full = (if (weekNames) "$wd, " else "") + "${d.dayOfMonth} ${sm[d.monthValue - 1]}",
                range = DateRange(d, d.plusDays(1)),
            )
        }
    }

    fun byWeek() {
        var cur = r.start
        while (cur < r.endExclusive) {
            val next = minOf(r.endExclusive, WeekStart.of(cur).plusDays(7))
            val e = next.minusDays(1)
            items += Bucket(
                label = cur.dayOfMonth.toString() + if (e != cur) "–${e.dayOfMonth}" else "",
                full = "${cur.dayOfMonth} ${sm[cur.monthValue - 1]}" + if (e != cur) " – ${e.dayOfMonth} ${sm[e.monthValue - 1]}" else "",
                range = DateRange(cur, next),
            )
            cur = next
        }
    }

    fun rollingWeeks() {
        val m0 = WeekStart.of(today)
        for (k in 4 downTo 0) {
            val d = m0.minusWeeks(k.toLong())
            val e = d.plusDays(6)
            items += Bucket(
                label = "${d.dayOfMonth}–${e.dayOfMonth}",
                full = "${d.dayOfMonth}" + (if (e.monthValue != d.monthValue) " ${sm[d.monthValue - 1]}" else "") + " – ${e.dayOfMonth} ${sm[e.monthValue - 1]}",
                range = DateRange(d, d.plusDays(7)),
            )
        }
    }

    fun byMonth(letters: Boolean) {
        var cur = r.start
        while (cur < r.endExclusive) {
            val next = minOf(r.endExclusive, cur.withDayOfMonth(1).plusMonths(1))
            val name = Ru.monthNominative[cur.monthValue - 1]
            items += Bucket(
                label = if (letters) name.take(1) else sm[cur.monthValue - 1],
                full = "$name ${cur.year}",
                range = DateRange(cur, next),
            )
            cur = next
        }
    }

    fun byYear() {
        var cur = r.start
        while (cur < r.endExclusive) {
            val next = minOf(r.endExclusive, LocalDate.of(cur.year + 1, 1, 1))
            items += Bucket(cur.year.toString(), "${cur.year} год", DateRange(cur, next))
            cur = next
        }
    }

    val title = when (period) {
        is Period.Week -> { byDay(true); "По дням" }
        // HANDOFF §8.4: the current month shows this week and the four before it, never future weeks.
        is Period.Month -> { if (today in r) rollingWeeks() else byWeek(); "По неделям" }
        is Period.Year -> { byMonth(true); "По месяцам" }
        Period.AllTime -> { byYear(); "По годам" }
        is Period.Range -> when {
            days <= 1 -> ""
            days <= 14 -> { byDay(false); "По дням" }
            days <= 84 -> { byWeek(); "По неделям" }
            days <= 366 -> { byMonth(false); "По месяцам" }
            else -> { byYear(); "По годам" }
        }
        is Period.Day -> ""
    }
    return title to items.take(MAX_BARS)
}
