package com.paper.thaleia.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.CyclePhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CyclePhasesUiState(
    val manualPhase: CyclePhase? = null,
)

/** Holds the manual current-phase choice shown on the cycle phases page. */
class CyclePhasesViewModel(private val repository: CycleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CyclePhasesUiState())
    val uiState: StateFlow<CyclePhasesUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val manual = repository.getManualCyclePhase()
            _uiState.update { it.copy(manualPhase = manual) }
        }
    }

    fun setManualPhase(phase: CyclePhase?) {
        viewModelScope.launch {
            repository.saveManualCyclePhase(phase)
            _uiState.update { it.copy(manualPhase = phase) }
        }
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CyclePhasesViewModel(repository) }
        }
    }
}
