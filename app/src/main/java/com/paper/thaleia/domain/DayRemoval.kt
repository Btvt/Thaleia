package com.paper.thaleia.domain

import java.time.LocalDate

data class DayRemovalResult(
    val remainingPeriods: List<Cycle>,
    val removedPeriods: List<Cycle>,
    val addedPeriods: List<Cycle>,
)

fun removeDayFromCycles(cycles: List<Cycle>, day: LocalDate): DayRemovalResult {
    val removedPeriods = cycles.filter { it.containsDay(day) }
    if (removedPeriods.isEmpty()) {
        return DayRemovalResult(
            remainingPeriods = cycles,
            removedPeriods = emptyList(),
            addedPeriods = emptyList(),
        )
    }

    val addedPeriods = removedPeriods.flatMap { cycle ->
        val end = cycle.effectiveEnd()
        when (day) {
            cycle.startDate -> if (cycle.startDate == end) {
                emptyList()
            } else {
                listOf(Cycle(startDate = day.plusDays(1), endDate = end))
            }

            end -> listOf(Cycle(startDate = cycle.startDate, endDate = day.minusDays(1)))

            else -> listOf(
                Cycle(startDate = cycle.startDate, endDate = day.minusDays(1)),
                Cycle(startDate = day.plusDays(1), endDate = end),
            )
        }
    }

    val remainingPeriods = (cycles - removedPeriods.toSet() + addedPeriods)
        .sortedBy { it.startDate }

    return DayRemovalResult(
        remainingPeriods = remainingPeriods,
        removedPeriods = removedPeriods,
        addedPeriods = addedPeriods,
    )
}

fun Cycle.containsDay(day: LocalDate): Boolean {
    val end = effectiveEnd()
    return !day.isBefore(startDate) && !day.isAfter(end)
}

fun daysRemovedFromPeriods(previous: List<Cycle>, current: List<Cycle>): Set<LocalDate> {
    val previousDays = previous.flatMapTo(mutableSetOf()) { it.inclusiveDays() }
    val currentDays = current.flatMapTo(mutableSetOf()) { it.inclusiveDays() }
    return previousDays - currentDays
}

private fun Cycle.inclusiveDays(): List<LocalDate> {
    val end = effectiveEnd()
    return generateSequence(startDate) { day ->
        if (day < end) day.plusDays(1) else null
    }.toList()
}

private fun Cycle.effectiveEnd(): LocalDate =
    endDate?.takeIf { !it.isBefore(startDate) } ?: startDate
