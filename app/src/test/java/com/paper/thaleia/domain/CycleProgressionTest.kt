package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CycleProgressionTest {

    private val regularCycles = listOf(
        Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
        Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
        Cycle(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2)),
    )

    @Test
    fun `normal cycle has one day per estimated cycle length and marks today`() {
        val progression = cycleProgression(
            cycles = regularCycles,
            averageCycleLengthDays = 28,
            averagePeriodDurationDays = 5,
            today = LocalDate.of(2025, 3, 1),
        )!!

        assertEquals(28, progression.days.size)
        assertEquals(LocalDate.of(2025, 2, 26), progression.startDate)
        assertEquals(LocalDate.of(2025, 3, 26), progression.endDate)
        assertEquals(3, progression.todayIndex)
        assertEquals(CyclePhase.MENSTRUAL, progression.currentPhase)
        assertEquals(CyclePhase.MENSTRUAL, progression.days[0].phase)
        assertEquals(CyclePhase.FOLLICULAR, progression.days[5].phase)
        assertEquals(true, progression.days[3].isToday)
    }

    @Test
    fun `late cycle keeps the days but has no current day marker or phase`() {
        val progression = cycleProgression(
            cycles = regularCycles,
            averageCycleLengthDays = 28,
            averagePeriodDurationDays = 5,
            today = LocalDate.of(2025, 3, 27),
        )!!

        assertEquals(28, progression.days.size)
        assertNull(progression.todayIndex)
        assertNull(progression.currentPhase)
        assertEquals(LocalDate.of(2025, 3, 26), progression.endDate)
    }

    @Test
    fun `no prediction hides the progression`() {
        assertNull(
            cycleProgression(
                cycles = listOf(Cycle(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 4))),
                averageCycleLengthDays = null,
                averagePeriodDurationDays = 4,
                today = LocalDate.of(2025, 3, 5),
            ),
        )
    }

    @Test
    fun `paused tracking hides the progression`() {
        assertNull(
            cycleProgression(
                cycles = regularCycles,
                averageCycleLengthDays = 28,
                averagePeriodDurationDays = 5,
                today = LocalDate.of(2025, 3, 1),
                paused = true,
            ),
        )
    }
}
