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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.ui.DayLogLabelEditor
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.LocalCustomLogCatalog
import com.paper.thaleia.ui.LogLabelChip
import com.paper.thaleia.ui.SectionHeader
import com.paper.thaleia.ui.core.SkinChip
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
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
        onPregnancyDayToggled = viewModel::onPregnancyDayToggled,
        onFlowSelected = viewModel::onFlowSelected,
        onLabelToggled = viewModel::onLabelToggled,
        onCustomLabelToggled = viewModel::onCustomLabelToggled,
        onWeightChanged = viewModel::onWeightChanged,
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
    onPregnancyDayToggled: (Boolean) -> Unit = {},
    onFlowSelected: (FlowLevel) -> Unit,
    onLabelToggled: (LogLabel) -> Unit,
    onCustomLabelToggled: (String) -> Unit,
    onWeightChanged: (String) -> Unit,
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
    val pregnancyDayLabel = stringResource(R.string.calendar_day_pregnancy)
    val visibleCategories = LocalCategoryOrder.current
    val customCatalog = LocalCustomLogCatalog.current

    SkinPageScaffold(
        title = stringResource(R.string.day_edit_title),
        kicker = uiState.date.formatForDisplay(),
        onBack = onBack,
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
                    SectionHeader(title = stringResource(R.string.day_log_date_label))
                    Text(
                        text = uiState.date.formatForDisplay(),
                        style = MaterialTheme.typography.titleMedium,
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = periodDayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = uiState.isPeriodDay,
                                onCheckedChange = onPeriodDayToggled,
                                modifier = Modifier.semantics {
                                    contentDescription = periodDayLabel
                                },
                            )
                        }
                        if (uiState.pregnancyActive) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = pregnancyDayLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = uiState.isPregnancyDay,
                                    onCheckedChange = onPregnancyDayToggled,
                                    modifier = Modifier.semantics {
                                        contentDescription = pregnancyDayLabel
                                    },
                                )
                            }
                        }
                    }

                    if (LogCategory.FLOW in visibleCategories) {
                        SectionHeader(title = stringResource(R.string.day_log_flow_label))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(FlowLevel.LIGHT, FlowLevel.MEDIUM, FlowLevel.HEAVY).forEach { flow ->
                                SkinChip(
                                    label = stringResource(flow.labelRes()),
                                    selected = uiState.flow == flow,
                                    onClick = { onFlowSelected(flow) },
                                    enabled = uiState.isPeriodDay,
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(flow.iconRes()),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                )
                            }
                            if (LogLabel.BLOOD_CLOTS !in customCatalog.hiddenBuiltInLabels) {
                                LogLabelChip(
                                    label = LogLabel.BLOOD_CLOTS,
                                    selected = LogLabel.BLOOD_CLOTS in uiState.labels,
                                    enabled = uiState.isPeriodDay,
                                    onToggle = { onLabelToggled(LogLabel.BLOOD_CLOTS) },
                                )
                            }
                        }
                    }

                    DayLogLabelEditor(
                        selectedLabels = uiState.labels,
                        onLabelToggled = onLabelToggled,
                        selectedCustomLabels = uiState.customLabels,
                        onCustomLabelToggled = onCustomLabelToggled,
                        weightText = uiState.weightText,
                        onWeightChanged = onWeightChanged,
                        enabled = true,
                    )

                    SectionHeader(title = stringResource(R.string.day_log_note_label))
                    OutlinedTextField(
                        value = uiState.note,
                        onValueChange = onNoteChanged,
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

                    Text(
                        text = stringResource(R.string.day_edit_settings_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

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
        SkinPrimaryButton(
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(saveLabel)
        }
        SkinOutlinedButton(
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
