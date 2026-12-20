package com.paper.thaleia.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.averageCycleLength
import com.paper.thaleia.domain.averagePeriodDuration
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.CalendarRangeSelection
import com.paper.thaleia.domain.containsDay
import com.paper.thaleia.domain.estimateNextStart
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
    PERIOD_DELETED,
    RANGE_LOGGED,
    UNDO_DONE,
    UNDO_FAILED,
    ACTION_FAILED,
}

sealed interface CalendarDialog {
    data class ConfirmLogRange(val range: CalendarDateRange) : CalendarDialog
    data class ConfirmRemoveDay(val date: LocalDate) : CalendarDialog
    data class ConfirmDeletePeriod(val record: CycleRecord) : CalendarDialog
}

data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val dayLogs: Map<LocalDate, DayLog> = emptyMap(),
    val periods: List<CycleRecord> = emptyList(),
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

class CalendarViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var records: List<CycleRecord> = emptyList()
    private var dayLogs: Map<LocalDate, DayLog> = emptyMap()
    private var estimatedNextStart: LocalDate? = null
    private var averageCycleLengthDays: Int? = null
    private var averagePeriodDurationDays: Int? = null
    private var actionInProgress = false
    private var pendingUndoSnapshot: List<Cycle>? = null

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
            if (current.month == month) current
            else current.copy(month = month, selectedDate = null, rangeSelection = null, dialog = null)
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
                repository.addCycle(range.toCycle())
                reloadData()
                _uiState.update { it.copy(selectedDate = range.startDate, rangeSelection = null, message = CalendarMessage.RANGE_LOGGED) }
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
        _uiState.update { it.copy(dialog = null, rangeSelection = if (current.dialog is CalendarDialog.ConfirmLogRange) null else current.rangeSelection) }
    }

    fun onRemoveDayRequested(date: LocalDate) {
        _uiState.update { it.copy(dialog = CalendarDialog.ConfirmRemoveDay(date)) }
    }

    fun onDeletePeriodRequested(record: CycleRecord) {
        _uiState.update { it.copy(dialog = CalendarDialog.ConfirmDeletePeriod(record)) }
    }

    fun confirmRemoveDay() {
        val date = (_uiState.value.dialog as? CalendarDialog.ConfirmRemoveDay)?.date ?: return
        if (actionInProgress) return
        actionInProgress = true
        _uiState.update { it.copy(dialog = null) }
        viewModelScope.launch {
            try {
                val snapshot = repository.removeDayFromPeriod(date)
                reloadData()
                if (snapshot == null) {
                    _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
                } else {
                    pendingUndoSnapshot = snapshot
                    _uiState.update { it.copy(message = CalendarMessage.DAY_REMOVED) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
            } finally {
                actionInProgress = false
            }
        }
    }

    fun confirmDeletePeriod() {
        val record = (_uiState.value.dialog as? CalendarDialog.ConfirmDeletePeriod)?.record ?: return
        if (actionInProgress) return
        actionInProgress = true
        _uiState.update { it.copy(dialog = null) }
        viewModelScope.launch {
            try {
                val snapshot = repository.deleteCycle(record.id)
                reloadData()
                if (snapshot == null) {
                    _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
                } else {
                    pendingUndoSnapshot = snapshot
                    _uiState.update { it.copy(message = CalendarMessage.PERIOD_DELETED) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
            } finally {
                actionInProgress = false
            }
        }
    }

    fun undoLastChange() {
        val snapshot = pendingUndoSnapshot ?: return
        if (actionInProgress) return
        pendingUndoSnapshot = null
        actionInProgress = true
        viewModelScope.launch {
            try {
                repository.restoreCycles(snapshot)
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
        if (message == CalendarMessage.DAY_REMOVED || message == CalendarMessage.PERIOD_DELETED) {
            pendingUndoSnapshot = null
        }
    }

    fun onScreenLeft() {
        _uiState.update { it.copy(dialog = null, message = null, selectedDate = null, rangeSelection = null) }
        pendingUndoSnapshot = null
    }

    private suspend fun reloadData(today: LocalDate = _uiState.value.today) {
        val records = repository.getCycleRecords()
        val dayLogs = repository.getDayLogs().associateBy { it.date }
        this.records = records
        this.dayLogs = dayLogs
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
            dayLogs = dayLogs,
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
