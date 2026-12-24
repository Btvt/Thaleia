package com.paper.thaleia.ui.journal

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
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.StoredDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val JOURNAL_DAYS_BEFORE = 400L
const val JOURNAL_DAYS_AFTER = 90L

data class JournalUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val entries: Map<LocalDate, DayEntry> = emptyMap(),
    val startDate: LocalDate = LocalDate.now().minusDays(JOURNAL_DAYS_BEFORE),
    val endDate: LocalDate = LocalDate.now().plusDays(JOURNAL_DAYS_AFTER),
    val today: LocalDate = LocalDate.now(),
    val cycles: List<Cycle> = emptyList(),
    val cycleDurationSettings: CycleDurationSettings = CycleDurationSettings(),
    val manualCyclePhase: CyclePhase? = null,
    val pregnancy: PregnancyState = PregnancyState(),
    val documentsByDate: Map<LocalDate, List<StoredDocument>> = emptyMap(),
) {
    val pageCount: Int
        get() = (ChronoUnit.DAYS.between(startDate, endDate) + 1).toInt()

    val initialPage: Int
        get() = ChronoUnit.DAYS.between(startDate, today).toInt().coerceIn(0, pageCount - 1)
}

class JournalViewModel(
    private val repository: CycleRepository,
    private val now: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {
    private val _uiState = MutableStateFlow(JournalUiState())
    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    fun refresh() {
        _uiState.update { it.copy(hasError = false) }
        viewModelScope.launch {
            try {
                val today = now()
                val entries = repository.getDayEntries().associateBy { it.date }
                val cycles = repository.getCycles()
                val settings = repository.getCycleDurationSettings()
                val manualCyclePhase = repository.getManualCyclePhase()
                val pregnancy = repository.getPregnancyState()
                val documentsByDate = repository.getDocuments()
                    .filter { it.date != null }
                    .groupBy { it.date!! }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasError = false,
                        entries = entries,
                        today = today,
                        cycles = cycles,
                        cycleDurationSettings = settings,
                        manualCyclePhase = manualCyclePhase,
                        pregnancy = pregnancy,
                        documentsByDate = documentsByDate,
                        startDate = today.minusDays(JOURNAL_DAYS_BEFORE),
                        endDate = today.plusDays(JOURNAL_DAYS_AFTER),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, hasError = true) }
            }
        }
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { JournalViewModel(repository) }
        }
    }
}
