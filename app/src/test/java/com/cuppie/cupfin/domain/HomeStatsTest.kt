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
        assertEquals(124_000L, s.spentBy["food"])
        assertEquals(95_000L, s.spentBy["health"]) // a limit counts exactly its category
        assertEquals(listOf(124_000L), s.today.map { it.amount })
        assertEquals(-124_000L, s.todayNet)
        assertEquals(5, s.days)
    }

    @Test fun amountsPerCategoryForBothDirections() {
        val extra = listOf(
            tx(3, Categories.NONE_OUT, 10_000),
            tx(2, "debt_in", 300_000, Direction.In),
            tx(2, Categories.NONE_IN, 5_000, Direction.In),
        )
        val s = homeStats(list + extra, Period.Month(YearMonth.of(2026, 12)), today)
        assertEquals(mapOf("food" to 124_000L, "health" to 95_000L, "util" to 230_000L, Categories.NONE_OUT to 10_000L), s.spentBy)
        assertEquals(mapOf("salary" to 9_000_000L, "debt_in" to 300_000L, Categories.NONE_IN to 5_000L), s.incomeBy)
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

    @Test fun todayListsEveryOperationOfTodayWithItsNet() {
        val more = listOf(tx(5, "salary", 500_000, Direction.In), tx(5, "food", 20_000)) + list
        val s = homeStats(more, Period.Month(YearMonth.of(2026, 12)), today)
        assertEquals(listOf(500_000L, 20_000L, 124_000L), s.today.map { it.amount })
        assertTrue(s.today.all { it.date == today })
        assertEquals(500_000L - 20_000L - 124_000L, s.todayNet)
    }

    @Test fun todayDoesNotDependOnThePeriod() {
        val s = homeStats(list, Period.Month(YearMonth.of(2026, 11)), today)
        assertEquals(listOf(124_000L), s.today.map { it.amount })
        assertEquals(0L, s.total)
    }

    private fun tx2(day: Int, month: Int, cat: String, amount: Long) =
        Transaction(0, LocalDate.of(2026, month, day), LocalTime.NOON, cat, amount, Direction.Out)
}
