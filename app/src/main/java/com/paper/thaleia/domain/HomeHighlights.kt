package com.paper.thaleia.domain

import java.time.LocalDate

/** Date ranges highlighted on the calendar when a Home cell is tapped. */
data class HomeHighlightRanges(
    val phase: CalendarDateRange? = null,
    val fertileWindow: CalendarDateRange? = null,
    val estimatedPeriod: CalendarDateRange? = null,
)

fun homeHighlightRanges(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    today: LocalDate,
    paused: Boolean = false,
    settings: CycleDurationSettings = CycleDurationSettings(),
): HomeHighlightRanges {
    if (paused) return HomeHighlightRanges()
    val sanitized = settings.sanitized()
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays
    val periodLength = effectivePeriodDuration(cycles, sanitized) ?: averagePeriodDurationDays

    val phase = currentPhaseRange(
        cycles = cycles,
        averageCycleLengthDays = cycleLength,
        averagePeriodDurationDays = periodLength,
        today = today,
        settings = sanitized,
    )
    val fertile = fertileWindow(cycles, today, sanitized).fertileWindow?.let { window ->
        CalendarDateRange(window.start, window.endInclusive)
    }
    val estimatedPeriod = estimateNextStart(cycles, sanitized)?.let { start ->
        val duration = (periodLength ?: 1).coerceAtLeast(1)
        CalendarDateRange(start, start.plusDays((duration - 1).toLong()))
    }
    return HomeHighlightRanges(
        phase = phase,
        fertileWindow = fertile,
        estimatedPeriod = estimatedPeriod,
    )
}

fun currentPhaseRange(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    today: LocalDate,
    settings: CycleDurationSettings = CycleDurationSettings(),
): CalendarDateRange? {
    val sanitized = settings.sanitized()
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays
    val periodLength = effectivePeriodDuration(cycles, sanitized) ?: averagePeriodDurationDays
    if (cycleLength == null || periodLength == null) return null
    if (cycleLength <= 0 || periodLength <= 0) return null
    val phase = cyclePhaseForDate(
        cycles = cycles,
        averageCycleLengthDays = cycleLength,
        averagePeriodDurationDays = periodLength,
        date = today,
        settings = sanitized,
    ) ?: return null
    val latestStart = cycles
        .map { it.startDate }
        .filter { !it.isAfter(today) }
        .maxOrNull()
        ?: return null
    val cycleEnd = latestStart.plusDays((cycleLength - 1).toLong())

    var start = today
    while (start > latestStart) {
        val previous = start.minusDays(1)
        if (phaseAt(cycles, cycleLength, periodLength, previous, sanitized) != phase) break
        start = previous
    }
    var end = today
    while (end < cycleEnd) {
        val next = end.plusDays(1)
        if (phaseAt(cycles, cycleLength, periodLength, next, sanitized) != phase) break
        end = next
    }
    return CalendarDateRange(start, end)
}

private fun phaseAt(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int,
    averagePeriodDurationDays: Int,
    date: LocalDate,
    settings: CycleDurationSettings,
): CyclePhase? = cyclePhaseForDate(
    cycles = cycles,
    averageCycleLengthDays = averageCycleLengthDays,
    averagePeriodDurationDays = averagePeriodDurationDays,
    date = date,
    settings = settings,
)
