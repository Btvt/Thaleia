package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarSelectionStateTest {

    private val range = CalendarDateRange(
        LocalDate.of(2025, 3, 7),
        LocalDate.of(2025, 3, 12),
    )

    @Test
    fun `highlight is set and clears the selected day`() {
        val state = CalendarSelectionState(selectedDate = LocalDate.of(2025, 3, 1))
            .highlight(range)

        assertNull(state.selectedDate)
        assertEquals(range, state.highlightRange)
    }

    @Test
    fun `selecting a day clears the highlight`() {
        val state = CalendarSelectionState(highlightRange = range)
            .select(LocalDate.of(2025, 3, 9))

        assertEquals(LocalDate.of(2025, 3, 9), state.selectedDate)
        assertNull(state.highlightRange)
    }

    @Test
    fun `clearing selection keeps highlight while leaving clears both`() {
        val withHighlight = CalendarSelectionState(highlightRange = range, selectedDate = LocalDate.of(2025, 3, 9))

        assertNull(withHighlight.clearSelection().selectedDate)
        assertEquals(range, withHighlight.clearSelection().highlightRange)

        val left = withHighlight.leave()
        assertNull(left.selectedDate)
        assertNull(left.highlightRange)
    }

    @Test
    fun `month shown for a range is the month of its start date`() {
        assertEquals(YearMonth.of(2025, 3), calendarMonthForRange(range))
        assertEquals(
            YearMonth.of(2025, 2),
            calendarMonthForRange(CalendarDateRange(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2))),
        )
    }
}
