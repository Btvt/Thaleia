package com.paper.thaleia.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class MonthDayMarks(
    val loggedDays: Set<LocalDate>,
    val predictedDays: Set<LocalDate>,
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

    return MonthDayMarks(
        loggedDays = loggedDays,
        predictedDays = predictedDays - loggedDays,
    )
}

private fun datesBetween(from: LocalDate, to: LocalDate): List<LocalDate> =
    generateSequence(from) { current ->
        if (current < to) current.plusDays(1) else null
    }.toList()
