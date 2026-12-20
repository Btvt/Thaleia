package com.paper.thaleia.ui.home

import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.LateCycleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeUiStateTest {

    private val today = LocalDate.of(2025, 2, 3)

    @Test
    fun `maps cycles into home state`() {
        val cycles = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
        )

        val state = homeUiState(
            cycles = cycles,
            estimateDate = LocalDate.of(2025, 2, 26),
            averageCycleLengthDays = 28,
            today = today,
        )

        assertFalse(state.isLoading)
        assertTrue(state.hasCycles)
        assertEquals(LocalDate.of(2025, 2, 26), state.estimateDate)
        assertEquals(28, state.averageCycleLengthDays)
        assertEquals(5, state.averagePeriodDurationDays)
        assertEquals(1, state.cyclesInAverage)
        assertEquals(6, state.cycleDay)
        assertEquals(CyclePhase.FOLLICULAR, state.currentPhase)
        assertNull(state.lateCycleStatus)
        assertFalse(state.hasError)
    }

    @Test
    fun `maps a late cycle into home state`() {
        val cycles = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
        )

        val state = homeUiState(
            cycles = cycles,
            estimateDate = LocalDate.of(2025, 2, 26),
            averageCycleLengthDays = 28,
            today = LocalDate.of(2025, 2, 27),
        )

        assertEquals(LateCycleStatus.Late(daysLate = 1), state.lateCycleStatus)
        assertNull(state.currentPhase)
    }

    @Test
    fun `empty cycles produce empty state`() {
        val state = homeUiState(
            cycles = emptyList(),
            estimateDate = null,
            averageCycleLengthDays = null,
            today = today,
        )

        assertFalse(state.isLoading)
        assertFalse(state.hasCycles)
        assertNull(state.estimateDate)
        assertNull(state.averageCycleLengthDays)
        assertEquals(0, state.cyclesInAverage)
        assertNull(state.cycleDay)
    }
}
