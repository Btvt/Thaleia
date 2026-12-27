package com.paper.thaleia.ui.calendar

import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.CalendarRangeSelection
import com.paper.thaleia.domain.CalendarSelectionState
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.PregnancyState
import java.time.LocalDate
import java.time.YearMonth

enum class CalendarMessage {
    DAY_REMOVED,
    DAY_MARKED,
    DAY_DETAILS_DELETED,
    PERIOD_REMOVED,
    PREGNANCY_REMOVED,
    RANGE_LOGGED,
    UNDO_DONE,
    UNDO_FAILED,
    ACTION_FAILED,
}

sealed interface CalendarDialog {
    data class ConfirmLogRange(val range: CalendarDateRange) : CalendarDialog
    data class RemovePeriodDay(
        val date: LocalDate,
        val period: CalendarDateRange,
    ) : CalendarDialog
    data class RemovePregnancy(
        val date: LocalDate,
        val range: CalendarDateRange,
    ) : CalendarDialog
}

data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val dayEntries: Map<LocalDate, DayEntry> = emptyMap(),
    val periods: List<CycleRecord> = emptyList(),
    val averageCycleLengthDays: Int? = null,
    val averagePeriodDurationDays: Int? = null,
    val estimatedNextStart: LocalDate? = null,
    val cycleDurationSettings: CycleDurationSettings = CycleDurationSettings(),
    val showCycleDayNumbers: Boolean = false,
    val showFertileWindow: Boolean = true,
    val selectedDate: LocalDate? = null,
    val rangeSelection: CalendarRangeSelection? = null,
    val highlightRange: CalendarDateRange? = null,
    val isPaused: Boolean = false,
    val pregnancyActive: Boolean = false,
    val pregnancyRange: ClosedRange<LocalDate>? = null,
    val pregnancyState: PregnancyState = PregnancyState(),
    val manualCyclePhase: CyclePhase? = null,
    val dialog: CalendarDialog? = null,
    val message: CalendarMessage? = null,
    val savedConfirmation: Boolean = false,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
) {
    fun selectionState(): CalendarSelectionState =
        CalendarSelectionState(selectedDate = selectedDate, highlightRange = highlightRange)
}

fun CalendarUiState.selectingDay(date: LocalDate): CalendarUiState {
    val selection = selectionState().select(date)
    return copy(
        selectedDate = selection.selectedDate,
        highlightRange = selection.highlightRange,
    )
}

fun CalendarUiState.highlighting(range: CalendarDateRange?): CalendarUiState {
    val selection = selectionState().highlight(range)
    return copy(
        selectedDate = selection.selectedDate,
        highlightRange = selection.highlightRange,
        rangeSelection = null,
    )
}

fun CalendarUiState.clearingSelection(): CalendarUiState {
    val selection = selectionState().clearSelection()
    return copy(selectedDate = selection.selectedDate, rangeSelection = null)
}

fun CalendarUiState.leavingScreen(): CalendarUiState {
    val selection = selectionState().leave()
    return copy(
        dialog = null,
        message = null,
        selectedDate = selection.selectedDate,
        highlightRange = selection.highlightRange,
        rangeSelection = null,
    )
}
