package com.paper.thaleia.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.monthDayMarks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val loggedDays: Set<LocalDate> = emptySet(),
    val predictedDays: Set<LocalDate> = emptySet(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

class CalendarViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var cycles: List<Cycle> = emptyList()
    private var estimatedNextStart: LocalDate? = null
    private var averagePeriodDurationDays: Int? = null

    fun refresh() {
        _uiState.update { it.copy(hasError = false) }
        viewModelScope.launch {
            try {
                cycles = repository.getCycles()
                estimatedNextStart = repository.getEstimatedNextStart()
                averagePeriodDurationDays = repository.getAveragePeriodDuration()
                updateMarks(today = LocalDate.now())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    fun showPreviousMonth() {
        _uiState.update { it.copy(month = it.month.minusMonths(1)) }
        updateMarks()
    }

    fun showNextMonth() {
        _uiState.update { it.copy(month = it.month.plusMonths(1)) }
        updateMarks()
    }

    private fun updateMarks(today: LocalDate = _uiState.value.today) {
        val current = _uiState.value
        val marks = monthDayMarks(
            cycles = cycles,
            estimatedNextStart = estimatedNextStart,
            averagePeriodDurationDays = averagePeriodDurationDays,
            month = current.month,
        )
        _uiState.value = current.copy(
            today = today,
            loggedDays = marks.loggedDays,
            predictedDays = marks.predictedDays,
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
