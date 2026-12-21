package com.paper.thaleia.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.CalendarRangeSelection
import com.paper.thaleia.domain.averageCycleLength
import com.paper.thaleia.domain.averagePeriodDuration
import com.paper.thaleia.domain.estimateNextStart
import com.paper.thaleia.domain.focusDateInMonth
import com.paper.thaleia.ui.dayedit.DayEditOutcome
import com.paper.thaleia.ui.dayedit.DayEditOutcomeAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class CalendarMessage {
    DAY_REMOVED,
    DAY_DETAILS_DELETED,
    RANGE_LOGGED,
    UNDO_DONE,
    UNDO_FAILED,
    ACTION_FAILED,
}

sealed interface CalendarDialog {
    data class ConfirmLogRange(val range: CalendarDateRange) : CalendarDialog
}

data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val dayEntries: Map<LocalDate, DayEntry> = emptyMap(),
    val periods: List<com.paper.thaleia.domain.CycleRecord> = emptyList(),
    val averageCycleLengthDays: Int? = null,
    val averagePeriodDurationDays: Int? = null,
    val estimatedNextStart: LocalDate? = null,
    val selectedDate: LocalDate? = null,
    val rangeSelection: CalendarRangeSelection? = null,
    val dialog: CalendarDialog? = null,
    val message: CalendarMessage? = null,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

private data class PendingUndo(
    val date: LocalDate,
    val previous: DayEntry?,
)

class CalendarViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var records: List<com.paper.thaleia.domain.CycleRecord> = emptyList()
    private var dayEntries: Map<LocalDate, DayEntry> = emptyMap()
    private var estimatedNextStart: LocalDate? = null
    private var averageCycleLengthDays: Int? = null
    private var averagePeriodDurationDays: Int? = null
    private var actionInProgress = false
    private var pendingUndo: PendingUndo? = null

    fun refresh() {
        _uiState.update { it.copy(hasError = false) }
        viewModelScope.launch {
            try {
                reloadData(today = LocalDate.now())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    fun showPreviousMonth() {
        showMonth(_uiState.value.month.minusMonths(1))
    }

    fun showNextMonth() {
        showMonth(_uiState.value.month.plusMonths(1))
    }

    fun showMonth(month: YearMonth) {
        _uiState.update { current ->
            when {
                current.month == month -> current
                // A drag selection stays active across months; move its focus into the new month.
                current.rangeSelection != null -> {
                    val selection = current.rangeSelection
                    current.copy(
                        month = month,
                        selectedDate = null,
                        rangeSelection = selection.withFocus(
                            focusDateInMonth(month, selection.focusDate),
                        ),
                        dialog = null,
                    )
                }
                else -> current.copy(
                    month = month,
                    selectedDate = null,
                    rangeSelection = null,
                    dialog = null,
                )
            }
        }
    }

    fun onDaySelected(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedDate = null, rangeSelection = null) }
    }

    fun onRangeDragStart(date: LocalDate) {
        if (actionInProgress) return
        _uiState.update { it.copy(rangeSelection = CalendarRangeSelection(date)) }
    }

    fun onRangeDragUpdate(date: LocalDate) {
        val current = _uiState.value.rangeSelection ?: return
        if (current.focusDate == date) return
        _uiState.update { it.copy(rangeSelection = current.withFocus(date)) }
    }

    fun onRangeDragEnd() {
        val range = _uiState.value.rangeSelection?.range ?: return
        if (actionInProgress) return
        _uiState.update { it.copy(dialog = CalendarDialog.ConfirmLogRange(range)) }
    }

    fun onRangeDragCancel() {
        _uiState.update { it.copy(rangeSelection = null) }
    }

    fun confirmLogRange() {
        val range = (_uiState.value.dialog as? CalendarDialog.ConfirmLogRange)?.range
            ?: _uiState.value.rangeSelection?.range
            ?: return
        if (actionInProgress) return
        actionInProgress = true
        _uiState.update { it.copy(dialog = null) }
        viewModelScope.launch {
            try {
                generateSequence(range.startDate) { current ->
                    if (current < range.endDate) current.plusDays(1) else null
                }.forEach { date ->
                    repository.markPeriodDay(date)
                }
                reloadData()
                _uiState.update {
                    it.copy(
                        selectedDate = range.startDate,
                        rangeSelection = null,
                        message = CalendarMessage.RANGE_LOGGED,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(rangeSelection = null, message = CalendarMessage.ACTION_FAILED) }
            } finally {
                actionInProgress = false
            }
        }
    }

    fun dismissDialog() {
        val current = _uiState.value
        _uiState.update {
            it.copy(
                dialog = null,
                rangeSelection = if (current.dialog is CalendarDialog.ConfirmLogRange) {
                    null
                } else {
                    current.rangeSelection
                },
            )
        }
    }

    fun onDayEditOutcome(outcome: DayEditOutcome) {
        viewModelScope.launch {
            try {
                reloadData()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
                return@launch
            }
            when (outcome.action) {
                DayEditOutcomeAction.SAVED -> Unit
                DayEditOutcomeAction.UNMARKED -> {
                    pendingUndo = PendingUndo(outcome.date, outcome.previous)
                    _uiState.update { it.copy(message = CalendarMessage.DAY_REMOVED) }
                }
                DayEditOutcomeAction.DELETED -> {
                    pendingUndo = PendingUndo(outcome.date, outcome.previous)
                    _uiState.update { it.copy(message = CalendarMessage.DAY_DETAILS_DELETED) }
                }
            }
        }
    }

    fun undoLastChange() {
        val pending = pendingUndo ?: return
        if (actionInProgress) return
        pendingUndo = null
        actionInProgress = true
        viewModelScope.launch {
            try {
                repository.restoreDayEntry(pending.date, pending.previous)
                reloadData()
                _uiState.update { it.copy(message = CalendarMessage.UNDO_DONE) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = CalendarMessage.UNDO_FAILED) }
            } finally {
                actionInProgress = false
            }
        }
    }

    fun onMessageHandled(message: CalendarMessage) {
        if (_uiState.value.message != message) return
        _uiState.update { it.copy(message = null) }
        if (message == CalendarMessage.DAY_REMOVED || message == CalendarMessage.DAY_DETAILS_DELETED) {
            pendingUndo = null
        }
    }

    fun onScreenLeft() {
        _uiState.update {
            it.copy(dialog = null, message = null, selectedDate = null, rangeSelection = null)
        }
        pendingUndo = null
    }

    private suspend fun reloadData(today: LocalDate = _uiState.value.today) {
        val records = repository.getCycleRecords()
        val dayEntries = repository.getDayEntries().associateBy { it.date }
        this.records = records
        this.dayEntries = dayEntries
        val cycles = records.map { it.cycle }
        estimatedNextStart = estimateNextStart(cycles)
        averageCycleLengthDays = averageCycleLength(cycles)
        averagePeriodDurationDays = averagePeriodDuration(cycles)
        updateDataState(today)
    }

    private fun updateDataState(today: LocalDate = _uiState.value.today) {
        _uiState.value = _uiState.value.copy(
            today = today,
            periods = records,
            dayEntries = dayEntries,
            averageCycleLengthDays = averageCycleLengthDays,
            averagePeriodDurationDays = averagePeriodDurationDays,
            estimatedNextStart = estimatedNextStart,
            isLoading = false,
            hasError = false,
        )
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CalendarViewModel(repository) }
        }
    }
}
