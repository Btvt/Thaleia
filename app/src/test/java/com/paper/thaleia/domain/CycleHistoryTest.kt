package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleHistoryTest {
    @Test
    fun periodsAreNewestFirstWithDurationAndCycleLength() {
        val periods = buildPeriodHistory(
            listOf(
                Cycle(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5)),
                Cycle(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 3)),
            ),
        )
        assertEquals(2, periods.size)
        assertEquals(LocalDate.of(2026, 4, 1), periods[0].startDate)
        assertEquals(3, periods[0].durationDays)
        assertNull(periods[0].cycleLengthDays)
        assertEquals(LocalDate.of(2026, 3, 1), periods[1].startDate)
        assertEquals(5, periods[1].durationDays)
        assertEquals(31, periods[1].cycleLengthDays)
    }

    @Test
    fun singleDayPeriodHasOneDayDuration() {
        val periods = buildPeriodHistory(listOf(Cycle(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 1))))
        assertEquals(1, periods.single().durationDays)
    }

    @Test
    fun activePregnancyUsesStartDueAndProgress() {
        val state = PregnancyState(
            active = true,
            startDate = LocalDate.of(2026, 1, 1),
            dueDate = LocalDate.of(2026, 10, 8),
            termWeeks = 40,
        )
        val entries = buildPregnancyHistory(state, emptyList(), LocalDate.of(2026, 1, 15))
        val entry = entries.single()
        assertTrue(entry.isOngoing)
        assertEquals(LocalDate.of(2026, 1, 1), entry.startDate)
        assertEquals(LocalDate.of(2026, 10, 8), entry.dueDate)
        assertEquals(14, entry.durationDays)
        assertEquals(2, entry.progressWeeks)
        assertEquals(0, entry.progressDaysInWeek)
    }

    @Test
    fun pastPregnancyEventIsIncluded() {
        val events = listOf(
            ReproductiveEvent(
                id = 1,
                type = ReproductiveEventType.PREGNANCY,
                startDate = LocalDate.of(2025, 1, 1),
                endDate = LocalDate.of(2025, 9, 1),
            ),
            ReproductiveEvent(
                id = 2,
                type = ReproductiveEventType.PERIOD,
                startDate = LocalDate.of(2025, 1, 1),
            ),
        )
        val entries = buildPregnancyHistory(PregnancyState(), events, LocalDate.of(2026, 1, 1))
        val entry = entries.single()
        assertFalse(entry.isOngoing)
        assertEquals(243, entry.durationDays)
    }
}
