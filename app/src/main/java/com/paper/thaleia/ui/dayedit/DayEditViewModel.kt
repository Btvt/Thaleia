package com.paper.thaleia.ui.dayedit

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.DayEntryValues
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.defaultDayEditValues
import com.paper.thaleia.domain.parseWeightKg
import com.paper.thaleia.domain.saveDayEditValues
import com.paper.thaleia.domain.toggleLogLabel
import com.paper.thaleia.ui.formatWeightKgInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class DayEditError {
    DATABASE_FAILURE,
    SAVE_FAILED,
    DELETE_FAILED,
}

data class DayEditUiState(
    val date: LocalDate,
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val isPeriodDay: Boolean = true,
    val isPregnancyDay: Boolean = false,
    val pregnancyActive: Boolean = false,
    val flow: FlowLevel = FlowLevel.MEDIUM,
    val labels: Set<LogLabel> = emptySet(),
    val customLabels: Set<String> = emptySet(),
    val weightText: String = "",
    val note: String = "",
    val hasExistingEntry: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val error: DayEditError? = null,
    val showUnmarkConfirmation: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    val outcome: DayEditOutcome? = null,
)

class DayEditViewModel(
    private val repository: CycleRepository,
    private val date: LocalDate,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DayEditUiState(date = date))
    val uiState: StateFlow<DayEditUiState> = _uiState.asStateFlow()

    private var existingEntry: DayEntry? = null

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = false, error = null) }
        viewModelScope.launch {
            try {
                val existing = repository.getDayEntry(date)
                val pregnancyActive = repository.isPregnancyActive()
                existingEntry = existing
                val defaults = defaultDayEditValues(date, existing?.toValues())
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = false,
                        isPeriodDay = defaults.isPeriodDay,
                        isPregnancyDay = defaults.isPregnancyDay,
                        pregnancyActive = pregnancyActive,
                        flow = defaults.flowLevel?.takeUnless { flow ->
                            flow == FlowLevel.NONE
                        } ?: FlowLevel.MEDIUM,
                        labels = defaults.labels,
                        customLabels = defaults.customLabels,
                        weightText = defaults.weightKg?.let(::formatWeightKgInput).orEmpty(),
                        note = defaults.note.orEmpty(),
                        hasExistingEntry = existing != null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }

    fun onPeriodDayToggled(isPeriodDay: Boolean) {
        _uiState.update { state ->
            state.copy(
                isPeriodDay = isPeriodDay,
                isPregnancyDay = if (isPeriodDay) false else state.isPregnancyDay,
                error = null,
            )
        }
    }

    fun onPregnancyDayToggled(isPregnancyDay: Boolean) {
        _uiState.update { state ->
            state.copy(
                isPregnancyDay = isPregnancyDay,
                isPeriodDay = if (isPregnancyDay) false else state.isPeriodDay,
                error = null,
            )
        }
    }

    fun onFlowSelected(flow: FlowLevel) {
        if (flow == FlowLevel.NONE) return
        _uiState.update { it.copy(flow = flow, error = null) }
    }

    fun onLabelToggled(label: LogLabel) {
        _uiState.update { state ->
            state.copy(
                labels = toggleLogLabel(state.labels, label),
                error = null,
            )
        }
    }

    fun onCustomLabelToggled(labelId: String) {
        _uiState.update { state ->
            val selected = state.customLabels
            state.copy(
                customLabels = if (labelId in selected) selected - labelId else selected + labelId,
                error = null,
            )
        }
    }

    fun onWeightChanged(text: String) {
        _uiState.update { it.copy(weightText = text.take(6), error = null) }
    }

    fun onNoteChanged(note: String) {
        _uiState.update {
            it.copy(
                note = note.take(MAX_DAY_LOG_NOTE_LENGTH),
                error = null,
            )
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isLoading || state.loadError || state.isSaving || state.isDeleting || state.outcome != null) {
            return
        }
        if (!state.isPeriodDay && existingEntry?.isPeriodDay == true) {
            _uiState.update { it.copy(showUnmarkConfirmation = true) }
            return
        }
        performSave(unmarking = false)
    }

    fun dismissUnmarkConfirmation() {
        _uiState.update { it.copy(showUnmarkConfirmation = false) }
    }

    fun confirmUnmark() {
        _uiState.update { it.copy(showUnmarkConfirmation = false) }
        performSave(unmarking = true)
    }

    fun requestDelete() {
        val state = _uiState.value
        if (!state.hasExistingEntry || state.isSaving || state.isDeleting || state.outcome != null) {
            return
        }
        _uiState.update { it.copy(showDeleteConfirmation = true) }
    }

    fun dismissDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteConfirmation = false) }
    }

    fun confirmDelete() {
        val state = _uiState.value
        if (!state.hasExistingEntry || state.isSaving || state.isDeleting || state.outcome != null) {
            return
        }
        _uiState.update {
            it.copy(
                showDeleteConfirmation = false,
                isDeleting = true,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                val previous = repository.deleteDayDetails(date) ?: existingEntry
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        outcome = DayEditOutcome(
                            date = date,
                            action = DayEditOutcomeAction.DELETED,
                            previous = previous,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SQLException) {
                _uiState.update {
                    it.copy(isDeleting = false, error = DayEditError.DATABASE_FAILURE)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isDeleting = false, error = DayEditError.DELETE_FAILED)
                }
            }
        }
    }

    private fun performSave(unmarking: Boolean) {
        val state = _uiState.value
        if (state.isLoading || state.isSaving || state.isDeleting || state.outcome != null) return
        val loaded = existingEntry
        val values = saveDayEditValues(
            date = date,
            isPeriodDay = state.isPeriodDay,
            isPregnancyDay = state.isPregnancyDay,
            selectedFlow = state.flow,
            labels = state.labels,
            customLabels = state.customLabels,
            note = state.note,
            weightKg = parseWeightKg(state.weightText),
            existing = loaded?.toValues(),
        )
        val outcomeAction = if (unmarking || (!values.isPeriodDay && loaded?.isPeriodDay == true)) {
            DayEditOutcomeAction.UNMARKED
        } else {
            DayEditOutcomeAction.SAVED
        }
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val previous = repository.saveDayDetails(
                    date = values.date,
                    isPeriodDay = values.isPeriodDay,
                    isPregnancyDay = values.isPregnancyDay,
                    flow = values.flowLevel,
                    labels = values.labels,
                    customLabels = values.customLabels,
                    note = values.note,
                    weightKg = values.weightKg,
                ) ?: loaded
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        outcome = DayEditOutcome(
                            date = date,
                            action = outcomeAction,
                            previous = previous,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SQLException) {
                _uiState.update {
                    it.copy(isSaving = false, error = DayEditError.DATABASE_FAILURE)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, error = DayEditError.SAVE_FAILED)
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: CycleRepository,
            date: LocalDate,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { DayEditViewModel(repository, date) }
        }
    }
}

private fun DayEntry.toValues(): DayEntryValues = DayEntryValues(
    date = date,
    isPeriodDay = isPeriodDay,
    isPregnancyDay = isPregnancyDay,
    flowLevel = flowLevel,
    labels = labels,
    customLabels = customLabels,
    note = note,
    weightKg = weightKg,
)
