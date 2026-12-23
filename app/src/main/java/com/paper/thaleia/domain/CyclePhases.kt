package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CyclePhase {
    MENSTRUAL,
    FOLLICULAR,
    OVULATORY,
    LUTEAL,
}

fun cyclePhaseForDate(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    date: LocalDate,
    settings: CycleDurationSettings = CycleDurationSettings(),
): CyclePhase? {
    val sanitized = settings.sanitized()
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays
    val periodLength = effectivePeriodDuration(cycles, sanitized) ?: averagePeriodDurationDays
    if (cycleLength == null || periodLength == null) return null
    if (cycles.any { it.containsDay(date) }) return CyclePhase.MENSTRUAL

    val latestStart = cycles
        .map { it.startDate }
        .filter { !it.isAfter(date) }
        .maxOrNull()
        ?: return null
    val cycleDay = ChronoUnit.DAYS.between(latestStart, date).toInt() + 1
    return cyclePhaseForCycleDay(
        cycleDay = cycleDay,
        averageCycleLengthDays = cycleLength,
        averagePeriodDurationDays = periodLength,
        settings = sanitized,
    )
}

/** Estimated phase for [date], replaced by [manualPhase] on [today] when the user chose one. */
fun resolvedCyclePhaseForDate(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    date: LocalDate,
    today: LocalDate,
    manualPhase: CyclePhase?,
    settings: CycleDurationSettings = CycleDurationSettings(),
): CyclePhase? {
    if (manualPhase != null && date == today) return manualPhase
    return cyclePhaseForDate(
        cycles = cycles,
        averageCycleLengthDays = averageCycleLengthDays,
        averagePeriodDurationDays = averagePeriodDurationDays,
        date = date,
        settings = settings,
    )
}

fun cyclePhaseForCycleDay(
    cycleDay: Int,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    settings: CycleDurationSettings = CycleDurationSettings(),
): CyclePhase? {
    if (cycleDay < 1) return null
    val sanitized = settings.sanitized()
    val cycleLength = sanitized.cycleLengthDays
        ?: sanitized.customPhaseSum()
        ?: averageCycleLengthDays
        ?: return null
    val periodLength = sanitized.periodDurationDays
        ?: averagePeriodDurationDays
        ?: return null
    if (cycleDay > cycleLength) return null
    return cyclePhaseRanges(
        cycleLengthDays = cycleLength,
        periodDurationDays = periodLength,
        settings = sanitized,
    ).phaseFor(cycleDay)
}
