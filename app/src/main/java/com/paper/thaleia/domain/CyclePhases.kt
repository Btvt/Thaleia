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

    val ovulatoryDay = (cycleLength + 1) / 2
    val ovulatoryStart = maxOf(periodLength + 1, ovulatoryDay - 1)
    val ovulatoryEnd = minOf(cycleLength - 1, ovulatoryDay + 1)

    return when {
        ovulatoryStart <= ovulatoryEnd && cycleDay in ovulatoryStart..ovulatoryEnd ->
            CyclePhase.OVULATORY
        cycleDay < ovulatoryStart -> CyclePhase.FOLLICULAR
        else -> CyclePhase.LUTEAL
    }
}
