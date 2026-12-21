package com.paper.thaleia.ui.dayedit

import com.paper.thaleia.data.local.DayEntry
import java.io.Serializable
import java.time.LocalDate

enum class DayEditOutcomeAction {
    SAVED,
    UNMARKED,
    DELETED,
}

data class DayEditOutcome(
    val date: LocalDate,
    val action: DayEditOutcomeAction,
    val previous: DayEntry?,
) : Serializable
