package com.paper.thaleia.ui

import androidx.annotation.StringRes
import com.paper.thaleia.R
import com.paper.thaleia.domain.CyclePhase
import java.time.LocalDate
import java.util.*

/**
 * Returns a warm message for the given cycle phase on a specific date.
 * The same message is returned for a given date and phase.
 */
@StringRes
fun cyclePhaseWarmMessage(phase: CyclePhase, date: LocalDate): Int {
    val seed = date.toEpochDay().toInt()
    val messages = when (phase) {
        CyclePhase.MENSTRUAL -> listOf(
            R.string.phase_menstrual_message_1,
            R.string.phase_menstrual_message_2, 
            R.string.phase_menstrual_message_3,
            R.string.phase_menstrual_message_4,
            R.string.phase_menstrual_message_5,
            R.string.phase_menstrual_message_6
        )
        CyclePhase.FOLLICULAR -> listOf(
            R.string.phase_follicular_message_1,
            R.string.phase_follicular_message_2, 
            R.string.phase_follicular_message_3,
            R.string.phase_follicular_message_4,
            R.string.phase_follicular_message_5,
            R.string.phase_follicular_message_6
        )
        CyclePhase.MID_CYCLE -> listOf(
            R.string.phase_mid_cycle_message_1,
            R.string.phase_mid_cycle_message_2, 
            R.string.phase_mid_cycle_message_3,
            R.string.phase_mid_cycle_message_4,
            R.string.phase_mid_cycle_message_5,
            R.string.phase_mid_cycle_message_6
        )
        CyclePhase.LUTEAL -> listOf(
            R.string.phase_luteal_message_1,
            R.string.phase_luteal_message_2, 
            R.string.phase_luteal_message_3,
            R.string.phase_luteal_message_4,
            R.string.phase_luteal_message_5,
            R.string.phase_luteal_message_6
        )
    }
    
    val index = Math.abs(seed) % messages.size
    return messages[index]
}