package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarZoomTest {

    @Test
    fun `week starts on Monday and has seven days`() {
        val start = calendarWeekStart(LocalDate.of(2026, 10, 15))

        assertEquals(LocalDate.of(2026, 10, 12), start)
        assertEquals(7, calendarWeekDates(start).size)
        assertEquals(LocalDate.of(2026, 10, 18), calendarWeekDates(start).last())
    }

    @Test
    fun `iso week number and year follow the week-based year`() {
        val date = LocalDate.of(2026, 1, 1)

        assertEquals(1, calendarWeekNumber(date))
        assertEquals(2026, calendarWeekYear(date))
    }

    @Test
    fun `weeks in year cover every iso week of that year`() {
        val weeks = calendarWeeksInYear(2026)

        assertEquals(LocalDate.of(2025, 12, 29), weeks.first())
        assertEquals(1, calendarWeekNumber(weeks.first()))
        assertTrue(weeks.all { calendarWeekYear(it) == 2026 })
        assertEquals(53, weeks.size)
    }

    @Test
    fun `year lists all twelve months in order`() {
        val months = calendarYearMonths(2026)

        assertEquals(12, months.size)
        assertEquals(YearMonth.of(2026, 1), months.first())
        assertEquals(YearMonth.of(2026, 12), months.last())
    }
}
