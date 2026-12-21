package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CyclePauseTest {
    
    @Test
    fun testAverageCycleLengthExcludingPause_NoPause() {
        // Test normal calculation without pause
        val cycle1 = Cycle(
            startDate = LocalDate.of(2023, 1, 1),
            endDate = LocalDate.of(2023, 1, 5)
        )
        val cycle2 = Cycle(
            startDate = LocalDate.of(2023, 1, 6),
            endDate = LocalDate.of(2023, 1, 10)
        )
        
        val cycles = listOf(cycle1, cycle2)
        val result = calculateAverageCycleLengthExcludingPause(cycles)
        assertEquals(5, result) // (5 + 5) / 2 = 5
    }
    
    @Test
    fun testAverageCycleLengthExcludingPause_PauseAcrossCycles() {
        // Test pause that affects multiple cycles
        val cycle1 = Cycle(
            startDate = LocalDate.of(2023, 1, 1),
            endDate = LocalDate.of(2023, 1, 5)
        )
        val cycle2 = Cycle(
            startDate = LocalDate.of(2023, 1, 6),
            endDate = LocalDate.of(2023, 1, 10)
        )
        val cycle3 = Cycle(
            startDate = LocalDate.of(2023, 1, 11),
            endDate = LocalDate.of(2023, 1, 15)
        )
        
        val cycles = listOf(cycle1, cycle2, cycle3)
        // Pause from Jan 7 to Jan 9 (affects only cycle2)
        val pauseStart = LocalDate.of(2023, 1, 7)
        val pauseEnd = LocalDate.of(2023, 1, 9)
        
        val result = calculateAverageCycleLengthExcludingPause(cycles, pauseStart, pauseEnd)
        assertEquals(5, result) // (5 + 5) / 2 = 5 (cycle1 and cycle3 unaffected, cycle2 excluded)
    }
    
    @Test
    fun testAverageCycleLengthExcludingPause_ResumeAfterLongPause() {
        // Test resume after long pause
        val cycle1 = Cycle(
            startDate = LocalDate.of(2023, 1, 1),
            endDate = LocalDate.of(2023, 1, 5)
        )
        val cycle2 = Cycle(
            startDate = LocalDate.of(2023, 2, 1),
            endDate = LocalDate.of(2023, 2, 5)
        )
        
        val cycles = listOf(cycle1, cycle2)
        // Pause from Jan 10 to Jan 20 (between cycles)
        val pauseStart = LocalDate.of(2023, 1, 10)
        val pauseEnd = LocalDate.of(2023, 1, 20)
        
        val result = calculateAverageCycleLengthExcludingPause(cycles, pauseStart, pauseEnd)
        assertEquals(5, result) // Should still be 5 since pause doesn't affect calculation
    }
    
    @Test
    fun testAverageCycleLengthExcludingPause_PauseCoversAllCycles() {
        // Test pause that covers all cycles
        val cycle1 = Cycle(
            startDate = LocalDate.of(2023, 1, 1),
            endDate = LocalDate.of(2023, 1, 5)
        )
        val cycle2 = Cycle(
            startDate = LocalDate.of(2023, 1, 6),
            endDate = LocalDate.of(2023, 1, 10)
        )
        
        val cycles = listOf(cycle1, cycle2)
        // Pause from Jan 1 to Jan 15 (covers all cycles)
        val pauseStart = LocalDate.of(2023, 1, 1)
        val pauseEnd = LocalDate.of(2023, 1, 15)
        
        val result = calculateAverageCycleLengthExcludingPause(cycles, pauseStart, pauseEnd)
        assertEquals(null, result) // Should return null since no cycles remain after filtering
    }
}