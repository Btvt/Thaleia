package com.paper.thaleia.domain

import com.paper.thaleia.data.local.DayEntry
import java.time.LocalDate
import java.util.TreeMap

enum class ImportMode {
    REPLACE,
    MERGE,
}

data class ImportPlan(
    val periods: List<Cycle>,
    val dayLogs: List<DayLog>,
)

data class DayEntryImportPlan(
    val dayEntries: List<DayEntry>,
)

fun planDayEntryImport(
    existingDayEntries: List<DayEntry>,
    export: ThaleiaExport,
    mode: ImportMode,
): DayEntryImportPlan {
    val incoming = export.resolvedDayEntries()
    return when (mode) {
        ImportMode.REPLACE -> DayEntryImportPlan(normalizeDayEntries(incoming))
        ImportMode.MERGE -> DayEntryImportPlan(
            normalizeDayEntries(existingDayEntries).let { existing ->
                mergeDayEntries(existing, incoming)
            },
        )
    }
}

fun ThaleiaExport.resolvedDayEntries(): List<DayEntry> =
    if (dayEntries.isNotEmpty()) {
        dayEntries
    } else {
        convertLegacyToDayEntries(periods, dayLogs)
    }

fun convertLegacyToDayEntries(
    periods: List<Cycle>,
    dayLogs: List<DayLog>,
): List<DayEntry> {
    val entries = TreeMap<LocalDate, DayEntry>()
    periods.forEach { cycle ->
        val endDate = cycle.endDate ?: cycle.startDate
        var day = cycle.startDate
        while (!day.isAfter(endDate)) {
            entries[day] = DayEntry(
                date = day,
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            )
            day = day.plusDays(1)
        }
    }
    dayLogs.forEach { dayLog ->
        val existing = entries[dayLog.date]
        val logFlow = dayLog.flow.takeUnless { it == FlowLevel.NONE }
        entries[dayLog.date] = DayEntry(
            date = dayLog.date,
            isPeriodDay = existing?.isPeriodDay ?: false,
            flowLevel = logFlow ?: existing?.flowLevel,
            labels = dayLog.labels,
            note = dayLog.note,
            weightKg = dayLog.weightKg,
        )
    }
    return entries.values.toList()
}

private fun normalizeDayEntries(entries: List<DayEntry>): List<DayEntry> =
    entries
        .associateBy { it.date }
        .toSortedMap()
        .values
        .toList()

private fun mergeDayEntries(
    existing: List<DayEntry>,
    incoming: List<DayEntry>,
): List<DayEntry> {
    val merged = TreeMap<LocalDate, DayEntry>()
    existing.forEach { merged[it.date] = it }
    incoming.forEach { entry ->
        val previous = merged[entry.date]
        merged[entry.date] = if (previous == null) entry else mergeDayEntry(previous, entry)
    }
    return merged.values.toList()
}

private fun mergeDayEntry(existing: DayEntry, incoming: DayEntry): DayEntry {
    val isPeriodDay = existing.isPeriodDay || incoming.isPeriodDay
    val isPregnancyDay = existing.isPregnancyDay || incoming.isPregnancyDay
    val incomingHasDetails = incoming.isPregnancyDay || incoming.labels.isNotEmpty() ||
        incoming.customLabels.isNotEmpty() ||
        incoming.note != null ||
        incoming.weightKg != null ||
        (incoming.flowLevel != null &&
            incoming.flowLevel != FlowLevel.NONE &&
            !(incoming.isPeriodDay && incoming.flowLevel == FlowLevel.MEDIUM))
    if (!incomingHasDetails) {
        return existing.copy(
            isPeriodDay = isPeriodDay,
            isPregnancyDay = isPregnancyDay,
            flowLevel = existing.flowLevel ?: incoming.flowLevel,
        )
    }
    val existingHasDetails = existing.isPregnancyDay || existing.labels.isNotEmpty() ||
        existing.customLabels.isNotEmpty() ||
        existing.note != null ||
        existing.weightKg != null ||
        (existing.flowLevel != null &&
            existing.flowLevel != FlowLevel.NONE &&
            !(existing.isPeriodDay && existing.flowLevel == FlowLevel.MEDIUM))
    if (incoming.isPeriodDay && !existingHasDetails) {
        return incoming.copy(isPeriodDay = isPeriodDay, isPregnancyDay = isPregnancyDay)
    }
    if (incoming.isPeriodDay && incoming.labels.isEmpty() &&
        incoming.customLabels.isEmpty() && incoming.note == null && incoming.weightKg == null &&
        (incoming.flowLevel == null || incoming.flowLevel == FlowLevel.MEDIUM) &&
        existingHasDetails
    ) {
        return existing.copy(isPeriodDay = isPeriodDay, isPregnancyDay = isPregnancyDay)
    }
    return incoming.copy(isPeriodDay = isPeriodDay, isPregnancyDay = isPregnancyDay)
}

fun planReproductiveEventImport(
    existing: List<ReproductiveEvent>,
    incoming: List<ReproductiveEvent>,
    mode: ImportMode,
): List<ReproductiveEvent> = when (mode) {
    ImportMode.REPLACE -> incoming
    ImportMode.MERGE -> {
        fun key(event: ReproductiveEvent) =
            listOf(event.type.key, event.startDate.toString(), event.endDate?.toString().orEmpty(), event.note.trim())
        val seen = existing.map(::key).toMutableSet()
        existing + incoming.filter { event -> seen.add(key(event)) }
    }
}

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
