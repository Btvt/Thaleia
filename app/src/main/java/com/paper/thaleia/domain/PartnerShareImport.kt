package com.paper.thaleia.domain

import com.paper.thaleia.data.local.DayEntry

/**
 * Merges the day-level categories from a partner share into the local entries.
 * Returns only entries that are new or changed, so the caller can upsert them.
 * Existing local data is kept; shared notes only fill empty notes.
 */
fun mergePartnerShareEntries(
    existingEntries: List<DayEntry>,
    payload: PartnerSharePayload,
): List<DayEntry> {
    val categories = payload.categories
    val original = existingEntries.associateBy { it.date }
    val updated = original.toMutableMap()

    if (PartnerShareCategory.PERIOD_DATES in categories) {
        var daysAdded = 0
        payload.periods.forEach { period ->
            var day = period.startDate
            while (!day.isAfter(period.endDate) && daysAdded < PARTNER_SHARE_MAX_PERIOD_DAYS) {
                val previous = updated[day]
                updated[day] = (previous ?: DayEntry(date = day)).copy(
                    isPeriodDay = true,
                    isPregnancyDay = false,
                    flowLevel = previous?.flowLevel ?: FlowLevel.MEDIUM,
                )
                daysAdded += 1
                day = day.plusDays(1)
            }
        }
    }

    if (PartnerShareCategory.SYMPTOMS in categories) {
        payload.symptoms.forEach { shared ->
            val previous = updated[shared.date] ?: DayEntry(date = shared.date)
            updated[shared.date] = previous.copy(
                labels = previous.labels + shared.labels,
                customLabels = previous.customLabels + shared.customLabels,
                isPregnancyDay = previous.isPregnancyDay || shared.isPregnancyDay,
                isPeriodDay = if (shared.isPregnancyDay) false else previous.isPeriodDay,
            )
        }
    }

    if (PartnerShareCategory.CUSTOM_NOTES in categories) {
        payload.notes.forEach { shared ->
            val previous = updated[shared.date]
            if (previous == null) {
                updated[shared.date] = DayEntry(
                    date = shared.date,
                    note = shared.note.take(MAX_DAY_LOG_NOTE_LENGTH),
                )
            } else if (previous.note.isNullOrBlank() && shared.note.isNotBlank()) {
                updated[shared.date] = previous.copy(
                    note = shared.note.take(MAX_DAY_LOG_NOTE_LENGTH),
                )
            }
        }
    }

    return updated.values.filter { entry -> original[entry.date] != entry }
}
