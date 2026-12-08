package com.cuppie.cupfin.notify

import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Limit
import com.cuppie.cupfin.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class LimitWarningsTest {
    private val today = LocalDate.of(2026, 12, 8)
    private fun t(amount: Long, cat: String = "cafe", date: LocalDate = today, dir: Direction = Direction.Out) =
        Transaction(0, date, LocalTime.NOON, cat, amount, dir, "")

    @Test
    fun warnsOnlyWhenThisMonthCrossesTheLimit() {
        val limits = listOf(Limit("cafe", 100_000))
        val before = listOf(t(90_000))
        // Crossing: 90 000 → 120 000.
        assertEquals(listOf(limits[0] to 120_000L), limitsCrossed(before, before + t(30_000), limits, today))
        // Already over: no second warning.
        val over = before + t(30_000)
        assertEquals(emptyList<Any>(), limitsCrossed(over, over + t(5_000), limits, today))
        // Another month, another category or income: nothing.
        assertEquals(emptyList<Any>(), limitsCrossed(before, before + t(50_000, date = LocalDate.of(2026, 11, 30)), limits, today))
        assertEquals(emptyList<Any>(), limitsCrossed(before, before + t(50_000, cat = "food"), limits, today))
        assertEquals(emptyList<Any>(), limitsCrossed(before, before + t(50_000, dir = Direction.In), limits, today))
        // Exactly at the limit is still within it.
        assertEquals(emptyList<Any>(), limitsCrossed(before, before + t(10_000), limits, today))
    }
}
