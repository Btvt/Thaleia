package com.paper.thaleia.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleProgression
import com.paper.thaleia.domain.FertileWindowResult
import com.paper.thaleia.domain.HomeHighlightRanges
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.currentCycleDay
import com.paper.thaleia.domain.cyclePhaseDayRangeForDate
import com.paper.thaleia.domain.cyclePhaseForDate
import com.paper.thaleia.domain.cycleProgression
import com.paper.thaleia.domain.effectiveCycleLength
import com.paper.thaleia.domain.effectivePeriodDuration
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
    val usesCustomCycleLength: Boolean = false,
    val cycleDay: Int? = null,
    val currentPhase: CyclePhase? = null,
    val currentPhaseDays: IntRange? = null,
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
    settings: CycleDurationSettings = CycleDurationSettings(),
): HomeUiState {
    val sanitized = settings.sanitized()
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays
    val periodDuration = effectivePeriodDuration(cycles, sanitized)
    val fertileWindowResult = fertileWindow(cycles, today, sanitized)
    val lastCycle = cycles.maxByOrNull { it.startDate }
    return HomeUiState(
        isLoading = false,
        hasCycles = cycles.isNotEmpty(),
        estimateDate = estimateDate,
        averageCycleLengthDays = cycleLength,
        averagePeriodDurationDays = periodDuration,
        cyclesInAverage = if (sanitized.hasCustomCycleLength) 0 else recentCycleLengths(cycles).size,
        usesCustomCycleLength = sanitized.hasCustomCycleLength,
        cycleDay = currentCycleDay(cycles, today),
        currentPhase = cyclePhaseForDate(
            cycles = cycles,
            averageCycleLengthDays = cycleLength,
            averagePeriodDurationDays = periodDuration,
            date = today,
            settings = sanitized,
        ),
        currentPhaseDays = cyclePhaseDayRangeForDate(
            cycles = cycles,
            averageCycleLengthDays = cycleLength,
            averagePeriodDurationDays = periodDuration,
            date = today,
            settings = sanitized,
        ),
        lateCycleStatus = computeLateCycleStatus(cycles, today, sanitized),
        fertileWindow = fertileWindowResult.fertileWindow,
        fertileWindowReason = fertileWindowResult.reason,
        paused = paused,
        lastCycleStart = lastCycle?.startDate,
        lastCycleEnd = lastCycle?.endDate,
        highlights = homeHighlightRanges(
            cycles = cycles,
            averageCycleLengthDays = cycleLength,
            averagePeriodDurationDays = periodDuration,
            today = today,
            paused = paused,
            settings = sanitized,
        ),
        progression = cycleProgression(
            cycles = cycles,
            averageCycleLengthDays = cycleLength,
            averagePeriodDurationDays = periodDuration,
            today = today,
            paused = paused,
            settings = sanitized,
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
                val settings = repository.getCycleDurationSettings()
                val estimate = repository.getEstimatedNextStart()
                val average = repository.getAverageCycleLength()
                val paused = repository.isPauseTracking()
                _uiState.value = homeUiState(
                    cycles = cycles,
                    estimateDate = estimate,
                    averageCycleLengthDays = average,
                    today = LocalDate.now(),
                    paused = paused,
                    settings = settings,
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
