package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarRangeSelectionTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    @Test
    fun `forward drag creates an ordered range`() {
        val selection = CalendarRangeSelection(date(1, 10), date(1, 15))

        assertEquals(date(1, 10), selection.startDate)
        assertEquals(date(1, 15), selection.endDate)
        assertEquals(6, selection.dayCount)
        assertTrue(date(1, 12) in selection)
        assertFalse(date(1, 16) in selection)
    }

    @Test
    fun `backward drag normalizes to the same ordered range`() {
        val forward = CalendarRangeSelection(date(1, 10), date(1, 15))
        val backward = CalendarRangeSelection(date(1, 15), date(1, 10))

        assertEquals(forward.range, backward.range)
    }

    @Test
    fun `same day is a single day range`() {
        val selection = CalendarRangeSelection(date(1, 10), date(1, 10))

        assertEquals(1, selection.dayCount)
        assertTrue(date(1, 10) in selection)
        assertFalse(date(1, 9) in selection)
    }

    @Test
    fun `range includes already marked days`() {
        val alreadyMarked = setOf(date(1, 12), date(1, 14))
        val selection = CalendarRangeSelection(date(1, 10), date(1, 15))

        assertEquals(6, selection.dayCount)
        generateSequence(selection.startDate) { it.plusDays(1) }
            .take(selection.dayCount)
            .forEach { day ->
                assertTrue(day in selection)
                if (day in alreadyMarked) {
                    assertTrue(day in alreadyMarked)
                }
            }
        assertFalse(date(1, 9) in selection)
        assertFalse(date(1, 16) in selection)
    }

    @Test
    fun `range spans across month boundary`() {
        val selection = CalendarRangeSelection(date(1, 28), date(2, 3))

        assertEquals(date(1, 28), selection.startDate)
        assertEquals(date(2, 3), selection.endDate)
        assertEquals(7, selection.dayCount)
        assertTrue(date(1, 31) in selection)
        assertTrue(date(2, 1) in selection)
        assertFalse(date(1, 27) in selection)
        assertFalse(date(2, 4) in selection)
    }
}
