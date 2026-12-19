package com.paper.thaleia.domain

import java.time.LocalDate

const val MAX_DAY_LOG_NOTE_LENGTH = 500

data class DayLogInput(
    val date: LocalDate,
    val symptoms: Set<Symptom> = emptySet(),
    val flow: FlowLevel = FlowLevel.NONE,
    val note: String = "",
)

enum class DayLogWriteAction {
    INSERT,
    UPDATE,
    DELETE,
}

data class DayLogWrite(
    val action: DayLogWriteAction,
    val dayLog: DayLog?,
)

fun DayLogInput.toDayLog(): DayLog = DayLog(
    date = date,
    symptoms = symptoms,
    flow = flow,
    note = normalizeDayLogNote(note),
)

fun DayLog.normalized(): DayLog = copy(note = normalizeDayLogNote(note))

fun DayLog.isEmpty(): Boolean =
    symptoms.isEmpty() && flow == FlowLevel.NONE && note.isNullOrBlank()

fun dayLogWrite(input: DayLogInput, existingLog: DayLog?): DayLogWrite {
    val dayLog = input.toDayLog()
    return when {
        dayLog.isEmpty() -> DayLogWrite(DayLogWriteAction.DELETE, null)
        existingLog == null -> DayLogWrite(DayLogWriteAction.INSERT, dayLog)
        else -> DayLogWrite(DayLogWriteAction.UPDATE, dayLog)
    }
}

private fun normalizeDayLogNote(note: String?): String? =
    note
        ?.trim()
        ?.take(MAX_DAY_LOG_NOTE_LENGTH)
        ?.takeIf { it.isNotEmpty() }
