package com.paper.thaleia.domain

import java.time.LocalDate
import java.util.*

/**
 * Returns a warm message for the given cycle phase on a specific date.
 * The same message is returned for a given date and phase.
 */
fun cyclePhaseWarmMessage(phase: CyclePhase, date: LocalDate): String {
    val seed = date.toEpochDay().toInt()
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
    
    val index = Math.abs(seed) % messages.size
    return messages[index]
}