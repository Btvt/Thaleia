package com.paper.thaleia.ui

import androidx.annotation.StringRes
import com.paper.thaleia.R
import com.paper.thaleia.domain.CyclePhase
import java.time.LocalDate
import kotlin.random.Random

private val anyPhaseMessages = listOf(
    R.string.phase_any_message_1,
    R.string.phase_any_message_2,
    R.string.phase_any_message_3,
    R.string.phase_any_message_4,
    R.string.phase_any_message_5,
    R.string.phase_any_message_6,
    R.string.phase_any_message_7,
    R.string.phase_any_message_8,
    R.string.phase_any_message_9,
    R.string.phase_any_message_10,
    R.string.phase_any_message_11,
    R.string.phase_any_message_12,
    R.string.phase_any_message_13,
    R.string.phase_any_message_14,
    R.string.phase_any_message_15,
    R.string.phase_any_message_16,
)

@StringRes
fun cyclePhaseWarmMessages(phase: CyclePhase): List<Int> = phaseMessages(phase) + anyPhaseMessages

@StringRes
private fun phaseMessages(phase: CyclePhase): List<Int> = when (phase) {
    CyclePhase.MENSTRUAL -> listOf(
        R.string.phase_menstrual_message_1,
        R.string.phase_menstrual_message_2,
        R.string.phase_menstrual_message_3,
        R.string.phase_menstrual_message_4,
        R.string.phase_menstrual_message_5,
        R.string.phase_menstrual_message_6,
        R.string.phase_menstrual_message_7,
        R.string.phase_menstrual_message_8,
        R.string.phase_menstrual_message_9,
        R.string.phase_menstrual_message_10,
        R.string.phase_menstrual_message_11,
        R.string.phase_menstrual_message_12,
        R.string.phase_menstrual_message_13,
        R.string.phase_menstrual_message_14,
        R.string.phase_menstrual_message_15,
    )

    CyclePhase.FOLLICULAR -> listOf(
        R.string.phase_follicular_message_1,
        R.string.phase_follicular_message_2,
        R.string.phase_follicular_message_3,
        R.string.phase_follicular_message_4,
        R.string.phase_follicular_message_5,
        R.string.phase_follicular_message_6,
        R.string.phase_follicular_message_7,
        R.string.phase_follicular_message_8,
        R.string.phase_follicular_message_9,
        R.string.phase_follicular_message_10,
        R.string.phase_follicular_message_11,
        R.string.phase_follicular_message_12,
        R.string.phase_follicular_message_13,
        R.string.phase_follicular_message_14,
        R.string.phase_follicular_message_15,
    )

    CyclePhase.OVULATORY -> listOf(
        R.string.phase_ovulatory_message_1,
        R.string.phase_ovulatory_message_2,
        R.string.phase_ovulatory_message_3,
        R.string.phase_ovulatory_message_4,
        R.string.phase_ovulatory_message_5,
        R.string.phase_ovulatory_message_6,
        R.string.phase_ovulatory_message_7,
        R.string.phase_ovulatory_message_8,
        R.string.phase_ovulatory_message_9,
        R.string.phase_ovulatory_message_10,
        R.string.phase_ovulatory_message_11,
        R.string.phase_ovulatory_message_12,
        R.string.phase_ovulatory_message_13,
        R.string.phase_ovulatory_message_14,
        R.string.phase_ovulatory_message_15,
    )

    CyclePhase.LUTEAL -> listOf(
        R.string.phase_luteal_message_1,
        R.string.phase_luteal_message_2,
        R.string.phase_luteal_message_3,
        R.string.phase_luteal_message_4,
        R.string.phase_luteal_message_5,
        R.string.phase_luteal_message_6,
        R.string.phase_luteal_message_7,
        R.string.phase_luteal_message_8,
        R.string.phase_luteal_message_9,
        R.string.phase_luteal_message_10,
        R.string.phase_luteal_message_11,
        R.string.phase_luteal_message_12,
        R.string.phase_luteal_message_13,
        R.string.phase_luteal_message_14,
        R.string.phase_luteal_message_15,
    )
}

/**
 * Returns a warm message for the given cycle phase on a specific date.
 * The same message is returned for a given date and phase.
 */
@StringRes
fun cyclePhaseWarmMessage(phase: CyclePhase, date: LocalDate): Int {
    val messages = cyclePhaseWarmMessages(phase)
    val seed = date.toEpochDay().toInt()
    val index = Math.abs(seed) % messages.size
    return messages[index]
}

/**
 * Returns a random warm message for the given phase.
 */
@StringRes
fun randomCyclePhaseWarmMessage(phase: CyclePhase, random: Random = Random.Default): Int {
    val messages = cyclePhaseWarmMessages(phase)
    return messages[random.nextInt(messages.size)]
}

/**
 * Returns a random warm message for the given phase that is different from [currentRes].
 * If the phase has only one message, returns [currentRes].
 */
@StringRes
fun nextCyclePhaseWarmMessage(
    phase: CyclePhase,
    @StringRes currentRes: Int,
    random: Random = Random.Default,
): Int {
    val others = cyclePhaseWarmMessages(phase).filter { it != currentRes }
    if (others.isEmpty()) return currentRes
    return others[random.nextInt(others.size)]
}
