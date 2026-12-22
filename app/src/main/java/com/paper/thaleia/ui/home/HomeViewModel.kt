package com.paper.thaleia.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleProgression
import com.paper.thaleia.domain.FertileWindowResult
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.HomeHighlightRanges
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.currentCycleDay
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
    val lateCycleStatus: LateCycleStatus? = null,
    val hasError: Boolean = false,
    val fertileWindow: ClosedRange<LocalDate>? = null,
    val fertileWindowReason: String? = null,
    val paused: Boolean = false,
    val lastCycleStart: LocalDate? = null,
    val lastCycleEnd: LocalDate? = null,
    val highlights: HomeHighlightRanges = HomeHighlightRanges(),
    val progression: CycleProgression? = null,
    val todayDate: LocalDate? = null,
    val todayIsPeriodDay: Boolean = false,
    val todayFlow: FlowLevel = FlowLevel.MEDIUM,
    val todaySymptoms: Set<Symptom> = emptySet(),
    val todayNote: String = "",
    val todayDraftIsPeriodDay: Boolean = false,
    val todayDraftFlow: FlowLevel = FlowLevel.MEDIUM,
    val todayDraftSymptoms: Set<Symptom> = emptySet(),
    val todayDraftNote: String = "",
    val todayExpanded: Boolean = false,
    val todaySaving: Boolean = false,
    val todayError: Boolean = false,
)

fun homeUiState(
    cycles: List<Cycle>,
    estimateDate: LocalDate?,
    averageCycleLengthDays: Int?,
    today: LocalDate,
    paused: Boolean = false,
    settings: CycleDurationSettings = CycleDurationSettings(),
    todayEntry: DayEntry? = null,
): HomeUiState {
    val sanitized = settings.sanitized()
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays
    val periodDuration = effectivePeriodDuration(cycles, sanitized)
    val fertileWindowResult = fertileWindow(cycles, today, sanitized)
    val lastCycle = cycles.maxByOrNull { it.startDate }
    val savedIsPeriodDay = todayEntry?.isPeriodDay == true
    val savedFlow = todayEntry?.flowLevel?.takeUnless { it == FlowLevel.NONE } ?: FlowLevel.MEDIUM
    val savedSymptoms = todayEntry?.symptoms.orEmpty()
    val savedNote = todayEntry?.note.orEmpty()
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
        todayDate = today,
        todayIsPeriodDay = savedIsPeriodDay,
        todayFlow = savedFlow,
        todaySymptoms = savedSymptoms,
        todayNote = savedNote,
        todayDraftIsPeriodDay = savedIsPeriodDay,
        todayDraftFlow = savedFlow,
        todayDraftSymptoms = savedSymptoms,
        todayDraftNote = savedNote,
    )
}

class HomeViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun refresh() {
        _uiState.update { it.copy(hasError = false) }
        viewModelScope.launch {
            try {
                _uiState.value = loadHomeState(LocalDate.now())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = HomeUiState(isLoading = false, hasError = true)
            }
        }
    }

    fun expandToday() {
        val state = _uiState.value
        if (state.todayDate == null) return
        _uiState.update {
            it.copy(
                todayExpanded = true,
                todayDraftIsPeriodDay = it.todayIsPeriodDay,
                todayDraftFlow = it.todayFlow,
                todayDraftSymptoms = it.todaySymptoms,
                todayDraftNote = it.todayNote,
                todayError = false,
            )
        }
    }

    fun onTodayPeriodDayChanged(isPeriodDay: Boolean) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update { it.copy(todayDraftIsPeriodDay = isPeriodDay, todayError = false) }
    }

    fun onTodayFlowSelected(flow: FlowLevel) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        if (flow == FlowLevel.NONE || !state.todayDraftIsPeriodDay) return
        _uiState.update { it.copy(todayDraftFlow = flow, todayError = false) }
    }

    fun onTodaySymptomToggled(symptom: Symptom) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        val symptoms = if (symptom in state.todayDraftSymptoms) {
            state.todayDraftSymptoms - symptom
        } else {
            state.todayDraftSymptoms + symptom
        }
        _uiState.update { it.copy(todayDraftSymptoms = symptoms, todayError = false) }
    }

    fun onTodayNoteChanged(note: String) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update {
            it.copy(todayDraftNote = note.take(MAX_DAY_LOG_NOTE_LENGTH), todayError = false)
        }
    }

    fun saveToday() {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null || !state.todayExpanded) return
        val isPeriodDay = state.todayDraftIsPeriodDay
        val flow = state.todayDraftFlow
        val symptoms = state.todayDraftSymptoms
        val note = state.todayDraftNote
        val today = state.todayDate
        _uiState.update { it.copy(todaySaving = true, todayError = false) }
        viewModelScope.launch {
            try {
                if (!isPeriodDay && symptoms.isEmpty() && note.isBlank()) {
                    repository.deleteDayDetails(today)
                } else {
                    repository.saveDayDetails(
                        date = today,
                        isPeriodDay = isPeriodDay,
                        flow = if (isPeriodDay) flow else null,
                        symptoms = symptoms,
                        note = note,
                    )
                }
                _uiState.value = loadHomeState(today)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(todaySaving = false, todayError = true) }
            }
        }
    }

    private suspend fun loadHomeState(today: LocalDate): HomeUiState {
        val cycles = repository.getCycles()
        val settings = repository.getCycleDurationSettings()
        val estimate = repository.getEstimatedNextStart()
        val average = repository.getAverageCycleLength()
        val paused = repository.isPauseTracking()
        val entry = repository.getDayEntry(today)
        return homeUiState(
            cycles = cycles,
            estimateDate = estimate,
            averageCycleLengthDays = average,
            today = today,
            paused = paused,
            settings = settings,
            todayEntry = entry,
        )
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}
