package com.paper.thaleia.ui.daylog

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.DayLogInput
import com.paper.thaleia.domain.DayLogWriteAction
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.dayLogWrite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class DayLogError {
    DATABASE_FAILURE,
    SAVE_FAILED,
    DELETE_FAILED,
}

data class DayLogUiState(
    val date: LocalDate,
    val symptoms: Set<Symptom> = emptySet(),
    val flow: FlowLevel = FlowLevel.NONE,
    val note: String = "",
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val isSaved: Boolean = false,
    val hasExistingLog: Boolean = false,
    val error: DayLogError? = null,
    val showDeleteConfirmation: Boolean = false,
)

class DayLogViewModel(
    private val repository: CycleRepository,
    private val date: LocalDate,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DayLogUiState(date = date))
    val uiState: StateFlow<DayLogUiState> = _uiState.asStateFlow()

    private var existingLog: DayLog? = null

    init {
        load()
    }

    fun load() {
        _uiState.update {
            it.copy(
                isLoading = true,
                loadError = false,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                val dayLog = repository.getDayLog(date)
                existingLog = dayLog
                _uiState.update {
                    it.copy(
                        symptoms = dayLog?.symptoms.orEmpty(),
                        flow = dayLog?.flow ?: FlowLevel.NONE,
                        note = dayLog?.note.orEmpty(),
                        hasExistingLog = dayLog != null,
                        isLoading = false,
                        loadError = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }

    fun onSymptomToggled(symptom: Symptom) {
        _uiState.update { state ->
            val symptoms = if (symptom in state.symptoms) {
                state.symptoms - symptom
            } else {
                state.symptoms + symptom
            }
            state.copy(symptoms = symptoms, error = null)
        }
    }

    fun onFlowSelected(flow: FlowLevel) {
        _uiState.update { it.copy(flow = flow, error = null) }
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
        if (state.isLoading || state.isSaving || state.isDeleting || state.isSaved) return

        val write = dayLogWrite(
            input = DayLogInput(
                date = date,
                symptoms = state.symptoms,
                flow = state.flow,
                note = state.note,
            ),
            existingLog = existingLog,
        )
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                when (write.action) {
                    DayLogWriteAction.DELETE -> repository.deleteDayLog(date)
                    DayLogWriteAction.INSERT, DayLogWriteAction.UPDATE ->
                        repository.saveDayLog(requireNotNull(write.dayLog))
                }
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SQLException) {
                _uiState.update {
                    it.copy(isSaving = false, error = DayLogError.DATABASE_FAILURE)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, error = DayLogError.SAVE_FAILED)
                }
            }
        }
    }

    fun requestDelete() {
        if (!_uiState.value.hasExistingLog) return
        _uiState.update { it.copy(showDeleteConfirmation = true) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(showDeleteConfirmation = false) }
    }

    fun confirmDelete() {
        val state = _uiState.value
        if (!state.hasExistingLog || state.isSaving || state.isDeleting || state.isSaved) return

        _uiState.update {
            it.copy(
                showDeleteConfirmation = false,
                isDeleting = true,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.deleteDayLog(date)
                _uiState.update { it.copy(isDeleting = false, isSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SQLException) {
                _uiState.update {
                    it.copy(isDeleting = false, error = DayLogError.DATABASE_FAILURE)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isDeleting = false, error = DayLogError.DELETE_FAILED)
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: CycleRepository,
            date: LocalDate,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { DayLogViewModel(repository, date) }
        }
    }
}
