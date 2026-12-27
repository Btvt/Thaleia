package com.paper.thaleia.domain

const val MAX_VISIBLE_CALENDAR_LABELS = 2

data class CalendarDayDisplay(
    val flow: FlowLevel = FlowLevel.NONE,
    val visibleLabels: List<LogLabel> = emptyList(),
    val hiddenLabelCount: Int = 0,
    val hasNote: Boolean = false,
    val inFertileWindow: Boolean = false,
)

fun calendarDayDisplay(
    dayLog: DayLog?,
    inFertileWindow: Boolean = false,
    maxVisibleLabels: Int = MAX_VISIBLE_CALENDAR_LABELS,
): CalendarDayDisplay {
    if (dayLog == null) {
        return CalendarDayDisplay(inFertileWindow = inFertileWindow)
    }

    // Show one symptom first, then the other labels in their natural order.
    val orderedLabels = LogLabel.entries.filter { it in dayLog.labels }
    val firstSymptom = orderedLabels.firstOrNull { it.category == LogCategory.SYMPTOMS }
    val prioritized = buildList {
        if (firstSymptom != null) add(firstSymptom)
        orderedLabels.forEach { label ->
            if (label != firstSymptom) add(label)
        }
    }
    val visibleLabels = prioritized.take(maxVisibleLabels.coerceAtLeast(0))
    return CalendarDayDisplay(
        flow = dayLog.flow,
        visibleLabels = visibleLabels,
        hiddenLabelCount = prioritized.size - visibleLabels.size,
        hasNote = !dayLog.note.isNullOrBlank(),
        inFertileWindow = inFertileWindow,
    )
}
