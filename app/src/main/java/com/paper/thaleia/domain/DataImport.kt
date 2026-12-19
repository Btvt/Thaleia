package com.paper.thaleia.domain

import java.time.LocalDate

enum class ImportMode {
    REPLACE,
    MERGE,
}

data class ImportPlan(
    val periods: List<Cycle>,
    val dayLogs: List<DayLog>,
)

fun planDataImport(
    existingPeriods: List<Cycle>,
    existingDayLogs: List<DayLog>,
    export: ThaleiaExport,
    mode: ImportMode,
): ImportPlan = when (mode) {
    ImportMode.REPLACE -> ImportPlan(
        periods = mergePeriods(emptyList(), export.periods),
        dayLogs = mergeDayLogs(emptyList(), export.dayLogs),
    )
    ImportMode.MERGE -> ImportPlan(
        periods = mergePeriods(existingPeriods, export.periods),
        dayLogs = mergeDayLogs(existingDayLogs, export.dayLogs),
    )
}

private val periodOrder = compareBy<Cycle>({ it.startDate }, { it.endDate })

private fun mergePeriods(base: List<Cycle>, incoming: List<Cycle>): List<Cycle> {
    var merged = base.sortedWith(periodOrder)
    incoming.sortedWith(periodOrder).forEach { candidate ->
        val result = mergeCycle(candidate, merged)
        merged = (merged - result.absorbed.toSet() + result.merged).sortedWith(periodOrder)
    }
    return merged
}

private fun mergeDayLogs(existing: List<DayLog>, incoming: List<DayLog>): List<DayLog> {
    val byDate = LinkedHashMap<LocalDate, DayLog>()
    (existing + incoming).forEach { dayLog ->
        val normalized = dayLog.normalized()
        if (!normalized.isEmpty()) byDate[normalized.date] = normalized
    }
    return byDate.values.sortedBy { it.date }
}
