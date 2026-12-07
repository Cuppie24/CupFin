package com.cuppie.cupfin.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** A period selected in the header pill (HANDOFF §8.1). Shared by Главная and История. */
sealed interface Period {
    data class Day(val date: LocalDate) : Period
    data class Week(val monday: LocalDate) : Period
    data class Month(val month: YearMonth) : Period
    data class Year(val year: Int) : Period
    data object AllTime : Period
    /** Inclusive on both ends; `start == end` is a single day. */
    data class Range(val start: LocalDate, val end: LocalDate) : Period
}

/** Half-open date range `[start, endExclusive)`. */
data class DateRange(val start: LocalDate, val endExclusive: LocalDate) {
    operator fun contains(date: LocalDate) = date >= start && date < endExclusive
    val days: Long get() = endExclusive.toEpochDay() - start.toEpochDay()
}

/** Earliest date "Всё время" covers. */
val HISTORY_START: LocalDate = LocalDate.of(2024, 1, 1)

fun Period.range(today: LocalDate): DateRange = when (this) {
    is Period.Day -> DateRange(date, date.plusDays(1))
    is Period.Week -> DateRange(monday, monday.plusDays(7))
    is Period.Month -> DateRange(month.atDay(1), month.plusMonths(1).atDay(1))
    is Period.Year -> DateRange(LocalDate.of(year, 1, 1), LocalDate.of(year + 1, 1, 1))
    Period.AllTime -> DateRange(HISTORY_START, today.plusDays(1))
    is Period.Range -> DateRange(start, end.plusDays(1))
}

fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** The six shortcuts of the period list, in order. "Этот месяц" is the default. */
fun periodShortcuts(today: LocalDate): List<Pair<String, Period>> = listOf(
    "Сегодня" to Period.Day(today),
    "Эта неделя" to Period.Week(mondayOf(today)),
    "Этот месяц" to Period.Month(YearMonth.from(today)),
    "Прошлый месяц" to Period.Month(YearMonth.from(today).minusMonths(1)),
    "Этот год" to Period.Year(today.year),
    "Всё время" to Period.AllTime,
)

fun defaultPeriod(today: LocalDate): Period = Period.Month(YearMonth.from(today))
