package com.paper.thaleia.ui.calendar

import com.paper.thaleia.domain.CalendarDateRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CalendarUiStateTest {

    private val range = CalendarDateRange(
        LocalDate.of(2025, 3, 7),
        LocalDate.of(2025, 3, 12),
    )

    @Test
    fun `highlight is set and clears the selected day`() {
        val state = CalendarUiState(selectedDate = LocalDate.of(2025, 3, 1))
            .highlighting(range)

        assertEquals(range, state.highlightRange)
        assertNull(state.selectedDate)
    }

    @Test
    fun `selecting a day clears the highlight`() {
        val state = CalendarUiState(highlightRange = range)
            .selectingDay(LocalDate.of(2025, 3, 9))

        assertEquals(LocalDate.of(2025, 3, 9), state.selectedDate)
        assertNull(state.highlightRange)
    }

    @Test
    fun `leaving the calendar clears selection and highlight`() {
        val state = CalendarUiState(
            selectedDate = LocalDate.of(2025, 3, 9),
            highlightRange = range,
        ).leavingScreen()

        assertNull(state.selectedDate)
        assertNull(state.highlightRange)
    }
}
