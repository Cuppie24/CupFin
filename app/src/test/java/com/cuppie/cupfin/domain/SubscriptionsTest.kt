package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Subscription
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SubscriptionsTest {
    private val today = LocalDate.of(2026, 12, 7)

    @Test fun nextChargeThisOrNextMonth() {
        assertEquals(LocalDate.of(2026, 12, 15), nextCharge(15, today))
        assertEquals(LocalDate.of(2027, 1, 7), nextCharge(7, today)) // today's charge is done
        assertEquals(LocalDate.of(2027, 1, 3), nextCharge(3, today))
        // 31 in February lands on its last day.
        assertEquals(LocalDate.of(2027, 2, 28), nextCharge(31, LocalDate.of(2027, 1, 31)))
    }

    @Test fun summarySkipsPaused() {
        val list = listOf(
            Subscription(1, "Spotify", 40_000, 20, "fun", active = true),
            Subscription(2, "iCloud", 15_000, 9, "net", active = false),
            Subscription(3, "Netflix", 90_000, 2, "fun", active = true),
        )
        val s = subscriptionsSummary(list, today)
        assertEquals(130_000L, s.monthlyTotal)
        assertEquals(2, s.activeCount)
        assertEquals("Spotify", s.soonest?.name)
        assertEquals("20 дек", shortDate(nextCharge(20, today)))
    }
}
