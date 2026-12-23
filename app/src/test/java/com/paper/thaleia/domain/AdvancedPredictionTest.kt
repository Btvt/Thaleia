package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AdvancedPredictionTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    private val cycles = listOf(
        Cycle(date(1, 1), date(1, 5)),
        Cycle(date(1, 29), date(2, 2)),
        Cycle(date(2, 26), date(3, 2)),
    )

    private fun stats(
        cycles: List<Cycle> = this.cycles,
        today: LocalDate = date(3, 10),
        predictionsEnabled: Boolean = true,
    ) = computeAdvancedStatistics(
        cycles = cycles,
        entries = emptyList<DayEntryValues>(),
        settings = CycleDurationSettings(),
        pregnancy = PregnancyState(),
        pregnancyLogs = emptyList(),
        pregnancyAppointments = emptyList(),
        today = today,
        predictionsEnabled = predictionsEnabled,
    )

    @Test
    fun `predictions are hidden when disabled`() {
        val enabled = stats(predictionsEnabled = true)
        val disabled = stats(predictionsEnabled = false)

        assertNotNull(enabled.prediction)
        assertNull(disabled.prediction)
        assertEquals(false, disabled.predictionsEnabled)
    }

    @Test
    fun `one cycle length is not enough to report regularity`() {
        val single = computeAdvancedStatistics(
            cycles = listOf(Cycle(date(1, 1)), Cycle(date(1, 29))),
            entries = emptyList(),
            settings = CycleDurationSettings(),
            pregnancy = PregnancyState(),
            pregnancyLogs = emptyList(),
            pregnancyAppointments = emptyList(),
            today = date(2, 10),
        )

        assertEquals(CycleRegularity.UNKNOWN, single.regularity)
    }
}
