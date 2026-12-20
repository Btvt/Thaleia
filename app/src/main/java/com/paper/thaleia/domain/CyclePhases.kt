package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CyclePhase {
    MENSTRUAL,
    FOLLICULAR,
    MID_CYCLE,
    LUTEAL,
}

fun CyclePhase.labelRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual
    CyclePhase.FOLLICULAR -> R.string.phase_follicular
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle
    CyclePhase.LUTEAL -> R.string.phase_luteal
}

fun CyclePhase.descriptionRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_description
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_description
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_description
    CyclePhase.LUTEAL -> R.string.phase_luteal_description
}

fun CyclePhase.feelingsRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_feelings
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_feelings
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_feelings
    CyclePhase.LUTEAL -> R.string.phase_luteal_feelings
}

fun CyclePhase.pregnancyLikelihoodRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_pregnancy
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_pregnancy
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_pregnancy
    CyclePhase.LUTEAL -> R.string.phase_luteal_pregnancy
}

fun CyclePhase.tipsRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_tips
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_tips
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_tips
    CyclePhase.LUTEAL -> R.string.phase_luteal_tips
}

fun cyclePhaseForDate(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    date: LocalDate,
): CyclePhase? {
    if (averageCycleLengthDays == null || averagePeriodDurationDays == null) return null
    if (cycles.any { it.containsDay(date) }) return CyclePhase.MENSTRUAL

    val latestStart = cycles
        .map { it.startDate }
        .filter { !it.isAfter(date) }
        .maxOrNull()
        ?: return null
    val cycleDay = ChronoUnit.DAYS.between(latestStart, date).toInt() + 1
    return cyclePhaseForCycleDay(
        cycleDay = cycleDay,
        averageCycleLengthDays = averageCycleLengthDays,
        averagePeriodDurationDays = averagePeriodDurationDays,
    )
}

fun cyclePhaseForCycleDay(
    cycleDay: Int,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
): CyclePhase? {
    if (cycleDay < 1) return null
    val cycleLength = averageCycleLengthDays?.takeIf { it > 0 } ?: return null
    val periodLength = averagePeriodDurationDays?.takeIf { it > 0 } ?: return null
    if (cycleDay > cycleLength) return null
    if (cycleDay <= periodLength) return CyclePhase.MENSTRUAL

    val midCycleDay = (cycleLength + 1) / 2
    val midCycleStart = maxOf(periodLength + 1, midCycleDay - 1)
    val midCycleEnd = minOf(cycleLength - 1, midCycleDay + 1)

    return when {
        midCycleStart <= midCycleEnd && cycleDay in midCycleStart..midCycleEnd ->
            CyclePhase.MID_CYCLE
        cycleDay < midCycleStart -> CyclePhase.FOLLICULAR
        else -> CyclePhase.LUTEAL
    }
}
