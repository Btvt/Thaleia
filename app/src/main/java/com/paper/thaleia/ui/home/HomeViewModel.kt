package com.paper.thaleia.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleProgression
import com.paper.thaleia.domain.FertileWindowResult
import com.paper.thaleia.domain.HomeHighlightRanges
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.averagePeriodDuration
import com.paper.thaleia.domain.currentCycleDay
import com.paper.thaleia.domain.cyclePhaseForDate
import com.paper.thaleia.domain.cycleProgression
import com.paper.thaleia.domain.fertileWindow
import com.paper.thaleia.domain.homeHighlightRanges
import com.paper.thaleia.domain.lateCycleStatus as computeLateCycleStatus
import com.paper.thaleia.domain.recentCycleLengths
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val isLoading: Boolean = true,
    val hasCycles: Boolean = false,
    val estimateDate: LocalDate? = null,
    val averageCycleLengthDays: Int? = null,
    val averagePeriodDurationDays: Int? = null,
    val cyclesInAverage: Int = 0,
    val cycleDay: Int? = null,
    val currentPhase: CyclePhase? = null,
    val lateCycleStatus: LateCycleStatus? = null,
    val hasError: Boolean = false,
    val fertileWindow: ClosedRange<LocalDate>? = null,
    val fertileWindowReason: String? = null,
    val paused: Boolean = false,
    val lastCycleStart: LocalDate? = null,
    val lastCycleEnd: LocalDate? = null,
    val highlights: HomeHighlightRanges = HomeHighlightRanges(),
    val progression: CycleProgression? = null,
)

fun homeUiState(
    cycles: List<Cycle>,
    estimateDate: LocalDate?,
    averageCycleLengthDays: Int?,
    today: LocalDate,
    paused: Boolean = false,
): HomeUiState {
    val averagePeriodDurationDays = averagePeriodDuration(cycles)
    val fertileWindowResult = fertileWindow(cycles, today)
    val lastCycle = cycles.maxByOrNull { it.startDate }
    return HomeUiState(
        isLoading = false,
        hasCycles = cycles.isNotEmpty(),
        estimateDate = estimateDate,
        averageCycleLengthDays = averageCycleLengthDays,
        averagePeriodDurationDays = averagePeriodDurationDays,
        cyclesInAverage = recentCycleLengths(cycles).size,
        cycleDay = currentCycleDay(cycles, today),
        currentPhase = cyclePhaseForDate(
            cycles = cycles,
            averageCycleLengthDays = averageCycleLengthDays,
            averagePeriodDurationDays = averagePeriodDurationDays,
            date = today,
        ),
        lateCycleStatus = computeLateCycleStatus(cycles, today),
        fertileWindow = fertileWindowResult.fertileWindow,
        fertileWindowReason = fertileWindowResult.reason,
        paused = paused,
        lastCycleStart = lastCycle?.startDate,
        lastCycleEnd = lastCycle?.endDate,
        highlights = homeHighlightRanges(
            cycles = cycles,
            averageCycleLengthDays = averageCycleLengthDays,
            averagePeriodDurationDays = averagePeriodDurationDays,
            today = today,
            paused = paused,
        ),
        progression = cycleProgression(
            cycles = cycles,
            averageCycleLengthDays = averageCycleLengthDays,
            averagePeriodDurationDays = averagePeriodDurationDays,
            today = today,
            paused = paused,
        ),
    )
}

class HomeViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun refresh() {
        _uiState.update { it.copy(hasError = false) }
        viewModelScope.launch {
            try {
                val cycles = repository.getCycles()
                val estimate = repository.getEstimatedNextStart()
                val average = repository.getAverageCycleLength()
                val paused = repository.isPauseTracking()
                _uiState.value = homeUiState(
                    cycles = cycles,
                    estimateDate = estimate,
                    averageCycleLengthDays = average,
                    today = LocalDate.now(),
                    paused = paused,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = HomeUiState(isLoading = false, hasError = true)
            }
        }
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}
