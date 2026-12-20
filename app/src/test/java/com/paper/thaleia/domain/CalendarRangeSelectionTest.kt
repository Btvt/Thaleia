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
    fun `range overlapping existing period merges`() {
        val existing = Cycle(date(1, 11), date(1, 14))
        val candidate = CalendarRangeSelection(date(1, 13), date(1, 16)).range.toCycle()

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(Cycle(date(1, 11), date(1, 16)), result.merged)
        assertEquals(listOf(existing), result.absorbed)
    }

    @Test
    fun `adjacent range merges with existing period`() {
        val existing = Cycle(date(1, 11), date(1, 14))
        val candidate = CalendarRangeSelection(date(1, 15), date(1, 16)).range.toCycle()

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(Cycle(date(1, 11), date(1, 16)), result.merged)
    }

    @Test
    fun `non overlapping range is not merged`() {
        val existing = Cycle(date(1, 20), date(1, 22))
        val candidate = CalendarRangeSelection(date(1, 11), date(1, 16)).range.toCycle()

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(candidate, result.merged)
        assertTrue(result.absorbed.isEmpty())
    }
}
