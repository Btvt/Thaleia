package com.paper.thaleia.domain

import java.time.LocalDate

const val MAX_DAY_LOG_NOTE_LENGTH = 500

data class DayLogInput(
    val date: LocalDate,
    val labels: Set<LogLabel> = emptySet(),
    val flow: FlowLevel = FlowLevel.NONE,
    val note: String = "",
    val weightKg: Float? = null,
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
    labels = labels,
    flow = flow,
    note = normalizeDayLogNote(note),
    weightKg = normalizeWeightKg(weightKg),
)

fun DayLog.normalized(): DayLog = copy(
    note = normalizeDayLogNote(note),
    weightKg = normalizeWeightKg(weightKg),
)

fun DayLog.isEmpty(): Boolean =
    labels.isEmpty() && flow == FlowLevel.NONE && note.isNullOrBlank() && weightKg == null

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
