package com.paper.thaleia.ui.home

import com.paper.thaleia.domain.cyclePhaseWarmMessage
import com.paper.thaleia.domain.CyclePhase
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals

class HomeScreenTest {
    
    @Test
    fun testCyclePhaseWarmMessageFunction() {
        val date = LocalDate.of(2023, 6, 15)
        
        // Test that the function works for all phases
        for (phase in CyclePhase.values()) {
            val message = cyclePhaseWarmMessage(phase, date)
            // Just verify it returns a non-null string
            assert(message.isNotEmpty())
        }
    }
}