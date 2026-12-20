package com.paper.thaleia.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT
import com.paper.thaleia.ui.cyclePhaseWarmMessage
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.labelRes

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onLogPeriod: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenCyclePhases: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    HomeScreen(
        uiState = uiState,
        onLogPeriod = onLogPeriod,
        onOpenCalendar = onOpenCalendar,
        onOpenSettings = onOpenSettings,
        onOpenHelp = onOpenHelp,
        onOpenCyclePhases = onOpenCyclePhases,
        onRetry = viewModel::refresh,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onLogPeriod: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenCyclePhases: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
                    IconButton(onClick = onOpenHelp) {
                        Icon(
                            painter = painterResource(R.drawable.ic_help),
                            contentDescription = stringResource(R.string.home_open_help),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.home_open_settings),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.home_loading),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                uiState.hasError -> {
                    Text(
                        text = stringResource(R.string.home_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.home_retry))
                    }
                }

                !uiState.hasCycles -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.home_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                else -> {
                    uiState.cycleDay?.let { cycleDay ->
                        Text(
                            text = stringResource(R.string.home_cycle_day, cycleDay),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    uiState.currentPhase?.let { phase ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_phase_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(phase.labelRes()),
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                // Add daily warm message if we have a current phase and not late
                                if (uiState.lateCycleStatus == null && uiState.hasCycles) {
                                    val currentDate = java.time.LocalDate.now()
                                    val messageId = cyclePhaseWarmMessage(phase, currentDate)
                                    Text(
                                        text = stringResource(messageId),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                } else if (!uiState.hasCycles || uiState.lateCycleStatus != null) {
                                    // Show neutral message when no data or cycle is late
                                    Text(
                                        text = stringResource(R.string.home_phase_neutral_message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.home_phase_disclaimer),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    uiState.fertileWindow?.let { fertileWindow ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_fertile_window_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "${fertileWindow.start.formatForDisplay()} - ${fertileWindow.endInclusive.formatForDisplay()}",
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                uiState.fertileWindowReason?.let { reason ->
                                    Text(
                                        text = reason,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }

                    val estimateDate = uiState.estimateDate
                    if (estimateDate != null) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_estimate_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = estimateDate.formatForDisplay(),
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                val average = uiState.averageCycleLengthDays
                                if (average != null) {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.home_estimate_basis,
                                            uiState.cyclesInAverage,
                                            uiState.cyclesInAverage,
                                            average,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.home_estimate_disclaimer),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                when (val late = uiState.lateCycleStatus) {
                                    null -> Unit
                                    is LateCycleStatus.Late -> Text(
                                        text = pluralStringResource(
                                            R.plurals.home_late_days,
                                            late.daysLate,
                                            late.daysLate,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )

                                    LateCycleStatus.TooLongSinceLastStart -> Text(
                                        text = stringResource(
                                            R.string.home_late_too_long,
                                            MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.home_estimate_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onOpenCyclePhases,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.home_cycle_phases))
            }

            OutlinedButton(
                onClick = onOpenCalendar,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.home_open_calendar))
            }

            Button(
                onClick = onLogPeriod,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.home_log_period))
            }
        }
    }
}
