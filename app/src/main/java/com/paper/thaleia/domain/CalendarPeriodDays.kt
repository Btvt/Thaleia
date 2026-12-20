package com.paper.thaleia.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class MonthDayMarks(
    val loggedDays: Set<LocalDate>,
    val predictedDays: Set<LocalDate>,
    val phaseDays: Map<LocalDate, CyclePhase> = emptyMap(),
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
): MonthDayMarks {
    val monthStart = month.atDay(1)
    val monthEnd = month.atEndOfMonth()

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
        val duration = (averagePeriodDurationDays ?: 1).coerceAtLeast(1)
        val lastPredictedDay = estimatedNextStart.plusDays((duration - 1).toLong())
        val from = maxOf(estimatedNextStart, monthStart)
        val to = minOf(lastPredictedDay, monthEnd)
        if (from.isAfter(to)) emptySet() else datesBetween(from, to).toSet()
    }

    val predicted = predictedDays - loggedDays
    val phaseDays = buildMap {
        if (averageCycleLengthDays != null && averagePeriodDurationDays != null) {
            for (day in 1..month.lengthOfMonth()) {
                val date = month.atDay(day)
                cyclePhaseForDate(
                    cycles = cycles,
                    averageCycleLengthDays = averageCycleLengthDays,
                    averagePeriodDurationDays = averagePeriodDurationDays,
                    date = date,
                )?.let { phase -> put(date, phase) }
            }
            loggedDays.forEach { put(it, CyclePhase.MENSTRUAL) }
            predicted.forEach { put(it, CyclePhase.MENSTRUAL) }
        }
    }

    return MonthDayMarks(
        loggedDays = loggedDays,
        predictedDays = predicted,
        phaseDays = phaseDays,
    )
}

private fun datesBetween(from: LocalDate, to: LocalDate): List<LocalDate> =
    generateSequence(from) { current ->
        if (current < to) current.plusDays(1) else null
    }.toList()
