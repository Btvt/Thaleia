package com.paper.thaleia.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.AdvancedStatistics
import com.paper.thaleia.domain.DailyStatistics
import com.paper.thaleia.domain.DayEntryValues
import com.paper.thaleia.domain.StatisticsRange
import com.paper.thaleia.domain.computeAdvancedStatistics
import com.paper.thaleia.domain.dailyStatistics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class StatisticsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val range: StatisticsRange = StatisticsRange.SIX_MONTHS,
    val statistics: DailyStatistics? = null,
    val advanced: AdvancedStatistics? = null,
    val hasData: Boolean = false,
)

class StatisticsViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private var entries: List<DayEntry> = emptyList()

    fun refresh() {
        _uiState.update { it.copy(isLoading = true, hasError = false) }
        viewModelScope.launch {
            try {
                entries = repository.getDayEntries()
                applyRange(_uiState.value.range, LocalDate.now())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = StatisticsUiState(isLoading = false, hasError = true)
            }
        }
    }

    fun setRange(range: StatisticsRange) {
        _uiState.update { it.copy(range = range) }
        viewModelScope.launch {
            try {
                applyRange(range, LocalDate.now())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    private suspend fun applyRange(range: StatisticsRange, today: LocalDate) {
        val values = entries.map { entry ->
            DayEntryValues(
                date = entry.date,
                isPeriodDay = entry.isPeriodDay,
                isPregnancyDay = entry.isPregnancyDay,
                flowLevel = entry.flowLevel,
                labels = entry.labels,
                customLabels = entry.customLabels,
                note = entry.note,
                weightKg = entry.weightKg,
            )
        }
        val statistics = dailyStatistics(values, today, range)
        val advanced = computeAdvancedStatistics(
            cycles = repository.getCycles(),
            entries = values,
            settings = repository.getCycleDurationSettings(),
            pregnancy = repository.getPregnancyState(),
            pregnancyLogs = repository.getPregnancyLogs(),
            pregnancyAppointments = repository.getPregnancyAppointments(),
            today = today,
            predictionsEnabled = repository.isPredictionsEnabled(),
        )
        _uiState.update {
            it.copy(
                isLoading = false,
                hasError = false,
                range = range,
                statistics = statistics,
                advanced = advanced,
                hasData = statistics.hasAnyData,
            )
        }
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { StatisticsViewModel(repository) }
        }
    }
}
