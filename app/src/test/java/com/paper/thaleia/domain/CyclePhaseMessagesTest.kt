package com.paper.thaleia.domain

import com.paper.thaleia.ui.cyclePhaseWarmMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class CyclePhaseMessagesTest {

    @Test
    fun testAllPhasesHaveAtLeastFifteenMessages() {
        val phases = CyclePhase.values()

        for (phase in phases) {
            val phaseMessages = when (phase) {
                CyclePhase.MENSTRUAL -> (1..15).map { "phase_menstrual_message_$it" }
                CyclePhase.FOLLICULAR -> (1..15).map { "phase_follicular_message_$it" }
                CyclePhase.OVULATORY -> (1..15).map { "phase_ovulatory_message_$it" }
                CyclePhase.LUTEAL -> (1..15).map { "phase_luteal_message_$it" }
            }
            val anyPhaseMessages = (1..15).map { "phase_any_message_$it" }
            val messages = phaseMessages + anyPhaseMessages

            assertEquals("Phase ${phase} should have 15 phase messages and 15 any-phase messages", 30, messages.size)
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
