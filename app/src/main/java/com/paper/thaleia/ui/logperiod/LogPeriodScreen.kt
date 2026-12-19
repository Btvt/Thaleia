package com.paper.thaleia.ui.logperiod

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.toPickerDate
import com.paper.thaleia.ui.toPickerMillis
import java.time.LocalDate

@Composable
fun LogPeriodRoute(
    viewModel: LogPeriodViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    LogPeriodScreen(
        uiState = uiState,
        onBack = onBack,
        onStartDateSelected = viewModel::onStartDateSelected,
        onEndDateSelected = viewModel::onEndDateSelected,
        onEndDateCleared = viewModel::onEndDateCleared,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogPeriodScreen(
    uiState: LogPeriodUiState,
    onBack: () -> Unit,
    onStartDateSelected: (LocalDate) -> Unit,
    onEndDateSelected: (LocalDate) -> Unit,
    onEndDateCleared: () -> Unit,
    onSave: () -> Unit,
) {
    var showStartPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (uiState.isEditing) {
                                R.string.log_period_edit_title
                            } else {
                                R.string.log_period_title
                            },
                        ),
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.log_period_start_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = uiState.startDate.formatForDisplay(),
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = { showStartPicker = true }) {
                Text(stringResource(R.string.log_period_change_start))
            }

            Text(
                text = stringResource(R.string.log_period_end_label),
                style = MaterialTheme.typography.titleMedium,
            )
            val endDate = uiState.endDate
            Text(
                text = endDate?.formatForDisplay() ?: stringResource(R.string.log_period_end_none),
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = { showEndPicker = true }) {
                Text(
                    stringResource(
                        if (endDate == null) R.string.log_period_choose_end else R.string.log_period_change_end,
                    ),
                )
            }
            if (endDate != null) {
                TextButton(onClick = onEndDateCleared) {
                    Text(stringResource(R.string.log_period_clear_end))
                }
            }

            val errorMessage = when (uiState.error) {
                LogPeriodError.END_BEFORE_START -> stringResource(R.string.log_period_error_end_before_start)
                LogPeriodError.DATABASE_FAILURE -> stringResource(R.string.log_period_error_database)
                LogPeriodError.SAVE_FAILED -> stringResource(R.string.log_period_error_save)
                null -> null
            }
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                onClick = onSave,
                enabled = !uiState.isSaving && !uiState.isSaved,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val label = when {
                    uiState.isSaving -> R.string.log_period_saving
                    uiState.isEditing -> R.string.log_period_save_changes
                    else -> R.string.log_period_save
                }
                Text(stringResource(label))
            }
        }
    }

    if (showStartPicker) {
        DatePickerDialogForDate(
            initialDate = uiState.startDate,
            onConfirm = onStartDateSelected,
            onDismiss = { showStartPicker = false },
        )
    }

    if (showEndPicker) {
        DatePickerDialogForDate(
            initialDate = uiState.endDate ?: uiState.startDate,
            onConfirm = onEndDateSelected,
            onDismiss = { showEndPicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialogForDate(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toPickerMillis(),
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { onConfirm(it.toPickerDate()) }
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(state = datePickerState)
    }
}
