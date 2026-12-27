package com.paper.thaleia.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.PregnancyCancelResult
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.CalendarRangeSelection
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.effectiveCycleLength
import com.paper.thaleia.domain.effectivePeriodDuration
import com.paper.thaleia.domain.estimateNextStart
import com.paper.thaleia.domain.focusDateInMonth
import com.paper.thaleia.domain.periodContaining
import com.paper.thaleia.domain.pregnancyLmpFromDueDate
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

private data class PendingUndo(
    val changes: List<Pair<LocalDate, DayEntry?>>,
    val previousPregnancyState: PregnancyState? = null,
    val cancelledPregnancy: PregnancyCancelResult? = null,
)

class CalendarViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var records: List<CycleRecord> = emptyList()
    private var dayEntries: Map<LocalDate, DayEntry> = emptyMap()
    private var estimatedNextStart: LocalDate? = null
    private var averageCycleLengthDays: Int? = null
    private var averagePeriodDurationDays: Int? = null
    private var cycleDurationSettings: CycleDurationSettings = CycleDurationSettings()
    private var showCycleDayNumbers: Boolean = false
    private var showFertileWindow: Boolean = true
    private var isPaused: Boolean = false
    private var pregnancyActive: Boolean = false
    private var pregnancyRange: ClosedRange<LocalDate>? = null
    private var pregnancyState: PregnancyState = PregnancyState()
    private var manualCyclePhase: CyclePhase? = null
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

    fun applyInitialHighlight(month: YearMonth?, range: CalendarDateRange?) {
        _uiState.update { current ->
            current
                .copy(month = month ?: current.month, dialog = null)
                .highlighting(range)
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
        _uiState.update { it.selectingDay(date) }
    }

    fun clearSelection() {
        _uiState.update { it.clearingSelection() }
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

    fun onRangeDragEnd(moved: Boolean) {
        val selection = _uiState.value.rangeSelection ?: return
        if (actionInProgress) return
        // A long press released without moving on a logged day asks what to remove.
        if (!moved) {
            if (isPeriodDay(selection.anchorDate)) {
                _uiState.update { it.copy(rangeSelection = null) }
                requestRemoveDayOrPeriod(selection.anchorDate)
                return
            }
            if (isPregnancyDay(selection.anchorDate)) {
                _uiState.update { it.copy(rangeSelection = null) }
                requestRemovePregnancy(selection.anchorDate)
                return
            }
        }
        _uiState.update {
            it.copy(
                dialog = CalendarDialog.ConfirmLogRange(selection.range),
                highlightRange = null,
            )
        }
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
                        highlightRange = null,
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

    fun onTogglePeriodDay(isPeriodDay: Boolean) {
        val date = _uiState.value.selectedDate ?: return
        if (actionInProgress) return
        actionInProgress = true
        viewModelScope.launch {
            try {
                val previousPregnancy = repository.getPregnancyState()
                val previous = if (isPeriodDay) {
                    repository.markPeriodDay(date)
                } else {
                    repository.unmarkPeriodDay(date)
                }
                pendingUndo = PendingUndo(listOf(date to previous), previousPregnancy)
                reloadData()
                _uiState.update {
                    it.copy(
                        message = if (isPeriodDay) {
                            CalendarMessage.DAY_MARKED
                        } else {
                            CalendarMessage.DAY_REMOVED
                        },
                    )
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

    fun onTogglePregnancyDay(isPregnancyDay: Boolean) {
        val date = _uiState.value.selectedDate ?: return
        if (actionInProgress) return
        actionInProgress = true
        viewModelScope.launch {
            try {
                val previousPregnancy = repository.getPregnancyState()
                val changes = if (isPregnancyDay) {
                    repository.markPregnancyDay(date, _uiState.value.today)
                } else {
                    repository.unmarkPregnancyDay(date)
                }
                pendingUndo = PendingUndo(changes, previousPregnancy)
                reloadData()
                _uiState.update {
                    it.copy(
                        message = if (isPregnancyDay) {
                            CalendarMessage.DAY_MARKED
                        } else {
                            CalendarMessage.DAY_REMOVED
                        },
                    )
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

    fun requestRemoveDayOrPeriod(date: LocalDate) {
        val periodDays = _uiState.value.dayEntries.values
            .filter { it.isPeriodDay }
            .map { it.date }
            .toSet()
        val period = periodContaining(periodDays, date) ?: return
        _uiState.update {
            it.copy(
                dialog = CalendarDialog.RemovePeriodDay(
                    date = date,
                    period = CalendarDateRange(period.start, period.end),
                ),
            )
        }
    }

    fun confirmRemoveDay() {
        val dialog = _uiState.value.dialog as? CalendarDialog.RemovePeriodDay ?: return
        removeEntries(CalendarMessage.DAY_REMOVED) {
            val previous = repository.unmarkPeriodDay(dialog.date)
            if (previous == null) emptyList() else listOf(dialog.date to previous)
        }
    }

    fun confirmRemovePeriod() {
        val dialog = _uiState.value.dialog as? CalendarDialog.RemovePeriodDay ?: return
        removeEntries(CalendarMessage.PERIOD_REMOVED) {
            repository.unmarkPeriod(dialog.date).map { it.date to it }
        }
    }

    fun requestRemovePregnancy(date: LocalDate) {
        val range = _uiState.value.pregnancyRange ?: return
        _uiState.update {
            it.copy(
                dialog = CalendarDialog.RemovePregnancy(
                    date = date,
                    range = CalendarDateRange(range.start, range.endInclusive),
                ),
            )
        }
    }

    /** Long-press removal cancels a pregnancy started by mistake and turns pregnancy mode off. */
    fun confirmRemovePregnancy() {
        val dialog = _uiState.value.dialog as? CalendarDialog.RemovePregnancy ?: return
        if (actionInProgress) return
        actionInProgress = true
        _uiState.update { it.copy(dialog = null, rangeSelection = null) }
        viewModelScope.launch {
            try {
                val result = repository.cancelPregnancy(_uiState.value.today)
                if (result == null) {
                    _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
                    return@launch
                }
                pendingUndo = PendingUndo(
                    changes = result.dayChanges,
                    cancelledPregnancy = result,
                )
                reloadData()
                _uiState.update { it.copy(message = CalendarMessage.PREGNANCY_REMOVED) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
            } finally {
                actionInProgress = false
            }
        }
    }

    private fun removeEntries(
        message: CalendarMessage,
        remove: suspend () -> List<Pair<LocalDate, DayEntry?>>,
    ) {
        if (actionInProgress) return
        actionInProgress = true
        _uiState.update { it.copy(dialog = null, rangeSelection = null) }
        viewModelScope.launch {
            try {
                val changes = remove()
                if (changes.isEmpty()) {
                    _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
                    return@launch
                }
                pendingUndo = PendingUndo(changes)
                reloadData()
                _uiState.update { it.copy(message = message) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = CalendarMessage.ACTION_FAILED) }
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
                DayEditOutcomeAction.SAVED -> {
                    _uiState.update { it.copy(savedConfirmation = true) }
                }
                DayEditOutcomeAction.UNMARKED -> {
                    pendingUndo = PendingUndo(listOf(outcome.date to outcome.previous))
                    _uiState.update { it.copy(message = CalendarMessage.DAY_REMOVED) }
                }
                DayEditOutcomeAction.DELETED -> {
                    pendingUndo = PendingUndo(listOf(outcome.date to outcome.previous))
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
                val cancelled = pending.cancelledPregnancy
                if (cancelled != null) {
                    repository.restoreCancelledPregnancy(cancelled)
                } else {
                    repository.restoreDayEntries(pending.changes)
                    pending.previousPregnancyState?.let { repository.restorePregnancyState(it) }
                }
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

    fun onSavedConfirmationShown() {
        _uiState.update { it.copy(savedConfirmation = false) }
    }

    fun onMessageHandled(message: CalendarMessage) {
        if (_uiState.value.message != message) return
        _uiState.update { it.copy(message = null) }
        if (message == CalendarMessage.DAY_REMOVED ||
            message == CalendarMessage.DAY_MARKED ||
            message == CalendarMessage.DAY_DETAILS_DELETED ||
            message == CalendarMessage.PERIOD_REMOVED ||
            message == CalendarMessage.PREGNANCY_REMOVED
        ) {
            pendingUndo = null
        }
    }

    fun onScreenLeft() {
        _uiState.update { it.leavingScreen() }
        pendingUndo = null
    }

    private fun isPeriodDay(date: LocalDate): Boolean =
        _uiState.value.dayEntries[date]?.isPeriodDay == true

    private fun isPregnancyDay(date: LocalDate): Boolean {
        val state = _uiState.value
        if (!state.pregnancyActive) return false
        return state.pregnancyRange?.contains(date) == true ||
            state.dayEntries[date]?.isPregnancyDay == true
    }

    private suspend fun reloadData(today: LocalDate = _uiState.value.today) {
        val records = repository.getCycleRecords()
        val dayEntries = repository.getDayEntries().associateBy { it.date }
        val pregnancy = repository.getPregnancyState()
        val active = pregnancy.active
        val paused = repository.isPauseTracking() || active
        this.records = records
        this.dayEntries = dayEntries
        this.isPaused = paused
        this.pregnancyActive = active
        this.pregnancyState = pregnancy
        this.manualCyclePhase = repository.getManualCyclePhase()
        val due = pregnancy.dueDate
        this.pregnancyRange = if (active && due != null) {
            val start = pregnancy.startDate ?: pregnancyLmpFromDueDate(due, pregnancy.termWeeks)
            start..maxOf(due, today)
        } else {
            null
        }
        val cycles = records.map { it.cycle }
        val settings = repository.getCycleDurationSettings()
        cycleDurationSettings = settings
        showCycleDayNumbers = repository.isShowCycleDayNumbers()
        showFertileWindow = repository.isShowFertileWindow()
        estimatedNextStart = if (paused) null else estimateNextStart(cycles, settings)
        averageCycleLengthDays = effectiveCycleLength(cycles, settings)
        averagePeriodDurationDays = effectivePeriodDuration(cycles, settings)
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
            cycleDurationSettings = cycleDurationSettings,
            showCycleDayNumbers = showCycleDayNumbers,
            showFertileWindow = showFertileWindow,
            isPaused = isPaused,
            pregnancyActive = pregnancyActive,
            pregnancyRange = pregnancyRange,
            pregnancyState = pregnancyState,
            manualCyclePhase = manualCyclePhase,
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
