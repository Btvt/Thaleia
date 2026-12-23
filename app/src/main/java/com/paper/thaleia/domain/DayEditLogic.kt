package com.paper.thaleia.domain

import java.time.LocalDate

data class DayEntryValues(
    val date: LocalDate,
    val isPeriodDay: Boolean = false,
    val flowLevel: FlowLevel? = null,
    val labels: Set<LogLabel> = emptySet(),
    val customLabels: Set<String> = emptySet(),
    val note: String? = null,
    val weightKg: Float? = null,
)

fun defaultDayEditValues(
    date: LocalDate,
    existing: DayEntryValues?,
): DayEntryValues {
    if (existing == null) {
        return DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.MEDIUM,
        )
    }
    val flow = existing.flowLevel?.takeUnless { it == FlowLevel.NONE } ?: FlowLevel.MEDIUM
    return existing.copy(date = date, flowLevel = flow)
}

fun markPeriodDayValues(
    existing: DayEntryValues?,
    date: LocalDate,
    flow: FlowLevel = FlowLevel.MEDIUM,
): DayEntryValues {
    val existingFlow = existing?.flowLevel?.takeUnless { it == FlowLevel.NONE }
    val nextFlow = when {
        flow != FlowLevel.MEDIUM -> flow
        existingFlow != null -> existingFlow
        else -> flow
    }
    return (existing ?: DayEntryValues(date = date)).copy(
        date = date,
        isPeriodDay = true,
        flowLevel = nextFlow,
    )
}

fun unmarkPeriodDayValues(existing: DayEntryValues?): DayEntryValues? {
    if (existing == null) return null
    val unmarked = existing.copy(isPeriodDay = false, flowLevel = null)
    val hasDetails = unmarked.labels.isNotEmpty() ||
        unmarked.customLabels.isNotEmpty() ||
        !unmarked.note.isNullOrBlank() ||
        unmarked.weightKg != null
    return if (hasDetails) unmarked else null
}

fun togglePeriodDayValues(
    existing: DayEntryValues?,
    date: LocalDate,
    isPeriodDay: Boolean,
): DayEntryValues? = if (isPeriodDay) {
    markPeriodDayValues(existing, date)
} else {
    unmarkPeriodDayValues(existing)
}

fun saveDayEntryValues(
    date: LocalDate,
    isPeriodDay: Boolean,
    flow: FlowLevel? = null,
    labels: Set<LogLabel> = emptySet(),
    customLabels: Set<String> = emptySet(),
    note: String? = null,
    weightKg: Float? = null,
): DayEntryValues {
    val normalizedFlow = flow?.takeUnless { it == FlowLevel.NONE }
    val finalFlow = if (isPeriodDay) normalizedFlow ?: FlowLevel.MEDIUM else normalizedFlow
    return DayEntryValues(
        date = date,
        isPeriodDay = isPeriodDay,
        flowLevel = finalFlow,
        labels = labels,
        customLabels = customLabels.filter { it.isNotBlank() }.toSet(),
        note = normalizeDayEntryNote(note),
        weightKg = normalizeWeightKg(weightKg),
    )
}

fun saveDayEditValues(
    date: LocalDate,
    isPeriodDay: Boolean,
    selectedFlow: FlowLevel,
    labels: Set<LogLabel>,
    customLabels: Set<String> = emptySet(),
    note: String?,
    existing: DayEntryValues?,
    weightKg: Float? = null,
): DayEntryValues {
    val flow = if (isPeriodDay) {
        selectedFlow
    } else {
        existing?.flowLevel?.takeUnless { it == FlowLevel.NONE }
    }
    return saveDayEntryValues(
        date = date,
        isPeriodDay = isPeriodDay,
        flow = flow,
        labels = labels,
        customLabels = customLabels,
        note = note,
        weightKg = weightKg,
    )
}

fun deleteDayEntryValues(): DayEntryValues? = null

private fun normalizeDayEntryNote(note: String?): String? =
    note
        ?.trim()
        ?.take(MAX_DAY_LOG_NOTE_LENGTH)
        ?.takeIf { it.isNotEmpty() }
