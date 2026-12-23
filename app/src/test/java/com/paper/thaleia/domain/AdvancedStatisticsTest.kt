package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AdvancedStatisticsTest {

    private fun cycles() = listOf(
        Cycle(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 4)),
        Cycle(LocalDate.of(2026, 1, 29), LocalDate.of(2026, 2, 1)),
        Cycle(LocalDate.of(2026, 2, 27), LocalDate.of(2026, 3, 2)),
        Cycle(LocalDate.of(2026, 3, 27), LocalDate.of(2026, 3, 30)),
    )

    @Test
    fun `cycle summary uses valid cycle lengths and gives a prediction range`() {
        val stats = computeAdvancedStatistics(
            cycles = cycles(),
            entries = emptyList(),
            settings = CycleDurationSettings(),
            pregnancy = PregnancyState(),
            pregnancyLogs = emptyList(),
            pregnancyAppointments = emptyList(),
            today = LocalDate.of(2026, 4, 10),
        )

        assertEquals(listOf(28, 29, 28), stats.cycleLengths.map { it.lengthDays })
        assertEquals(28, stats.averageCycleLengthDays)
        assertEquals(28, stats.shortestCycleDays)
        assertEquals(29, stats.longestCycleDays)
        assertEquals(CycleRegularity.REGULAR, stats.regularity)
        assertEquals(1, stats.variabilityDays)
        assertEquals(4, stats.averagePeriodDurationDays)
        val prediction = assertNotNull(stats.prediction).let { stats.prediction!! }
        assertEquals(LocalDate.of(2026, 4, 24), prediction.earliest)
        assertEquals(LocalDate.of(2026, 4, 25), prediction.latest)
        assertEquals(3, prediction.basedOnCycles)
    }

    @Test
    fun `single cycle widens the prediction range instead of false precision`() {
        val stats = computeAdvancedStatistics(
            cycles = listOf(
                Cycle(LocalDate.of(2026, 1, 1)),
                Cycle(LocalDate.of(2026, 1, 29)),
            ),
            entries = emptyList(),
            settings = CycleDurationSettings(),
            pregnancy = PregnancyState(),
            pregnancyLogs = emptyList(),
            pregnancyAppointments = emptyList(),
            today = LocalDate.of(2026, 2, 10),
        )

        val prediction = stats.prediction
        assertNotNull(prediction)
        assertEquals(LocalDate.of(2026, 2, 25), prediction!!.earliest)
        assertEquals(LocalDate.of(2026, 2, 27), prediction.latest)
    }

    @Test
    fun `irregular cycles are reported with variability`() {
        val stats = computeAdvancedStatistics(
            cycles = listOf(
                Cycle(LocalDate.of(2026, 1, 1)),
                Cycle(LocalDate.of(2026, 1, 21)),
                Cycle(LocalDate.of(2026, 3, 1)),
                Cycle(LocalDate.of(2026, 3, 25)),
            ),
            entries = emptyList(),
            settings = CycleDurationSettings(),
            pregnancy = PregnancyState(),
            pregnancyLogs = emptyList(),
            pregnancyAppointments = emptyList(),
            today = LocalDate.of(2026, 4, 1),
        )

        assertEquals(19, stats.variabilityDays)
        assertEquals(CycleRegularity.IRREGULAR, stats.regularity)
    }

    @Test
    fun `pregnancy summary reports progress and weights`() {
        val start = LocalDate.of(2026, 1, 1)
        val stats = computeAdvancedStatistics(
            cycles = emptyList(),
            entries = listOf(
                DayEntryValues(date = LocalDate.of(2026, 3, 1), isPregnancyDay = true),
                DayEntryValues(date = LocalDate.of(2026, 3, 2), isPregnancyDay = true),
            ),
            settings = CycleDurationSettings(),
            pregnancy = PregnancyState(
                active = true,
                startDate = start,
                dueDate = pregnancyDueDateFromLmp(start, PREGNANCY_TERM_WEEKS_FRANCE),
                termWeeks = PREGNANCY_TERM_WEEKS_FRANCE,
            ),
            pregnancyLogs = listOf(
                PregnancyLogEntry(LocalDate.of(2026, 2, 1), weightKg = 61f),
                PregnancyLogEntry(LocalDate.of(2026, 3, 1), weightKg = 63.5f),
            ),
            pregnancyAppointments = listOf(
                PregnancyAppointment(1, "Echo", LocalDate.of(2026, 3, 5)),
            ),
            today = LocalDate.of(2026, 3, 2),
        )

        val pregnancy = stats.pregnancy
        assertTrue(pregnancy.active)
        assertEquals(2, pregnancy.loggedDays)
        assertEquals(2, pregnancy.weightCount)
        assertEquals(61f, pregnancy.firstWeightKg)
        assertEquals(63.5f, pregnancy.latestWeightKg)
        assertEquals(1, pregnancy.appointmentCount)
        assertTrue(pregnancy.week != null && pregnancy.week!! >= 8)
        assertFalse(stats.hasAnyCycleData())
    }

    private fun AdvancedStatistics.hasAnyCycleData(): Boolean = cycleLengths.isNotEmpty()
}
