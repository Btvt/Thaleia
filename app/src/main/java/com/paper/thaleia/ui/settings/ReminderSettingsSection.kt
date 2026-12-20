package com.paper.thaleia.ui.settings

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.MAX_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.MIN_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.UpcomingReminder
import java.util.Locale
import kotlin.math.abs

@Composable
fun ReminderSettingsSection(
    uiState: SettingsUiState,
    onDailyEnabledChanged: (Boolean) -> Unit,
    onDailyTimeChanged: (Int, Int) -> Unit,
    onShowDetailsChanged: (Boolean) -> Unit,
    onAddReminder: () -> Unit,
    onEditReminder: (Long) -> Unit,
    onUpcomingEnabledChanged: (Long, Boolean) -> Unit,
    onRequestDeleteReminder: (Long) -> Unit,
    onReminderOffsetChanged: (String) -> Unit,
    onReminderLabelChanged: (String) -> Unit,
    onReminderEditorEnabledChanged: (Boolean) -> Unit,
    onReminderEditorTimeChanged: (Int, Int) -> Unit,
    onSaveReminder: () -> Unit,
    onDismissReminderEditor: () -> Unit,
    onConfirmDeleteReminder: () -> Unit,
    onDismissDeleteReminder: () -> Unit,
    onPauseTrackingChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val daily = uiState.reminders.daily

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.settings_reminders_title),
            style = MaterialTheme.typography.titleMedium,
        )

        if (!uiState.notificationsAllowed) {
            Text(
                text = stringResource(R.string.settings_reminders_permission_needed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_reminders_daily_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.settings_reminders_daily_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = daily.enabled,
                onCheckedChange = onDailyEnabledChanged,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_reminders_time),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = {
                    showTimePicker(context, daily.hour, daily.minute, onDailyTimeChanged)
                },
            ) {
                Text(formatReminderTime(daily.hour, daily.minute))
            }
        }

        Text(
            text = stringResource(R.string.settings_reminders_upcoming_title),
            style = MaterialTheme.typography.titleMedium,
        )

        if (uiState.hasEstimate == false) {
            Text(
                text = stringResource(R.string.settings_reminders_no_estimate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val upcoming = uiState.reminders.upcoming.sortedWith(
            compareBy({ it.offsetDays }, { it.hour }, { it.minute }, { it.id }),
        )
        if (upcoming.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_reminders_upcoming_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            upcoming.forEach { reminder ->
                ReminderRow(
                    reminder = reminder,
                    onEnabledChanged = { enabled ->
                        onUpcomingEnabledChanged(reminder.id, enabled)
                    },
                    onEdit = { onEditReminder(reminder.id) },
                    onDelete = { onRequestDeleteReminder(reminder.id) },
                )
            }
        }

        OutlinedButton(
            onClick = onAddReminder,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.settings_reminders_add))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_reminders_show_details_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.settings_reminders_show_details_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.reminders.showDetailsOnLockScreen,
                onCheckedChange = onShowDetailsChanged,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_reminders_pause_tracking_title),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.settings_reminders_pause_tracking_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.reminders.pauseTracking,
                onCheckedChange = onPauseTrackingChanged,
            )
        }
    }

    uiState.reminderEditor?.let { editor ->
        ReminderEditorDialog(
            editor = editor,
            onOffsetChanged = onReminderOffsetChanged,
            onLabelChanged = onReminderLabelChanged,
            onEnabledChanged = onReminderEditorEnabledChanged,
            onTimeChanged = onReminderEditorTimeChanged,
            onSave = onSaveReminder,
            onDismiss = onDismissReminderEditor,
        )
    }

    uiState.reminderDeleteId?.let {
        AlertDialog(
            onDismissRequest = onDismissDeleteReminder,
            title = { Text(stringResource(R.string.settings_reminders_delete_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reminders_delete_confirm_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteReminder) {
                    Text(
                        text = stringResource(R.string.settings_reminders_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteReminder) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ReminderRow(
    reminder: UpcomingReminder,
    onEnabledChanged: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val summary = stringResource(
        R.string.settings_reminder_summary,
        reminderOffsetSummary(reminder.offsetDays),
        formatReminderTime(reminder.hour, reminder.minute),
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (reminder.label.isNotBlank()) {
                        Text(
                            text = reminder.label,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Text(
                        text = summary,
                        style = if (reminder.label.isBlank()) {
                            MaterialTheme.typography.bodyLarge
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                    )
                }
                Switch(
                    checked = reminder.enabled,
                    onCheckedChange = onEnabledChanged,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEdit) {
                    Text(stringResource(R.string.settings_reminders_edit_action))
                }
                TextButton(onClick = onDelete) {
                    Text(
                        text = stringResource(R.string.settings_reminders_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderEditorDialog(
    editor: ReminderEditorUiState,
    onOffsetChanged: (String) -> Unit,
    onLabelChanged: (String) -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    onTimeChanged: (Int, Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (editor.reminderId == null) {
                        R.string.settings_reminders_new
                    } else {
                        R.string.settings_reminders_edit_title
                    },
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = editor.offsetDaysText,
                    onValueChange = onOffsetChanged,
                    label = { Text(stringResource(R.string.settings_reminders_offset_label)) },
                    isError = editor.offsetError,
                    supportingText = {
                        if (editor.offsetError) {
                            Text(
                                stringResource(
                                    R.string.settings_reminders_offset_error,
                                    MIN_REMINDER_OFFSET_DAYS,
                                    MAX_REMINDER_OFFSET_DAYS,
                                ),
                            )
                        } else {
                            Text(stringResource(R.string.settings_reminders_offset_help))
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_reminders_time),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            showTimePicker(context, editor.hour, editor.minute, onTimeChanged)
                        },
                    ) {
                        Text(formatReminderTime(editor.hour, editor.minute))
                    }
                }

                OutlinedTextField(
                    value = editor.label,
                    onValueChange = onLabelChanged,
                    label = { Text(stringResource(R.string.settings_reminders_label_label)) },
                    supportingText = {
                        Text(stringResource(R.string.settings_reminders_label_help))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_reminders_enabled),
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = editor.enabled,
                        onCheckedChange = onEnabledChanged,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(stringResource(R.string.settings_reminders_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun reminderOffsetSummary(offsetDays: Int): String = when {
    offsetDays < 0 -> {
        val days = abs(offsetDays)
        pluralStringResource(R.plurals.settings_reminder_days_before, days, days)
    }
    offsetDays > 0 -> pluralStringResource(
        R.plurals.settings_reminder_days_after,
        offsetDays,
        offsetDays,
    )
    else -> stringResource(R.string.settings_reminder_on_estimate)
}

private fun showTimePicker(
    context: Context,
    hour: Int,
    minute: Int,
    onSelected: (Int, Int) -> Unit,
) {
    TimePickerDialog(
        context,
        { _, selectedHour, selectedMinute -> onSelected(selectedHour, selectedMinute) },
        hour,
        minute,
        DateFormat.is24HourFormat(context),
    ).show()
}

private fun formatReminderTime(hour: Int, minute: Int): String =
    String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
