package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HomeHighlightsTest {

    private val regularCycles = listOf(
        Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
        Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
        Cycle(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2)),
    )

    @Test
    fun `normal cycle returns phase fertile and estimate ranges`() {
        val today = LocalDate.of(2025, 3, 8)

        val ranges = homeHighlightRanges(
            cycles = regularCycles,
            averageCycleLengthDays = 28,
            averagePeriodDurationDays = 5,
            today = today,
        )

        // Cycle day 11: follicular, from Mar 3 (day 6) to Mar 9 (day 12).
        assertEquals(
            CalendarDateRange(LocalDate.of(2025, 3, 3), LocalDate.of(2025, 3, 9)),
            ranges.phase,
        )
        assertEquals(
            CalendarDateRange(LocalDate.of(2025, 3, 7), LocalDate.of(2025, 3, 12)),
            ranges.fertileWindow,
        )
        assertEquals(
            CalendarDateRange(LocalDate.of(2025, 3, 26), LocalDate.of(2025, 3, 30)),
            ranges.estimatedPeriod,
        )
    }

    @Test
    fun `phase range can span two months`() {
        val today = LocalDate.of(2025, 3, 1)

        val ranges = homeHighlightRanges(
            cycles = regularCycles,
            averageCycleLengthDays = 28,
            averagePeriodDurationDays = 5,
            today = today,
        )

        val phase = ranges.phase
        assertEquals(CalendarDateRange(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2)), phase)
        assertEquals(LocalDate.of(2025, 2, 26), phase?.startDate)
        assertEquals(YearMonth.of(2025, 2), calendarMonthForRange(phase!!))
    }

    @Test
    fun `no prediction returns no ranges`() {
        val ranges = homeHighlightRanges(
            cycles = listOf(Cycle(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 4))),
            averageCycleLengthDays = null,
            averagePeriodDurationDays = 4,
            today = LocalDate.of(2025, 3, 5),
        )

        assertNull(ranges.phase)
        assertNull(ranges.fertileWindow)
        assertNull(ranges.estimatedPeriod)
    }

    @Test
    fun `paused tracking returns no ranges`() {
        val ranges = homeHighlightRanges(
            cycles = regularCycles,
            averageCycleLengthDays = 28,
            averagePeriodDurationDays = 5,
            today = LocalDate.of(2025, 3, 8),
            paused = true,
        )

        assertNull(ranges.phase)
        assertNull(ranges.fertileWindow)
        assertNull(ranges.estimatedPeriod)
    }
}
