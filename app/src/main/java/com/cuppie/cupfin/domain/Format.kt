package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Direction
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** No-break space: groups digits like a space but never wraps (HANDOFF §4.4). */
const val NBSP = ' '

/** U+2212, not a hyphen (HANDOFF §4.4). */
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
    (if (direction == Direction.In) "+" else MINUS.toString()) + groupDigits(amount)

/** A net result: "+7 769 000", "−436 000", or "0". */
fun signedNet(net: Long): String = when {
    net > 0 -> "+" + groupDigits(net)
    net < 0 -> MINUS + groupDigits(-net)
    else -> "0"
}

/** The big headline number and its unit (HANDOFF §4.4). */
data class Headline(val number: String, val unit: String)

/**
 * [valueSum] may be an in-between value of the count-up animation, so the unit comes from the
 * final [targetSum]: the unit must not flip while the number is still counting.
 */
fun headline(valueSum: Double, targetSum: Long): Headline {
    val v = valueSum.coerceAtLeast(0.0)
    return if (targetSum >= 1_000_000) {
        val millions = v / 1_000_000.0
        val decimals = if (targetSum >= 100_000_000) 1 else 2
        Headline(String.format(Locale.ROOT, "%.${decimals}f", millions).replace('.', ','), "млн $currencySign")
    } else {
        Headline(groupDigits((v / 1000.0).roundToLong()), "тыс $currencySign")
    }
}

/** Pill label for a period: shortcut name if one matches, otherwise the dates (HANDOFF §8.1). */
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

/** Date-label rules from the user's bug report (HANDOFF §8.1). */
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
