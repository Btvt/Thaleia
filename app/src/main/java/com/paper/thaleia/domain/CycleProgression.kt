package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CycleProgressionDay(
    val date: LocalDate,
    val phase: CyclePhase,
    val isToday: Boolean,
)

/** One row of days from the last period start up to the estimated next start. */
data class CycleProgression(
    val days: List<CycleProgressionDay>,
    val todayIndex: Int?,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val currentPhase: CyclePhase?,
)

fun cycleProgression(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    today: LocalDate,
    paused: Boolean = false,
): CycleProgression? {
    if (paused) return null
    if (averageCycleLengthDays == null || averageCycleLengthDays <= 0) return null
    if (averagePeriodDurationDays == null || averagePeriodDurationDays <= 0) return null
    val latestStart = cycles
        .map { it.startDate }
        .filter { !it.isAfter(today) }
        .maxOrNull()
        ?: return null
    val estimate = estimateNextStart(cycles) ?: return null
    val totalDays = ChronoUnit.DAYS.between(latestStart, estimate).toInt()
    if (totalDays <= 0) return null

    val days = (0 until totalDays).map { offset ->
        val date = latestStart.plusDays(offset.toLong())
        val phase = cyclePhaseForDate(
            cycles = cycles,
            averageCycleLengthDays = averageCycleLengthDays,
            averagePeriodDurationDays = averagePeriodDurationDays,
            date = date,
        ) ?: cyclePhaseForCycleDay(
            cycleDay = offset + 1,
            averageCycleLengthDays = averageCycleLengthDays,
            averagePeriodDurationDays = averagePeriodDurationDays,
        ) ?: CyclePhase.LUTEAL
        CycleProgressionDay(
            date = date,
            phase = phase,
            isToday = date == today,
        )
    }
    val todayIndex = days.indexOfFirst { it.date == today }.takeIf { it >= 0 }
    val currentPhase = cyclePhaseForDate(
        cycles = cycles,
        averageCycleLengthDays = averageCycleLengthDays,
        averagePeriodDurationDays = averagePeriodDurationDays,
        date = today,
    )
    return CycleProgression(
        days = days,
        todayIndex = todayIndex,
        startDate = latestStart,
        endDate = estimate,
        currentPhase = currentPhase,
    )
}
