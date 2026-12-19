package com.paper.thaleia.ui.daylog

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.ui.formatForDisplay

@Composable
fun DayLogRoute(
    viewModel: DayLogViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    DayLogScreen(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::load,
        onSymptomToggled = viewModel::onSymptomToggled,
        onFlowSelected = viewModel::onFlowSelected,
        onNoteChanged = viewModel::onNoteChanged,
        onSave = viewModel::save,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDelete,
        onConfirmDelete = viewModel::confirmDelete,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayLogScreen(
    uiState: DayLogUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSymptomToggled: (Symptom) -> Unit,
    onFlowSelected: (FlowLevel) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val errorMessage = when (uiState.error) {
        DayLogError.DATABASE_FAILURE -> stringResource(R.string.day_log_error_database)
        DayLogError.SAVE_FAILED -> stringResource(R.string.day_log_error_save)
        DayLogError.DELETE_FAILED -> stringResource(R.string.day_log_error_delete)
        null -> null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.day_log_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.day_log_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            uiState.loadError -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.day_log_load_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.day_log_retry))
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.day_log_date_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = uiState.date.formatForDisplay(),
                        style = MaterialTheme.typography.titleMedium,
                    )

                    Text(
                        text = stringResource(R.string.day_log_symptoms_label),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Symptom.entries.forEach { symptom ->
                            FilterChip(
                                selected = symptom in uiState.symptoms,
                                onClick = { onSymptomToggled(symptom) },
                                label = { Text(stringResource(symptom.labelRes())) },
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.day_log_flow_label),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FlowLevel.entries.forEach { flow ->
                            FilterChip(
                                selected = uiState.flow == flow,
                                onClick = { onFlowSelected(flow) },
                                label = { Text(stringResource(flow.labelRes())) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.note,
                        onValueChange = onNoteChanged,
                        label = { Text(stringResource(R.string.day_log_note_label)) },
                        supportingText = {
                            Text(
                                stringResource(
                                    R.string.day_log_note_counter,
                                    uiState.note.length,
                                    MAX_DAY_LOG_NOTE_LENGTH,
                                ),
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        maxLines = 8,
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Button(
                        onClick = onSave,
                        enabled = !uiState.isSaving && !uiState.isDeleting && !uiState.isSaved,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (uiState.isSaving) {
                                    R.string.day_log_saving
                                } else {
                                    R.string.day_log_save
                                },
                            ),
                        )
                    }

                    if (uiState.hasExistingLog) {
                        TextButton(
                            onClick = onRequestDelete,
                            enabled = !uiState.isSaving && !uiState.isDeleting && !uiState.isSaved,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.day_log_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.day_log_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.day_log_delete_confirm,
                        uiState.date.formatForDisplay(),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(
                        text = stringResource(R.string.day_log_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@StringRes
private fun Symptom.labelRes(): Int = when (this) {
    Symptom.CRAMPS -> R.string.symptom_cramps
    Symptom.HEADACHE -> R.string.symptom_headache
    Symptom.FATIGUE -> R.string.symptom_fatigue
    Symptom.MOOD_CHANGES -> R.string.symptom_mood_changes
    Symptom.BLOATING -> R.string.symptom_bloating
    Symptom.BACK_PAIN -> R.string.symptom_back_pain
    Symptom.NAUSEA -> R.string.symptom_nausea
}

@StringRes
private fun FlowLevel.labelRes(): Int = when (this) {
    FlowLevel.NONE -> R.string.day_log_flow_none
    FlowLevel.LIGHT -> R.string.day_log_flow_light
    FlowLevel.MEDIUM -> R.string.day_log_flow_medium
    FlowLevel.HEAVY -> R.string.day_log_flow_heavy
}
