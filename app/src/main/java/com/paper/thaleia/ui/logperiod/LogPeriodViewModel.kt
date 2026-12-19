package com.paper.thaleia.ui.logperiod

import android.database.SQLException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.Cycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class LogPeriodError {
    END_BEFORE_START,
    DATABASE_FAILURE,
    SAVE_FAILED,
}

data class LogPeriodUiState(
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate? = null,
    val error: LogPeriodError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val isEditing: Boolean = false,
)

fun validatePeriodDates(startDate: LocalDate, endDate: LocalDate?): LogPeriodError? =
    if (endDate != null && endDate.isBefore(startDate)) {
        LogPeriodError.END_BEFORE_START
    } else {
        null
    }

class LogPeriodViewModel(
    private val repository: CycleRepository,
    initialDate: LocalDate? = null,
    private val editingCycleId: Long? = null,
    initialStartDate: LocalDate? = null,
    initialEndDate: LocalDate? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        LogPeriodUiState(
            startDate = initialStartDate ?: initialDate ?: LocalDate.now(),
            endDate = initialEndDate,
            isEditing = editingCycleId != null,
        ),
    )
    val uiState: StateFlow<LogPeriodUiState> = _uiState.asStateFlow()

    fun onStartDateSelected(date: LocalDate) {
        _uiState.update { it.copy(startDate = date, error = null) }
    }

    fun onEndDateSelected(date: LocalDate) {
        _uiState.update { it.copy(endDate = date, error = null) }
    }

    fun onEndDateCleared() {
        _uiState.update { it.copy(endDate = null, error = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isSaved) return

        val validationError = validatePeriodDates(state.startDate, state.endDate)
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val cycle = Cycle(startDate = state.startDate, endDate = state.endDate)
                if (editingCycleId == null) {
                    repository.addCycle(cycle)
                } else {
                    repository.updateCycle(editingCycleId, cycle)
                }
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                _uiState.update { it.copy(isSaving = false, error = LogPeriodError.SAVE_FAILED) }
            } catch (e: SQLException) {
                logFailureType(e)
                _uiState.update { it.copy(isSaving = false, error = LogPeriodError.DATABASE_FAILURE) }
            } catch (e: Exception) {
                logFailureType(e)
                _uiState.update { it.copy(isSaving = false, error = LogPeriodError.SAVE_FAILED) }
            }
        }
    }

    private fun logFailureType(e: Exception) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, e.javaClass.simpleName)
        }
    }

    companion object {
        private const val TAG = "LogPeriodViewModel"

        fun factory(
            repository: CycleRepository,
            initialDate: LocalDate? = null,
            editingCycleId: Long? = null,
            initialStartDate: LocalDate? = null,
            initialEndDate: LocalDate? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LogPeriodViewModel(
                    repository = repository,
                    initialDate = initialDate,
                    editingCycleId = editingCycleId,
                    initialStartDate = initialStartDate,
                    initialEndDate = initialEndDate,
                )
            }
        }
    }
}
