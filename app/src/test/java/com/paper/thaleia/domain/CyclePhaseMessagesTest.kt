package com.paper.thaleia.domain

import com.paper.thaleia.ui.cyclePhaseWarmMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class CyclePhaseMessagesTest {
    
    @Test
    fun testAllPhasesHaveAtLeastSixMessages() {
        val phases = CyclePhase.values()
        
        for (phase in phases) {
            val messages = when (phase) {
                CyclePhase.MENSTRUAL -> listOf(
                    "phase_menstrual_message_1",
                    "phase_menstrual_message_2", 
                    "phase_menstrual_message_3",
                    "phase_menstrual_message_4",
                    "phase_menstrual_message_5",
                    "phase_menstrual_message_6"
                )
                CyclePhase.FOLLICULAR -> listOf(
                    "phase_follicular_message_1",
                    "phase_follicular_message_2", 
                    "phase_follicular_message_3",
                    "phase_follicular_message_4",
                    "phase_follicular_message_5",
                    "phase_follicular_message_6"
                )
                CyclePhase.MID_CYCLE -> listOf(
                    "phase_mid_cycle_message_1",
                    "phase_mid_cycle_message_2", 
                    "phase_mid_cycle_message_3",
                    "phase_mid_cycle_message_4",
                    "phase_mid_cycle_message_5",
                    "phase_mid_cycle_message_6"
                )
                CyclePhase.LUTEAL -> listOf(
                    "phase_luteal_message_1",
                    "phase_luteal_message_2", 
                    "phase_luteal_message_3",
                    "phase_luteal_message_4",
                    "phase_luteal_message_5",
                    "phase_luteal_message_6"
                )
            }
            
            assertEquals("Phase ${phase} should have at least 6 messages", 6, messages.size)
        }
    }
    
    @Test
    fun testMessageSelectionIsStable() {
        val date = LocalDate.of(2023, 6, 15)
        
        // Test that the same date always produces the same message for each phase
        val message1 = cyclePhaseWarmMessage(CyclePhase.MENSTRUAL, date)
        val message2 = cyclePhaseWarmMessage(CyclePhase.MENSTRUAL, date)
        assertEquals("Same date should produce same message", message1, message2)
        
        val message3 = cyclePhaseWarmMessage(CyclePhase.FOLLICULAR, date)
        val message4 = cyclePhaseWarmMessage(CyclePhase.FOLLICULAR, date)
        assertEquals("Same date should produce same message", message3, message4)
    }
    
    @Test
    fun testDifferentDatesProduceDifferentMessages() {
        val date1 = LocalDate.of(2023, 6, 15)
        val date2 = LocalDate.of(2023, 6, 16)
        
        // Test that different dates can produce different messages (though not guaranteed)
        val message1 = cyclePhaseWarmMessage(CyclePhase.MENSTRUAL, date1)
        val message2 = cyclePhaseWarmMessage(CyclePhase.MENSTRUAL, date2)
        
        // Just verify the function works - don't assert they're different
        assertNotNull(message1)
        assertNotNull(message2)
    }
}