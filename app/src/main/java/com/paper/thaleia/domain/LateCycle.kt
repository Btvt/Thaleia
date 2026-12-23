package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT = 60

sealed interface LateCycleStatus {
    data class Late(val daysLate: Int) : LateCycleStatus
    data object TooLongSinceLastStart : LateCycleStatus
}

fun lateCycleStatus(
    cycles: List<Cycle>,
    today: LocalDate,
    settings: CycleDurationSettings = CycleDurationSettings(),
): LateCycleStatus? {
    val latestStart = cycles.map { it.startDate }.maxOrNull() ?: return null
    if (latestStart.isAfter(today)) return null

    val estimatedStart = estimateNextStart(cycles, settings) ?: return null
    if (!today.isAfter(estimatedStart)) return null

    // Irregular cycles are not an error. Do not show an overdue notice when lengths vary widely.
    val recentLengths = recentCycleLengths(cycles)
    if (recentLengths.size >= 2 &&
        recentLengths.max() - recentLengths.min() > MAX_CYCLE_VARIATION_DAYS
    ) {
        return null
    }

    val daysSinceLastStart = ChronoUnit.DAYS.between(latestStart, today).toInt()
    if (daysSinceLastStart > MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT) {
        return LateCycleStatus.TooLongSinceLastStart
    }

    return LateCycleStatus.Late(
        daysLate = ChronoUnit.DAYS.between(estimatedStart, today).toInt(),
    )
}
