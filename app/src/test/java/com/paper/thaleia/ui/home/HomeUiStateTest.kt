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
        assertEquals(LocalDate.of(2025, 1, 29), state.lastCycleStart)
        assertEquals(LocalDate.of(2025, 2, 2), state.lastCycleEnd)
        assertEquals(LocalDate.of(2025, 2, 26), state.highlights.estimatedPeriod?.startDate)
        assertEquals(5, state.progression?.todayIndex)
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
        assertNull(state.lastCycleStart)
        assertNull(state.lastCycleEnd)
        assertNull(state.progression)
    }

    @Test
    fun `open cycle has a start but no end`() {
        val state = homeUiState(
            cycles = listOf(Cycle(LocalDate.of(2025, 1, 29), endDate = null)),
            estimateDate = null,
            averageCycleLengthDays = null,
            today = today,
        )

        assertEquals(LocalDate.of(2025, 1, 29), state.lastCycleStart)
        assertNull(state.lastCycleEnd)
    }

    @Test
    fun `paused tracking hides highlights and progression`() {
        val cycles = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
            Cycle(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2)),
        )

        val state = homeUiState(
            cycles = cycles,
            estimateDate = LocalDate.of(2025, 3, 26),
            averageCycleLengthDays = 28,
            today = LocalDate.of(2025, 3, 1),
            paused = true,
        )

        assertNull(state.highlights.phase)
        assertNull(state.highlights.fertileWindow)
        assertNull(state.highlights.estimatedPeriod)
        assertNull(state.progression)
    }
}
