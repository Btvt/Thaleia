package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor

const val MIN_CYCLE_LENGTH_DAYS = 15
const val MAX_CYCLE_LENGTH_DAYS = 60
const val MAX_CYCLES_USED = 6

fun recentCycleLengths(cycles: List<Cycle>): List<Int> {
    val starts = cycles.map { it.startDate }.distinct().sorted()
    if (starts.size < 2) return emptyList()

    return starts
        .zipWithNext { earlier, later -> ChronoUnit.DAYS.between(earlier, later).toInt() }
        .filter { it in MIN_CYCLE_LENGTH_DAYS..MAX_CYCLE_LENGTH_DAYS }
        .takeLast(MAX_CYCLES_USED)
}

fun averageCycleLength(cycles: List<Cycle>): Int? {
    val lengths = recentCycleLengths(cycles)
    if (lengths.isEmpty()) return null
    return roundHalfUp(lengths.average())
}

fun currentCycleDay(cycles: List<Cycle>, today: LocalDate): Int? {
    val latestStart = cycles.map { it.startDate }.maxOrNull() ?: return null
    if (latestStart.isAfter(today)) return null
    return (ChronoUnit.DAYS.between(latestStart, today) + 1).toInt()
}

fun estimateNextStart(cycles: List<Cycle>): LocalDate? {
    val starts = cycles.map { it.startDate }.distinct().sorted()
    if (starts.size < 2) return null

    val average = averageCycleLength(cycles) ?: return null
    return starts.last().plusDays(average.toLong())
}

fun averagePeriodDuration(cycles: List<Cycle>): Int? {
    val durations = cycles
        .distinctBy { it.startDate }
        .mapNotNull { cycle ->
            val end = cycle.endDate ?: return@mapNotNull null
            if (end.isBefore(cycle.startDate)) return@mapNotNull null
            (ChronoUnit.DAYS.between(cycle.startDate, end) + 1).toInt()
        }

    if (durations.isEmpty()) return null
    return roundHalfUp(durations.average())
}

private fun roundHalfUp(value: Double): Int = floor(value + 0.5).toInt()
