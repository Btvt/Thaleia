package com.paper.thaleia.ui.home

import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.ui.cyclePhaseWarmMessage
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeScreenTest {
    
    @Test
    fun testCyclePhaseWarmMessageFunction() {
        val date = LocalDate.of(2023, 6, 15)
        
        // Test that the function works for all phases
        for (phase in CyclePhase.values()) {
            val message = cyclePhaseWarmMessage(phase, date)
            assertTrue(message != 0)
        }
    }
}