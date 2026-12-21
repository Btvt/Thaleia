package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarDragPagingTest {

    @Test
    fun `left edge is previous month`() {
        assertEquals(CalendarDragEdge.PREVIOUS, calendarDragEdge(0f, 700f))
    }

    @Test
    fun `right edge is next month`() {
        assertEquals(CalendarDragEdge.NEXT, calendarDragEdge(700f, 700f))
    }

    @Test
    fun `position past the right edge still pages forward`() {
        assertEquals(CalendarDragEdge.NEXT, calendarDragEdge(900f, 700f))
    }

    @Test
    fun `position past the left edge still pages back`() {
        assertEquals(CalendarDragEdge.PREVIOUS, calendarDragEdge(-100f, 700f))
    }

    @Test
    fun `middle of the grid does not page`() {
        assertEquals(CalendarDragEdge.NONE, calendarDragEdge(350f, 700f))
    }

    @Test
    fun `zero width does not page`() {
        assertEquals(CalendarDragEdge.NONE, calendarDragEdge(0f, 0f))
    }

    @Test
    fun `offset maps to the correct cell`() {
        val weeks = calendarGridWeeks(YearMonth.of(2026, 1))
        // January 1 2026 is a Thursday, so Monday to Wednesday are blank.
        val date = dateAtCalendarOffset(
            offsetX = 3.5f * 100f,
            offsetY = 0.5f * 100f,
            weeks = weeks,
            width = 700f,
            height = 600f,
        )
        assertEquals(LocalDate.of(2026, 1, 1), date)
    }

    @Test
    fun `offset in a blank cell has no date`() {
        val weeks = calendarGridWeeks(YearMonth.of(2026, 1))
        val date = dateAtCalendarOffset(
            offsetX = 0.5f * 100f,
            offsetY = 0.5f * 100f,
            weeks = weeks,
            width = 700f,
            height = 600f,
        )
        assertNull(date)
    }

    @Test
    fun `moving to a later month focuses its first day`() {
        val focus = focusDateInMonth(YearMonth.of(2026, 1), LocalDate.of(2025, 12, 28))
        assertEquals(LocalDate.of(2026, 1, 1), focus)
    }

    @Test
    fun `moving to an earlier month focuses its last day`() {
        val focus = focusDateInMonth(YearMonth.of(2025, 12), LocalDate.of(2026, 1, 5))
        assertEquals(LocalDate.of(2025, 12, 31), focus)
    }
}
