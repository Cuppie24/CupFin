package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Direction
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** No-break space: groups digits like a space but never wraps. */
const val NBSP = ' '

/** U+2212, not a hyphen. */
const val MINUS = '−'

object Ru {
    val monthShort = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
    val monthGenitive = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
    val monthNominative = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
    val weekdayShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
}

/** `1640000` → `1 640 000`. */
fun groupDigits(value: Long): String {
    val digits = abs(value).toString()
    val sb = StringBuilder(digits.length + digits.length / 3)
    digits.forEachIndexed { i, c ->
        if (i > 0 && (digits.length - i) % 3 == 0) sb.append(NBSP)
        sb.append(c)
    }
    return if (value < 0) "$MINUS$sb" else sb.toString()
}

/** `−124 000` for an expense, `+9 000 000` for income. */
fun signedAmount(amount: Long, direction: Direction): String =
    (if (direction == Direction.In) "+" else MINUS.toString()) + money(amount)

/** A net result: "+7 769 000", "−436 000", or "0". */
fun signedNet(net: Long): String = when {
    net > 0 -> "+" + money(net)
    net < 0 -> MINUS + money(-net)
    else -> "0"
}

/** The big headline number and its unit. */
data class Headline(val number: String, val unit: String)

/**
 * [valueSum] may be an in-between value of the count-up animation, so the unit comes from the
 * final [targetSum]: the unit must not flip while the number is still counting.
 */
fun headline(valueSum: Double, targetSum: Long): Headline {
    // Both in hundredths ([CENTS]); the headline counts whole sum.
    val v = (valueSum / CENTS).coerceAtLeast(0.0)
    val target = targetSum / CENTS
    return if (target >= 1_000_000) {
        val millions = v / 1_000_000.0
        val decimals = if (target >= 100_000_000) 1 else 2
        Headline(String.format(Locale.ROOT, "%.${decimals}f", millions).replace('.', ','), "млн $currencySign")
    } else {
        Headline(groupDigits((v / 1000.0).roundToLong()), "тыс $currencySign")
    }
}

/** Pill label for a period: shortcut name if one matches, otherwise the dates. */
fun periodLabel(period: Period, today: LocalDate): String {
    periodShortcuts(today).firstOrNull { it.second == period }?.let { return it.first }
    return when (period) {
        is Period.Day -> dayLabel(period.date, today)
        is Period.Week -> rangeLabel(period.start, period.start.plusDays(6), today)
        is Period.Month -> monthLabel(period.month, today)
        is Period.Year -> "${period.year} год"
        Period.AllTime -> "Всё время"
        is Period.Range -> rangeLabel(period.start, period.end, today)
    }
}

private fun yearSuffix(date: LocalDate, today: LocalDate) = if (date.year == today.year) "" else " ${date.year}"

fun dayLabel(date: LocalDate, today: LocalDate) =
    "${date.dayOfMonth} ${Ru.monthGenitive[date.monthValue - 1]}${yearSuffix(date, today)}"

fun monthLabel(month: YearMonth, today: LocalDate) =
    Ru.monthNominative[month.monthValue - 1] + if (month.year == today.year) "" else " ${month.year}"

/** Date-label rules from the user's bug report. */
fun rangeLabel(a: LocalDate, b: LocalDate, today: LocalDate): String {
    val sm = Ru.monthShort
    return when {
        a == b -> dayLabel(a, today)
        a.year == b.year && a.month == b.month -> "${a.dayOfMonth}–${b.dayOfMonth} ${sm[b.monthValue - 1]}${yearSuffix(b, today)}"
        a.year != b.year -> "${a.dayOfMonth} ${sm[a.monthValue - 1]} ${a.year} – ${b.dayOfMonth} ${sm[b.monthValue - 1]} ${b.year}"
        else -> "${a.dayOfMonth} ${sm[a.monthValue - 1]} – ${b.dayOfMonth} ${sm[b.monthValue - 1]}${yearSuffix(b, today)}"
    }
}

/** Russian plural: 1 операция, 2 операции, 5 операций (11–14 take [many]). */
fun plural(n: Int, one: String, few: String, many: String): String = when {
    n % 10 == 1 && n % 100 != 11 -> one
    n % 10 in 2..4 && n % 100 !in 12..14 -> few
    else -> many
}

/** The labels under the money in / out bar: "1,23 млн", "12,5 млн", "450 тыс". [sum] in hundredths. */
fun shortSum(sum: Long): String {
    val k = sum / CENTS / 1000.0
    if (k < 1000) return "${k.roundToLong()} тыс"
    val decimals = if (k >= 100_000) 0 else if (k >= 10_000) 1 else 2
    var s = String.format(Locale.ROOT, "%.${decimals}f", k / 1000).replace('.', ',')
    if (',' in s) s = s.trimEnd('0').trimEnd(',')
    return "$s млн"
}

private val monthsIn = listOf(
    "январе", "феврале", "марте", "апреле", "мае", "июне",
    "июле", "августе", "сентябре", "октябре", "ноябре", "декабре",
)

/** "В декабре": a month as a caption (the limit warning). */
fun inMonthCaption(d: LocalDate): String = "В " + monthsIn[d.monthValue - 1]

/**
 * The caption over the money in / out bar, which follows the selected period: a month
 * reads "В декабре" ("В ноябре 2025" in another year), anything else as its pill label ("Сегодня",
 * "Эта неделя", "1–7 дек", "Всё время").
 */
fun periodCaption(period: Period, today: LocalDate): String = when (period) {
    is Period.Month -> "В " + monthsIn[period.month.monthValue - 1] + if (period.month.year == today.year) "" else " ${period.month.year}"
    else -> periodLabel(period, today)
}
