package com.paper.thaleia.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class MonthDayMarks(
    val loggedDays: Set<LocalDate>,
    val predictedDays: Set<LocalDate>,
    val phaseDays: Map<LocalDate, CyclePhase> = emptyMap(),
    val fertileDays: Set<LocalDate> = emptySet(),
    val cycleDayNumbers: Map<LocalDate, Int> = emptyMap(),
)

fun monthGridDates(month: YearMonth): List<LocalDate?> {
    val firstDay = month.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
    val trailingBlanks = (7 - (leadingBlanks + days.size) % 7) % 7
    return List(leadingBlanks) { null } + days + List(trailingBlanks) { null }
}

fun monthDayMarks(
    cycles: List<Cycle>,
    estimatedNextStart: LocalDate?,
    averagePeriodDurationDays: Int?,
    month: YearMonth,
    averageCycleLengthDays: Int? = null,
    paused: Boolean = false,
    settings: CycleDurationSettings = CycleDurationSettings(),
): MonthDayMarks {
    val monthStart = month.atDay(1)
    val monthEnd = month.atEndOfMonth()
    val sanitized = settings.sanitized()
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays
    val effectivePeriodDuration = sanitized.periodDurationDays ?: averagePeriodDurationDays

    val loggedDays = buildSet {
        cycles.forEach { cycle ->
            val lastDay = cycle.endDate
                ?.takeIf { !it.isBefore(cycle.startDate) }
                ?: cycle.startDate
            val from = maxOf(cycle.startDate, monthStart)
            val to = minOf(lastDay, monthEnd)
            if (!from.isAfter(to)) {
                addAll(datesBetween(from, to))
            }
        }
    }

    val predictedDays = if (estimatedNextStart == null) {
        emptySet()
    } else {
        val duration = (effectivePeriodDuration ?: 1).coerceAtLeast(1)
        val lastPredictedDay = estimatedNextStart.plusDays((duration - 1).toLong())
        val from = maxOf(estimatedNextStart, monthStart)
        val to = minOf(lastPredictedDay, monthEnd)
        if (from.isAfter(to)) emptySet() else datesBetween(from, to).toSet()
    }

    val predicted = predictedDays - loggedDays
    val phaseDays = buildMap {
        if (cycleLength != null && effectivePeriodDuration != null) {
            for (day in 1..month.lengthOfMonth()) {
                val date = month.atDay(day)
                cyclePhaseForDate(
                    cycles = cycles,
                    averageCycleLengthDays = cycleLength,
                    averagePeriodDurationDays = effectivePeriodDuration,
                    date = date,
                    settings = sanitized,
                )?.let { phase -> put(date, phase) }
            }
            loggedDays.forEach { put(it, CyclePhase.MENSTRUAL) }
            predicted.forEach { put(it, CyclePhase.MENSTRUAL) }
        }
    }

    val starts = cycles.map { it.startDate }.distinct().sorted()
    // Stop counting cycle days after the last estimated period finishes.
    val lastRelevantDay = if (estimatedNextStart != null) {
        val duration = (effectivePeriodDuration ?: 1).coerceAtLeast(1)
        estimatedNextStart.plusDays((duration - 1).toLong())
    } else {
        null
    }
    val cycleDayNumbers = buildMap {
        if (starts.isNotEmpty()) {
            for (day in 1..month.lengthOfMonth()) {
                val date = month.atDay(day)
                if (lastRelevantDay != null && date.isAfter(lastRelevantDay)) continue
                val latestStart = starts.lastOrNull { !it.isAfter(date) } ?: continue
                put(date, (ChronoUnit.DAYS.between(latestStart, date) + 1).toInt())
            }
        }
    }

    return MonthDayMarks(
        loggedDays = loggedDays,
        predictedDays = predicted,
        phaseDays = phaseDays,
        fertileDays = fertileDaysInMonth(cycles, month, paused, sanitized),
        cycleDayNumbers = cycleDayNumbers,
    )
}

/** Estimated fertile-window days inside [month], or none when paused or no window exists. */
fun fertileDaysInMonth(
    cycles: List<Cycle>,
    month: YearMonth,
    paused: Boolean = false,
    settings: CycleDurationSettings = CycleDurationSettings(),
): Set<LocalDate> {
    if (paused) return emptySet()
    val window = fertileWindow(cycles, month.atDay(1), settings).fertileWindow ?: return emptySet()
    val monthStart = month.atDay(1)
    val monthEnd = month.atEndOfMonth()
    val from = maxOf(window.start, monthStart)
    val to = minOf(window.endInclusive, monthEnd)
    return if (from.isAfter(to)) emptySet() else datesBetween(from, to).toSet()
}

private fun datesBetween(from: LocalDate, to: LocalDate): List<LocalDate> =
    generateSequence(from) { current ->
        if (current < to) current.plusDays(1) else null
    }.toList()
