package com.paper.thaleia.domain

const val MAX_VISIBLE_CALENDAR_SYMPTOMS = 2

data class CalendarDayDisplay(
    val flow: FlowLevel = FlowLevel.NONE,
    val visibleSymptoms: List<Symptom> = emptyList(),
    val hiddenSymptomCount: Int = 0,
    val hasNote: Boolean = false,
)

fun calendarDayDisplay(dayLog: DayLog?): CalendarDayDisplay {
    if (dayLog == null) return CalendarDayDisplay()

    val orderedSymptoms = Symptom.entries.filter { it in dayLog.symptoms }
    val visibleSymptoms = orderedSymptoms.take(MAX_VISIBLE_CALENDAR_SYMPTOMS)
    return CalendarDayDisplay(
        flow = dayLog.flow,
        visibleSymptoms = visibleSymptoms,
        hiddenSymptomCount = orderedSymptoms.size - visibleSymptoms.size,
        hasNote = !dayLog.note.isNullOrBlank(),
    )
}
