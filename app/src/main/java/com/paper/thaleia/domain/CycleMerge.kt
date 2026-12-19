package com.paper.thaleia.domain

import java.time.LocalDate

data class MergedCycle(
    val merged: Cycle,
    val absorbed: List<Cycle>,
)

fun mergeCycle(candidate: Cycle, existing: List<Cycle>): MergedCycle {
    var start = candidate.startDate
    var end = candidate.effectiveEnd()
    val absorbed = mutableListOf<Cycle>()
    val remaining = existing.toMutableList()

    var mergedAny = true
    while (mergedAny) {
        mergedAny = false
        val iterator = remaining.iterator()
        while (iterator.hasNext()) {
            val cycle = iterator.next()
            val cycleStart = cycle.startDate
            val cycleEnd = cycle.effectiveEnd()
            if (touchesOrOverlaps(start, end, cycleStart, cycleEnd)) {
                absorbed += cycle
                iterator.remove()
                start = minOf(start, cycleStart)
                end = maxOf(end, cycleEnd)
                mergedAny = true
            }
        }
    }

    val hasExplicitEnd = candidate.endDate != null || absorbed.any { it.endDate != null }
    val merged = Cycle(
        startDate = start,
        endDate = if (hasExplicitEnd) end else null,
    )
    return MergedCycle(merged = merged, absorbed = absorbed)
}

private fun Cycle.effectiveEnd(): LocalDate =
    endDate?.takeIf { !it.isBefore(startDate) } ?: startDate

private fun touchesOrOverlaps(
    firstStart: LocalDate,
    firstEnd: LocalDate,
    secondStart: LocalDate,
    secondEnd: LocalDate,
): Boolean =
    !firstStart.isAfter(secondEnd.plusDays(1)) && !secondStart.isAfter(firstEnd.plusDays(1))
