package com.paper.thaleia.ui.dayedit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes

@Composable
fun DayEditRoute(
    viewModel: DayEditViewModel,
    onBack: () -> Unit,
    onFinished: (DayEditOutcome) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.outcome) {
        uiState.outcome?.let(onFinished)
    }

    DayEditScreen(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::load,
        onPeriodDayToggled = viewModel::onPeriodDayToggled,
        onFlowSelected = viewModel::onFlowSelected,
        onSymptomToggled = viewModel::onSymptomToggled,
        onNoteChanged = viewModel::onNoteChanged,
        onSave = viewModel::save,
        onCancel = onBack,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDeleteConfirmation,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissUnmark = viewModel::dismissUnmarkConfirmation,
        onConfirmUnmark = viewModel::confirmUnmark,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayEditScreen(
    uiState: DayEditUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPeriodDayToggled: (Boolean) -> Unit,
    onFlowSelected: (FlowLevel) -> Unit,
    onSymptomToggled: (Symptom) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissUnmark: () -> Unit,
    onConfirmUnmark: () -> Unit,
) {
    val errorMessage = when (uiState.error) {
        DayEditError.DATABASE_FAILURE -> stringResource(R.string.day_log_error_database)
        DayEditError.SAVE_FAILED -> stringResource(R.string.day_log_error_save)
        DayEditError.DELETE_FAILED -> stringResource(R.string.day_log_error_delete)
        null -> null
    }
    val periodDayLabel = stringResource(R.string.day_edit_period_day)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.day_edit_title)) },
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = periodDayLabel,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Switch(
                            checked = uiState.isPeriodDay,
                            onCheckedChange = onPeriodDayToggled,
                            modifier = Modifier.semantics {
                                contentDescription = periodDayLabel
                            },
                        )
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
                        listOf(FlowLevel.LIGHT, FlowLevel.MEDIUM, FlowLevel.HEAVY).forEach { flow ->
                            FilterChip(
                                selected = uiState.flow == flow,
                                onClick = { onFlowSelected(flow) },
                                enabled = uiState.isPeriodDay,
                                label = { Text(stringResource(flow.labelRes())) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(flow.iconRes()),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }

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
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(symptom.iconRes()),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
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

                    DayEditActions(
                        enabled = !uiState.isSaving && !uiState.isDeleting && uiState.outcome == null,
                        saveLabel = stringResource(
                            if (uiState.isSaving) {
                                R.string.day_log_saving
                            } else {
                                R.string.day_edit_save
                            },
                        ),
                        cancelLabel = stringResource(R.string.action_cancel),
                        deleteLabel = if (uiState.hasExistingEntry) {
                            stringResource(R.string.day_edit_delete_all)
                        } else {
                            null
                        },
                        onSave = onSave,
                        onCancel = onCancel,
                        onDelete = onRequestDelete,
                    )
                }
            }
        }
    }

    if (uiState.showUnmarkConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissUnmark,
            title = { Text(stringResource(R.string.day_edit_unmark_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.day_edit_unmark_confirm,
                        uiState.date.formatForDisplay(),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmUnmark) {
                    Text(
                        text = stringResource(R.string.day_edit_unmark_confirm_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissUnmark) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (uiState.showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.day_edit_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.day_edit_delete_confirm,
                        uiState.date.formatForDisplay(),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(
                        text = stringResource(R.string.day_edit_delete_all),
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

@Composable
private fun DayEditActions(
    enabled: Boolean,
    saveLabel: String,
    cancelLabel: String,
    deleteLabel: String?,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Stacked full-width buttons keep long labels visible at large font sizes.
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(saveLabel)
        }
        OutlinedButton(
            onClick = onCancel,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(cancelLabel)
        }
        if (deleteLabel != null) {
            TextButton(
                onClick = onDelete,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = deleteLabel,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Preview(name = "Actions default", showBackground = true)
@Composable
private fun DayEditActionsPreview() {
    MaterialTheme {
        DayEditActions(
            enabled = true,
            saveLabel = "Save",
            cancelLabel = "Cancel",
            deleteLabel = "Delete all details for this day",
            onSave = {},
            onCancel = {},
            onDelete = {},
        )
    }
}

@Preview(
    name = "Actions French long labels, largest font",
    locale = "fr",
    fontScale = 2f,
    widthDp = 320,
    heightDp = 420,
    showBackground = true,
)
@Composable
private fun DayEditActionsFrenchLargeFontPreview() {
    MaterialTheme {
        DayEditActions(
            enabled = true,
            saveLabel = "Enregistrer",
            cancelLabel = "Annuler",
            deleteLabel = "Supprimer tous les détails de ce jour",
            onSave = {},
            onCancel = {},
            onDelete = {},
        )
    }
}

@Preview(
    name = "Actions largest font",
    fontScale = 2f,
    widthDp = 320,
    heightDp = 420,
    showBackground = true,
)
@Composable
private fun DayEditActionsLargeFontPreview() {
    MaterialTheme {
        DayEditActions(
            enabled = true,
            saveLabel = "Save",
            cancelLabel = "Cancel",
            deleteLabel = "Delete all details for this day",
            onSave = {},
            onCancel = {},
            onDelete = {},
        )
    }
}
