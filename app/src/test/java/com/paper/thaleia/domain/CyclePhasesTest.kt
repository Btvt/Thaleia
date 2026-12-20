package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CyclePhasesTest {

    private fun date(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)

    @Test
    fun `normal cycle phases have expected boundaries`() {
        assertEquals(CyclePhase.MENSTRUAL, phaseForDay(1, 28, 5))
        assertEquals(CyclePhase.MENSTRUAL, phaseForDay(5, 28, 5))
        assertEquals(CyclePhase.FOLLICULAR, phaseForDay(6, 28, 5))
        assertEquals(CyclePhase.FOLLICULAR, phaseForDay(12, 28, 5))
        assertEquals(CyclePhase.MID_CYCLE, phaseForDay(13, 28, 5))
        assertEquals(CyclePhase.MID_CYCLE, phaseForDay(15, 28, 5))
        assertEquals(CyclePhase.LUTEAL, phaseForDay(16, 28, 5))
        assertEquals(CyclePhase.LUTEAL, phaseForDay(28, 28, 5))
        assertNull(phaseForDay(29, 28, 5))
    }

    @Test
    fun `short cycle phases have expected boundaries`() {
        assertEquals(CyclePhase.MENSTRUAL, phaseForDay(1, 21, 4))
        assertEquals(CyclePhase.MENSTRUAL, phaseForDay(4, 21, 4))
        assertEquals(CyclePhase.FOLLICULAR, phaseForDay(5, 21, 4))
        assertEquals(CyclePhase.FOLLICULAR, phaseForDay(9, 21, 4))
        assertEquals(CyclePhase.MID_CYCLE, phaseForDay(10, 21, 4))
        assertEquals(CyclePhase.MID_CYCLE, phaseForDay(12, 21, 4))
        assertEquals(CyclePhase.LUTEAL, phaseForDay(13, 21, 4))
        assertEquals(CyclePhase.LUTEAL, phaseForDay(21, 21, 4))
        assertNull(phaseForDay(22, 21, 4))
    }

    @Test
    fun `long cycle phases have expected boundaries`() {
        assertEquals(CyclePhase.MENSTRUAL, phaseForDay(1, 35, 6))
        assertEquals(CyclePhase.MENSTRUAL, phaseForDay(6, 35, 6))
        assertEquals(CyclePhase.FOLLICULAR, phaseForDay(7, 35, 6))
        assertEquals(CyclePhase.FOLLICULAR, phaseForDay(16, 35, 6))
        assertEquals(CyclePhase.MID_CYCLE, phaseForDay(17, 35, 6))
        assertEquals(CyclePhase.MID_CYCLE, phaseForDay(19, 35, 6))
        assertEquals(CyclePhase.LUTEAL, phaseForDay(20, 35, 6))
        assertEquals(CyclePhase.LUTEAL, phaseForDay(35, 35, 6))
        assertNull(phaseForDay(36, 35, 6))
    }

    @Test
    fun `first day of a cycle is menstrual`() {
        assertEquals(CyclePhase.MENSTRUAL, phaseForDay(1, 28, 5))
    }

    @Test
    fun `last day of a cycle is luteal`() {
        assertEquals(CyclePhase.LUTEAL, phaseForDay(28, 28, 5))
    }

    @Test
    fun `logged period days stay menstrual even beyond the average duration`() {
        val cycles = listOf(Cycle(date(2025, 1, 1), date(2025, 1, 8)))

        assertEquals(
            CyclePhase.MENSTRUAL,
            cyclePhaseForDate(cycles, 28, 3, date(2025, 1, 8)),
        )
    }

    @Test
    fun `phase for a date uses the latest logged start`() {
        val cycles = listOf(
            Cycle(date(2025, 1, 1)),
            Cycle(date(2025, 1, 29)),
        )

        assertEquals(
            CyclePhase.FOLLICULAR,
            cyclePhaseForDate(cycles, 28, 5, date(2025, 2, 5)),
        )
    }

    @Test
    fun `no data gives no phase`() {
        assertNull(cyclePhaseForDate(emptyList(), null, null, date(2025, 1, 1)))
        assertNull(cyclePhaseForDate(emptyList(), 28, 5, date(2025, 1, 1)))
    }

    @Test
    fun `missing averages give no phase`() {
        val cycles = listOf(Cycle(date(2025, 1, 1)))

        assertNull(cyclePhaseForDate(cycles, null, 5, date(2025, 1, 10)))
        assertNull(cyclePhaseForDate(cycles, 28, null, date(2025, 1, 10)))
    }

    @Test
    fun `date after the expected cycle length has no phase`() {
        val cycles = listOf(Cycle(date(2025, 1, 1)))

        assertNull(cyclePhaseForDate(cycles, 28, 5, date(2025, 1, 29)))
    }

    private fun phaseForDay(
        cycleDay: Int,
        averageCycleLengthDays: Int,
        averagePeriodDurationDays: Int,
    ): CyclePhase? = cyclePhaseForCycleDay(
        cycleDay = cycleDay,
        averageCycleLengthDays = averageCycleLengthDays,
        averagePeriodDurationDays = averagePeriodDurationDays,
    )
}
