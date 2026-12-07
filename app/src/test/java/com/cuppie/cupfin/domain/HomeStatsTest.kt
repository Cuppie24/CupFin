package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class HomeStatsTest {
    private val today = LocalDate.of(2026, 12, 5) // Saturday

    private fun tx(day: Int, cat: String, amount: Long, dir: Direction = Direction.Out) =
        Transaction(0, LocalDate.of(2026, 12, day), LocalTime.NOON, "t", cat, amount, dir)

    private val list = listOf(
        tx(5, "food", 124_000),
        tx(4, "health", 95_000),
        tx(1, "salary", 9_000_000, Direction.In),
        tx(1, "util", 230_000),
    )

    @Test fun incomeIsNotSpending() {
        val s = homeStats(list, Period.Month(YearMonth.of(2026, 12)), today)
        assertEquals(449_000, s.total)
        assertEquals(124_000, s.slots[0]) // Продукты
        assertEquals(325_000, s.slots[5]) // Другое = Здоровье + Коммуналка
        assertEquals("t", s.last?.title)
    }

    @Test fun monthSplitsIntoWeeksAtMondays() {
        val s = homeStats(list, Period.Month(YearMonth.of(2026, 12)), today)
        assertEquals("По неделям", s.barsTitle)
        // 1 Dec 2026 is a Tuesday: first bucket 1–6, then Monday-based weeks.
        assertEquals(listOf("1–6", "7–13", "14–20", "21–27", "28–31"), s.buckets.map { it.label })
        assertEquals(0, s.defaultBar)
        assertEquals(5, s.days)
    }

    @Test fun weekHasSevenDays() {
        val s = homeStats(list, Period.Week(mondayOf(today)), today)
        assertEquals(listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"), s.buckets.map { it.label })
        assertEquals(5, s.defaultBar)
    }

    @Test fun singleDayHasNoChart() {
        assertTrue(homeStats(list, Period.Day(today), today).buckets.isEmpty())
    }
}
