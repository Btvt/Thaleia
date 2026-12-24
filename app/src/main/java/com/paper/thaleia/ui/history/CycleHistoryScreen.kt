package com.paper.thaleia.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.R
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.PeriodHistoryEntry
import com.paper.thaleia.domain.PregnancyHistoryEntry
import com.paper.thaleia.domain.buildPeriodHistory
import com.paper.thaleia.domain.buildPregnancyHistory
import com.paper.thaleia.domain.toCalendarRange
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.formatForDisplay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CycleHistoryUiState(
    val periods: List<PeriodHistoryEntry> = emptyList(),
    val pregnancies: List<PregnancyHistoryEntry> = emptyList(),
    val isLoading: Boolean = true,
)

class CycleHistoryViewModel(
    private val repository: CycleRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CycleHistoryUiState())
    val uiState: StateFlow<CycleHistoryUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val periods = buildPeriodHistory(repository.getCycles())
            val pregnancies = buildPregnancyHistory(
                state = repository.getPregnancyState(),
                events = repository.getReproductiveEvents(),
                today = today,
            )
            _uiState.update {
                it.copy(periods = periods, pregnancies = pregnancies, isLoading = false)
            }
        }
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CycleHistoryViewModel(repository) }
        }
    }
}

@Composable
fun CycleHistoryRoute(
    viewModel: CycleHistoryViewModel,
    onBack: () -> Unit,
    onOpenRange: (CalendarDateRange) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    CycleHistoryScreen(uiState = uiState, onBack = onBack, onOpenRange = onOpenRange)
}

@Composable
fun CycleHistoryScreen(
    uiState: CycleHistoryUiState,
    onBack: () -> Unit,
    onOpenRange: (CalendarDateRange) -> Unit = {},
) {
    SkinPageScaffold(
        title = stringResource(R.string.cycle_history_title),
        kicker = stringResource(R.string.cycle_history_kicker),
        onBack = onBack,
    ) { padding ->
        if (uiState.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
            return@SkinPageScaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.cycle_history_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SkinSectionTitle(title = stringResource(R.string.cycle_history_periods_title))
            if (uiState.periods.isEmpty()) {
                Text(
                    text = stringResource(R.string.cycle_history_periods_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                uiState.periods.forEach { period ->
                    PeriodHistoryCard(
                        period = period,
                        onClick = { onOpenRange(period.toCalendarRange()) },
                    )
                }
            }

            SkinSectionTitle(title = stringResource(R.string.cycle_history_pregnancies_title))
            if (uiState.pregnancies.isEmpty()) {
                Text(
                    text = stringResource(R.string.cycle_history_pregnancies_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                uiState.pregnancies.forEach { pregnancy ->
                    PregnancyHistoryCard(
                        pregnancy = pregnancy,
                        onClick = { onOpenRange(pregnancy.toCalendarRange()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodHistoryCard(
    period: PeriodHistoryEntry,
    onClick: () -> Unit,
) {
    SkinCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(
                R.string.cycle_history_date_range,
                period.startDate.formatForDisplay(),
                period.endDate.formatForDisplay(),
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = pluralStringResource(R.plurals.cycle_history_days, period.durationDays, period.durationDays),
            style = MaterialTheme.typography.bodyMedium,
        )
        period.cycleLengthDays?.let { length ->
            Text(
                text = stringResource(
                    R.string.cycle_history_cycle_length,
                    pluralStringResource(R.plurals.cycle_history_days, length, length),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PregnancyHistoryCard(
    pregnancy: PregnancyHistoryEntry,
    onClick: () -> Unit,
) {
    SkinCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(
                if (pregnancy.isOngoing) R.string.cycle_history_pregnancy_ongoing else R.string.cycle_history_pregnancy_ended,
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(
                R.string.cycle_history_pregnancy_start,
                pregnancy.startDate.formatForDisplay(),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        pregnancy.dueDate?.let { due ->
            Text(
                text = stringResource(R.string.cycle_history_pregnancy_due, due.formatForDisplay()),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        pregnancy.endDate?.let { end ->
            Text(
                text = stringResource(R.string.cycle_history_pregnancy_end, end.formatForDisplay()),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (pregnancy.progressWeeks != null && pregnancy.progressDaysInWeek != null) {
            Text(
                text = stringResource(
                    R.string.cycle_history_pregnancy_progress,
                    pregnancy.progressWeeks,
                    pregnancy.progressDaysInWeek,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            text = pluralsDaysOf(pregnancy.durationDays),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun pluralsDaysOf(days: Int): String =
    pluralStringResource(R.plurals.cycle_history_days, days, days)
