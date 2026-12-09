package com.cuppie.cupfin.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PeriodCodeTest {
    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun everyKindOfPeriodComesBack() {
        listOf(
            Period.Day(LocalDate.of(2026, 11, 3)),
            Period.Week(LocalDate.of(2026, 11, 2)),
            Period.Month(YearMonth.of(2025, 4)),
            Period.Year(2025),
            Period.Range(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15)),
        ).forEach { assertEquals(it, decodePeriod(it.encode(today), today)) }
        periodShortcuts(today).forEach { (_, p) -> assertEquals(p, decodePeriod(p.encode(today), today)) }
    }

    @Test
    fun aShortcutMovesWithTheDate() {
        val code = Period.Month(YearMonth.of(2026, 12)).encode(today)
        assertEquals(Period.Month(YearMonth.of(2027, 1)), decodePeriod(code, LocalDate.of(2027, 1, 2)))
    }

    @Test
    fun unknownTextIsNull() {
        assertNull(decodePeriod(null, today))
        assertNull(decodePeriod("", today))
        assertNull(decodePeriod("s:99", today))
        assertNull(decodePeriod("d:not-a-date", today))
    }
}
