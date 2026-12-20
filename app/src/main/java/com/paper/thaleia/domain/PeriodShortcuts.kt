package com.paper.thaleia.domain

import java.time.LocalDate

sealed interface StartPeriodTodayResult {
    data class Applied(
        val merged: Cycle,
        val absorbed: List<Cycle>,
    ) : StartPeriodTodayResult

    data object AlreadyCovered : StartPeriodTodayResult
}

sealed interface EndPeriodTodayResult {
    data class Applied(
        val target: Cycle,
        val merged: Cycle,
        val absorbed: List<Cycle>,
    ) : EndPeriodTodayResult

    data object NoOpenPeriod : EndPeriodTodayResult

    data object EndBeforeStart : EndPeriodTodayResult
}

fun startPeriodToday(existing: List<Cycle>, today: LocalDate): StartPeriodTodayResult {
    if (existing.any { it.covers(today) }) {
        return StartPeriodTodayResult.AlreadyCovered
    }
    val result = mergeCycle(Cycle(startDate = today), existing)
    return StartPeriodTodayResult.Applied(
        merged = result.merged,
        absorbed = result.absorbed,
    )
}

fun endPeriodToday(existing: List<Cycle>, today: LocalDate): EndPeriodTodayResult {
    val target = existing
        .filter { it.endDate == null }
        .maxByOrNull { it.startDate }
        ?: return EndPeriodTodayResult.NoOpenPeriod
    if (today.isBefore(target.startDate)) {
        return EndPeriodTodayResult.EndBeforeStart
    }
    val others = existing.toMutableList().also { it.remove(target) }
    val result = mergeCycle(target.copy(endDate = today), others)
    return EndPeriodTodayResult.Applied(
        target = target,
        merged = result.merged,
        absorbed = result.absorbed,
    )
}

private fun Cycle.covers(date: LocalDate): Boolean =
    !date.isBefore(startDate) && (endDate == null || !date.isAfter(endDate))
