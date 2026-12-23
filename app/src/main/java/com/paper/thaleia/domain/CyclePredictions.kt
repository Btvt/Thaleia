package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor

const val MIN_CYCLE_LENGTH_DAYS = 15
const val MAX_CYCLE_LENGTH_DAYS = 60
const val MAX_CYCLES_USED = 6
const val MIN_CYCLES_FOR_FERTILE_WINDOW = 3
const val MAX_CYCLE_VARIATION_DAYS = 7

data class FertileWindowResult(
    val fertileWindow: ClosedRange<LocalDate>?,
    val reason: String?
)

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
    // Ignore future period starts so the home cycle day matches the calendar day numbers.
    val latestStart = cycles
        .map { it.startDate }
        .filter { !it.isAfter(today) }
        .maxOrNull()
        ?: return null
    return (ChronoUnit.DAYS.between(latestStart, today) + 1).toInt()
}

fun estimateNextStart(
    cycles: List<Cycle>,
    settings: CycleDurationSettings = CycleDurationSettings(),
): LocalDate? {
    val starts = cycles.map { it.startDate }.distinct().sorted()
    if (starts.isEmpty()) return null

    val cycleLength = effectiveCycleLength(cycles, settings) ?: return null
    return starts.last().plusDays(cycleLength.toLong())
}

fun estimateOvulation(
    nextPeriodStart: LocalDate,
    settings: CycleDurationSettings = CycleDurationSettings(),
): LocalDate {
    val lutealDays = settings.sanitized().lutealPhaseDays ?: 14
    return nextPeriodStart.minusDays(lutealDays.toLong())
}

fun fertileWindow(
    cycles: List<Cycle>,
    today: LocalDate,
    settings: CycleDurationSettings = CycleDurationSettings(),
): FertileWindowResult {
    // Need at least 3 cycles to calculate a meaningful fertile window
    val starts = cycles.map { it.startDate }.distinct().sorted()
    if (starts.size < MIN_CYCLES_FOR_FERTILE_WINDOW) {
        return FertileWindowResult(
            fertileWindow = null,
            reason = "Need at least $MIN_CYCLES_FOR_FERTILE_WINDOW logged cycles"
        )
    }

    // Check if cycle lengths vary too much (more than 7 days difference)
    val cycleLengths = recentCycleLengths(cycles)
    if (cycleLengths.isNotEmpty()) {
        val maxCycleLength = cycleLengths.maxOrNull() ?: 0
        val minCycleLength = cycleLengths.minOrNull() ?: 0
        if (maxCycleLength - minCycleLength > MAX_CYCLE_VARIATION_DAYS) {
            return FertileWindowResult(
                fertileWindow = null,
                reason = "Cycle lengths vary too much (${maxCycleLength - minCycleLength} days)"
            )
        }
    }

    // Calculate next period start date
    val nextPeriodStart = estimateNextStart(cycles, settings) ?: return FertileWindowResult(
        fertileWindow = null,
        reason = "Could not estimate next period start"
    )

    // Calculate ovulation before the next period.
    val ovulationDate = estimateOvulation(nextPeriodStart, settings)

    // Fertile window: 5 days before ovulation to ovulation day (inclusive)
    val fertileWindowStart = ovulationDate.minusDays(5)
    val fertileWindowEnd = ovulationDate

    return FertileWindowResult(
        fertileWindow = fertileWindowStart..fertileWindowEnd,
        reason = null
    )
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
