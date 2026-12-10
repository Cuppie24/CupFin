package com.cuppie.cupfin.domain

import com.cuppie.cupfin.data.Direction
import com.cuppie.cupfin.data.Transaction
import com.cuppie.cupfin.data.Transfer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class HistoryTest {
    private val today = LocalDate.of(2026, 12, 5)
    private fun tx(id: Long, day: Int, note: String, cat: String, amount: Long, dir: Direction = Direction.Out) =
        Transaction(id, LocalDate.of(2026, 12, day), LocalTime.NOON, cat, amount, dir, comment = note)

    private val all = listOf(
        tx(1, 5, "Korzinka", "food", 100_000),
        tx(2, 5, "Зарплата", "salary", 9_000_000, Direction.In),
        tx(3, 4, "Yandex Go", "taxi", 30_000),
        tx(4, 1, "Кофе", "cafe", 25_000),
    )

    private fun filter(dir: DirFilter = DirFilter.All, cats: Set<String> = emptySet(), q: String = "") =
        HistoryFilter(Period.Range(LocalDate.of(2026, 12, 2), today), dir, cats, q)

    @Test fun periodAndNet() {
        val r = filterHistory(all, filter(), today)
        assertEquals(listOf(1L, 2L, 3L), r.list.map { it.id })
        assertEquals(8_900_000L, r.dayNet[today])
        assertEquals(-30_000L, r.dayNet[today.minusDays(1)])
    }

    @Test fun directionCategoryAndSearch() {
        assertEquals(listOf(1L, 3L), filterHistory(all, filter(DirFilter.Out), today).list.map { it.id })
        assertEquals(listOf(3L), filterHistory(all, filter(cats = setOf("taxi")), today).list.map { it.id })
        // Search matches the comment or the category name, case-insensitively.
        assertEquals(listOf(1L), filterHistory(all, filter(q = "KORZ"), today).list.map { it.id })
        assertEquals(listOf(3L), filterHistory(all, filter(q = "трансп"), today).list.map { it.id })
    }

    @Test fun labels() {
        assertEquals("Сегодня", dayHeader(today, today))
        assertEquals("Вчера", dayHeader(today.minusDays(1), today))
        assertEquals("3 декабря", dayHeader(LocalDate.of(2026, 12, 3), today))
        assertEquals("${MINUS}30${NBSP}000", netLabel(-3_000_000))
        assertEquals("+0", netLabel(0))
    }

    @Test fun onlyCategoriesOfTheDirectionApply() {
        val picked = linkedSetOf("taxi", "salary", "cafe")
        assertEquals(setOf("taxi", "cafe"), effectiveCategories(DirFilter.Out, picked))
        assertEquals(setOf("salary"), effectiveCategories(DirFilter.In, picked))
        assertEquals(picked, effectiveCategories(DirFilter.All, picked))
    }

    @Test fun transfersJoinTheListUnlessFiltered() {
        val move = Transfer(7, LocalDate.of(2026, 12, 4), LocalTime.of(18, 0), from = 1, to = 2, amount = 50_000)
        val names = mapOf(1L to "Наличные", 2L to "Карта Humo")
        fun run(f: HistoryFilter) = filterHistory(all, f, today, listOf(move)) { names[it] ?: "" }
        // Newest first: the 18:00 transfer goes before the noon taxi ride of the same day.
        assertEquals(listOf(1L, 2L, 7L, 3L), run(filter()).list.map { it.id })
        assertEquals(-30_000L, run(filter()).dayNet[today.minusDays(1)])
        // Found by "перевод" or an account name; hidden by a direction or category filter.
        assertEquals(listOf(7L), run(filter(q = "перев")).list.map { it.id })
        assertEquals(listOf(7L), run(filter(q = "humo")).list.map { it.id })
        assertEquals(listOf(1L, 3L), run(filter(DirFilter.Out)).list.map { it.id })
        assertEquals(listOf(3L), run(filter(cats = setOf("taxi"))).list.map { it.id })
    }
}
