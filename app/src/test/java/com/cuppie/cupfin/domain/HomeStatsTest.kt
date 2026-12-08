package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Categories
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
        Transaction(0, LocalDate.of(2026, 12, day), LocalTime.NOON, cat, amount, dir, comment = "t")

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
        assertEquals("t", s.last?.comment)
    }

    @Test fun ringPlacesCoverBothDirections() {
        val extra = listOf(
            tx(3, Categories.NONE_OUT, 10_000),
            tx(2, "debt_in", 300_000, Direction.In), // seventh income category: Другие доходы
            tx(2, Categories.NONE_IN, 5_000, Direction.In),
        )
        val s = homeStats(list + extra, Period.Month(YearMonth.of(2026, 12)), today)
        val r = s.ring
        assertEquals(16, r.size)
        assertEquals(124_000, r[0])
        assertEquals(325_000, r[5])
        assertEquals(10_000, r[7]) // Без категории, expenses
        assertEquals(325_000, s.slots[5]) // and no limit counts it
        assertEquals(9_000_000, r[8]) // Зарплата, first income category
        assertEquals(300_000, r[14])
        assertEquals(5_000, r[15])
        assertEquals(9_305_000, s.income)
        assertEquals(459_000, s.total)
    }

    @Test fun russianPlural() {
        assertEquals("операция", plural(1, "операция", "операции", "операций"))
        assertEquals("операции", plural(3, "операция", "операции", "операций"))
        assertEquals("операций", plural(11, "операция", "операции", "операций"))
        assertEquals("операций", plural(25, "операция", "операции", "операций"))
        assertEquals("операция", plural(101, "операция", "операции", "операций"))
    }

    @Test fun currentMonthShowsFiveRollingWeeks() {
        val s = homeStats(list + tx2(28, 11, "food", 50_000), Period.Month(YearMonth.of(2026, 12)), today)
        assertEquals("По неделям", s.barsTitle)
        // This week (Mon 30 Nov) and the four before it; never future weeks.
        assertEquals(listOf("2–8", "9–15", "16–22", "23–29", "30–6"), s.buckets.map { it.label })
        assertEquals(4, s.defaultBar)
        assertEquals(5, s.days)
        // Whole-week totals: 28 Nov counts in its bar although it is outside the month total.
        assertEquals(50_000, s.bucketTotals[3])
        assertEquals(449_000, s.total)
    }

    @Test fun pastMonthSplitsIntoWeeksAtMondays() {
        val s = homeStats(list, Period.Month(YearMonth.of(2026, 9)), today)
        // 1 Sep 2026 is a Tuesday: first bucket 1–6, then Monday-based weeks.
        assertEquals(listOf("1–6", "7–13", "14–20", "21–27", "28–30"), s.buckets.map { it.label })
    }

    private fun tx2(day: Int, month: Int, cat: String, amount: Long) =
        Transaction(0, LocalDate.of(2026, month, day), LocalTime.NOON, cat, amount, Direction.Out)

    @Test fun weekHasSevenDays() {
        val s = homeStats(list, Period.Week(WeekStart.of(today)), today)
        assertEquals(listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"), s.buckets.map { it.label })
        assertEquals(5, s.defaultBar)
    }

    @Test fun singleDayHasNoChart() {
        assertTrue(homeStats(list, Period.Day(today), today).buckets.isEmpty())
    }
}
