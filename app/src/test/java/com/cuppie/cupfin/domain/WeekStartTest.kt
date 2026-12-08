package com.cuppie.cupfin.domain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WeekStartTest {
    @After
    fun reset() {
        WeekStart.day = DayOfWeek.MONDAY
    }

    @Test
    fun mondayStart() {
        val wed = LocalDate.of(2026, 12, 9)
        assertEquals(LocalDate.of(2026, 12, 7), WeekStart.of(wed))
        assertEquals(LocalDate.of(2026, 12, 7), WeekStart.of(LocalDate.of(2026, 12, 13)))
        assertEquals("Пн", WeekStart.names.first())
    }

    @Test
    fun sundayStart() {
        WeekStart.day = DayOfWeek.SUNDAY
        assertEquals(LocalDate.of(2026, 12, 6), WeekStart.of(LocalDate.of(2026, 12, 9)))
        assertEquals(LocalDate.of(2026, 12, 13), WeekStart.of(LocalDate.of(2026, 12, 13)))
        assertEquals(listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"), WeekStart.names)
        assertEquals(0, WeekStart.column(DayOfWeek.SUNDAY))
        assertEquals(6, WeekStart.column(DayOfWeek.SATURDAY))
    }
}
