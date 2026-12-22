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
): HomeHighlightRanges {
    if (paused) return HomeHighlightRanges()

    val phase = currentPhaseRange(
        cycles = cycles,
        averageCycleLengthDays = averageCycleLengthDays,
        averagePeriodDurationDays = averagePeriodDurationDays,
        today = today,
    )
    val fertile = fertileWindow(cycles, today).fertileWindow?.let { window ->
        CalendarDateRange(window.start, window.endInclusive)
    }
    val estimatedPeriod = estimateNextStart(cycles)?.let { start ->
        val duration = (averagePeriodDurationDays ?: 1).coerceAtLeast(1)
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
): CalendarDateRange? {
    if (averageCycleLengthDays == null || averagePeriodDurationDays == null) return null
    if (averageCycleLengthDays <= 0 || averagePeriodDurationDays <= 0) return null
    val phase = cyclePhaseForDate(
        cycles = cycles,
        averageCycleLengthDays = averageCycleLengthDays,
        averagePeriodDurationDays = averagePeriodDurationDays,
        date = today,
    ) ?: return null
    val latestStart = cycles
        .map { it.startDate }
        .filter { !it.isAfter(today) }
        .maxOrNull()
        ?: return null
    val cycleEnd = latestStart.plusDays((averageCycleLengthDays - 1).toLong())

    var start = today
    while (start > latestStart) {
        val previous = start.minusDays(1)
        if (phaseAt(cycles, averageCycleLengthDays, averagePeriodDurationDays, previous) != phase) break
        start = previous
    }
    var end = today
    while (end < cycleEnd) {
        val next = end.plusDays(1)
        if (phaseAt(cycles, averageCycleLengthDays, averagePeriodDurationDays, next) != phase) break
        end = next
    }
    return CalendarDateRange(start, end)
}

private fun phaseAt(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int,
    averagePeriodDurationDays: Int,
    date: LocalDate,
): CyclePhase? = cyclePhaseForDate(
    cycles = cycles,
    averageCycleLengthDays = averageCycleLengthDays,
    averagePeriodDurationDays = averagePeriodDurationDays,
    date = date,
)
