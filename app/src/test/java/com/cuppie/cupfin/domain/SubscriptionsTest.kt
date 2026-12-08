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

    @Test fun chargesCatchUpAndClampToTheMonth() {
        val day = { d: Int -> LocalDate.of(2026, 12, d) }
        val music = Subscription(3, "Музыка", 29_000, 9, "fun", true, accountId = 2, nextDate = day(9))
        val gym = Subscription(5, "Фитнес", 350_000, 31, "health", true, nextDate = LocalDate.of(2026, 10, 31))
        val paused = Subscription(4, "Облако", 25_000, 1, "net", false, nextDate = day(1))
        val fresh = Subscription(6, "Новая", 10_000, 9, "fun", true)
        val p = subscriptionCharges(listOf(music, gym, paused, fresh), day(9))
        // Two missed months of the gym (30 Nov is November's last day), and today's music at 09:00.
        assertEquals(
            listOf(LocalDate.of(2026, 10, 31) to "Фитнес", LocalDate.of(2026, 11, 30) to "Фитнес", day(9) to "Музыка").map { (d, n) -> d to chargeComment(n) },
            p.charges.map { it.date to it.comment },
        )
        assertEquals(2L, p.charges.last().accountId)
        assertEquals(CHARGE_TIME, p.charges.last().time)
        val next = p.changed.associate { it.id to it.nextDate }
        assertEquals(LocalDate.of(2027, 1, 9), next[3])
        assertEquals(day(31), next[5])
        // A subscription without a date only gets one, never today; paused ones are left alone.
        assertEquals(LocalDate.of(2027, 1, 9), next[6])
        assertEquals(false, 4L in next)
        assertEquals(LocalDate.of(2027, 2, 28), followingCharge(LocalDate.of(2027, 1, 31), 31))
    }
}
