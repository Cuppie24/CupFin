package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Direction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FormatTest {
    private val today = LocalDate.of(2026, 12, 5)
    private fun s(x: String) = x.replace(' ', NBSP)

    @Test fun groupsThousandsWithSpaces() {
        assertEquals(s("1 640 000"), groupDigits(1_640_000))
        assertEquals("999", groupDigits(999))
        assertEquals(s("1 000"), groupDigits(1000))
    }

    @Test fun signedAmountUsesTrueMinus() {
        assertEquals(s("−124 000"), signedAmount(12_400_000, Direction.Out))
        assertEquals(s("+9 000 000"), signedAmount(900_000_000, Direction.In))
    }

    @Test fun headlineUnits() {
        assertEquals(Headline("5,38", "млн сум"), headline(5_380_000_00.0, 5_380_000_00))
        assertEquals(Headline("181,5", "млн сум"), headline(181_500_000_00.0, 181_500_000_00))
        assertEquals(Headline("981", "тыс сум"), headline(981_000_00.0, 981_000_00))
    }

    @Test fun rangeLabelRules() {
        assertEquals("1–5 дек", rangeLabel(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5), today))
        assertEquals("1 апр – 5 июн 2025", rangeLabel(LocalDate.of(2025, 4, 1), LocalDate.of(2025, 6, 5), today))
        assertEquals("1 апр 2025 – 5 дек 2026", rangeLabel(LocalDate.of(2025, 4, 1), LocalDate.of(2026, 12, 5), today))
        assertEquals("3 декабря", rangeLabel(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 3), today))
    }

    @Test fun shortcutNamesWin() {
        assertEquals("Этот месяц", periodLabel(Period.Month(YearMonth.of(2026, 12)), today))
        assertEquals("Сентябрь", periodLabel(Period.Month(YearMonth.of(2026, 9)), today))
        assertEquals("Сентябрь 2025", periodLabel(Period.Month(YearMonth.of(2025, 9)), today))
    }

    @Test fun shortSums() {
        assertEquals("0 тыс", shortSum(0))
        assertEquals("450 тыс", shortSum(450_000_00))
        assertEquals("1,23 млн", shortSum(1_234_000_00))
        assertEquals("9 млн", shortSum(9_000_000_00))
        assertEquals("12,5 млн", shortSum(12_500_000_00))
        assertEquals("150 млн", shortSum(150_400_000_00))
        assertEquals("В декабре", inMonthCaption(java.time.LocalDate.of(2026, 12, 8)))
        val today = java.time.LocalDate.of(2026, 12, 8)
        assertEquals("В декабре", periodCaption(Period.Month(java.time.YearMonth.of(2026, 12)), today))
        assertEquals("В ноябре 2025", periodCaption(Period.Month(java.time.YearMonth.of(2025, 11)), today))
        assertEquals(periodLabel(Period.Day(today), today), periodCaption(Period.Day(today), today))
    }
}
