package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PeriodShortcutsTest {
    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    @Test
    fun `starting today creates an open period when none exist`() {
        val today = date(3, 10)

        val result = startPeriodToday(emptyList(), today)

        assertEquals(
            StartPeriodTodayResult.Applied(
                merged = Cycle(today, null),
                absorbed = emptyList(),
            ),
            result,
        )
    }

    @Test
    fun `starting today does nothing when a period already covers today`() {
        val existing = listOf(Cycle(date(3, 8), date(3, 12)))

        assertEquals(
            StartPeriodTodayResult.AlreadyCovered,
            startPeriodToday(existing, date(3, 10)),
        )
    }

    @Test
    fun `starting today does nothing when an open period already covers today`() {
        val existing = listOf(Cycle(date(3, 8), null))

        assertEquals(
            StartPeriodTodayResult.AlreadyCovered,
            startPeriodToday(existing, date(3, 10)),
        )
    }

    @Test
    fun `starting today when a period starts today is already covered`() {
        val today = date(3, 10)
        val existing = listOf(Cycle(today, null))

        assertEquals(
            StartPeriodTodayResult.AlreadyCovered,
            startPeriodToday(existing, today),
        )
    }

    @Test
    fun `starting today merges with an adjacent period`() {
        val today = date(3, 10)
        val existing = Cycle(date(3, 6), date(3, 9))

        val result = startPeriodToday(listOf(existing), today)

        assertEquals(
            StartPeriodTodayResult.Applied(
                merged = Cycle(date(3, 6), today),
                absorbed = listOf(existing),
            ),
            result,
        )
    }

    @Test
    fun `starting today keeps older non-adjacent periods unchanged`() {
        val today = date(3, 10)
        val existing = Cycle(date(3, 1), date(3, 5))

        val result = startPeriodToday(listOf(existing), today)

        assertEquals(
            StartPeriodTodayResult.Applied(
                merged = Cycle(today, null),
                absorbed = emptyList(),
            ),
            result,
        )
    }

    @Test
    fun `ending today closes the most recent open period`() {
        val today = date(3, 10)
        val existing = Cycle(date(3, 1), null)

        val result = endPeriodToday(listOf(existing), today)

        assertEquals(
            EndPeriodTodayResult.Applied(
                target = existing,
                merged = Cycle(date(3, 1), today),
                absorbed = emptyList(),
            ),
            result,
        )
    }

    @Test
    fun `ending today with only an already ended period reports no open period`() {
        val existing = listOf(Cycle(date(3, 1), date(3, 5)))

        assertEquals(
            EndPeriodTodayResult.NoOpenPeriod,
            endPeriodToday(existing, date(3, 10)),
        )
    }

    @Test
    fun `ending today with no periods reports no open period`() {
        assertEquals(
            EndPeriodTodayResult.NoOpenPeriod,
            endPeriodToday(emptyList(), date(3, 10)),
        )
    }

    @Test
    fun `ending today rejects an end date before the open period start`() {
        val existing = listOf(Cycle(date(3, 12), null))

        assertEquals(
            EndPeriodTodayResult.EndBeforeStart,
            endPeriodToday(existing, date(3, 10)),
        )
    }

    @Test
    fun `ending today on the start day closes a same day period`() {
        val today = date(3, 10)
        val existing = Cycle(today, null)

        val result = endPeriodToday(listOf(existing), today)

        assertEquals(
            EndPeriodTodayResult.Applied(
                target = existing,
                merged = Cycle(today, today),
                absorbed = emptyList(),
            ),
            result,
        )
    }
}
