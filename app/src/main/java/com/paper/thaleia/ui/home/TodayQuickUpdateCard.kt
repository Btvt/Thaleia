package com.paper.thaleia.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.ui.DayLogLabelEditor
import com.paper.thaleia.ui.LogLabelChip
import com.paper.thaleia.ui.SectionHeader
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayQuickUpdateCard(
    uiState: HomeUiState,
    onExpand: () -> Unit,
    onPeriodDayChanged: (Boolean) -> Unit,
    onFlowSelected: (FlowLevel) -> Unit,
    onLabelToggled: (LogLabel) -> Unit,
    onWeightChanged: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_today_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                uiState.todayDate?.let { date ->
                    Text(
                        text = date.formatForDisplay(locale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (uiState.todayExpanded) {
                TodayEditor(
                    uiState = uiState,
                    onPeriodDayChanged = onPeriodDayChanged,
                    onFlowSelected = onFlowSelected,
                    onLabelToggled = onLabelToggled,
                    onWeightChanged = onWeightChanged,
                    onNoteChanged = onNoteChanged,
                    onSave = onSave,
                )
            } else {
                TodaySummary(uiState = uiState)
                FilledTonalButton(
                    onClick = onExpand,
                    enabled = !uiState.todaySaving && uiState.todayDate != null,
                    modifier = Modifier.fillMaxWidth(),
                )                 {
                    Text(stringResource(R.string.home_today_tell_me))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodaySummary(uiState: HomeUiState) {
    val hasPeriod = uiState.todayIsPeriodDay
    val labels = uiState.todayLabels.sortedBy { it.ordinal }
    val weight = uiState.todayWeightKg
    val note = uiState.todayNote
    val hasAnything = hasPeriod || labels.isNotEmpty() || weight != null || note.isNotBlank()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!hasAnything) {
            Text(
                text = stringResource(R.string.home_today_nothing_logged),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            if (hasPeriod || labels.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        6.dp,
                        Alignment.CenterHorizontally,
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (hasPeriod) {
                        SummaryPill(
                            iconRes = uiState.todayFlow.iconRes(),
                            description = stringResource(uiState.todayFlow.labelRes()),
                        )
                    }
                    labels.forEach { label ->
                        SummaryPill(
                            iconRes = label.iconRes(),
                            description = stringResource(label.labelRes()),
                        )
                    }
                }
            }
            if (!hasPeriod) {
                Text(
                    text = stringResource(R.string.home_today_not_period),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (weight != null) {
                Text(
                    text = stringResource(
                        R.string.home_today_weight_summary,
                        com.paper.thaleia.ui.formatWeightKgInput(weight),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (note.isNotBlank()) {
                Text(
                    text = stringResource(R.string.home_today_note_summary, note),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun SummaryPill(iconRes: Int, description: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .size(18.dp)
                .semantics { contentDescription = description },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayEditor(
    uiState: HomeUiState,
    onPeriodDayChanged: (Boolean) -> Unit,
    onFlowSelected: (FlowLevel) -> Unit,
    onLabelToggled: (LogLabel) -> Unit,
    onWeightChanged: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.day_edit_period_day),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = uiState.todayDraftIsPeriodDay,
            onCheckedChange = onPeriodDayChanged,
            enabled = !uiState.todaySaving,
        )
    }

    SectionHeader(title = stringResource(R.string.day_log_flow_label))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(FlowLevel.LIGHT, FlowLevel.MEDIUM, FlowLevel.HEAVY).forEach { flow ->
            FilterChip(
                selected = uiState.todayDraftFlow == flow,
                onClick = { onFlowSelected(flow) },
                enabled = uiState.todayDraftIsPeriodDay && !uiState.todaySaving,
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
        LogLabelChip(
            label = LogLabel.BLOOD_CLOTS,
            selected = LogLabel.BLOOD_CLOTS in uiState.todayDraftLabels,
            enabled = uiState.todayDraftIsPeriodDay && !uiState.todaySaving,
            onToggle = { onLabelToggled(LogLabel.BLOOD_CLOTS) },
        )
    }

    DayLogLabelEditor(
        selectedLabels = uiState.todayDraftLabels,
        onLabelToggled = onLabelToggled,
        weightText = uiState.todayDraftWeightText,
        onWeightChanged = onWeightChanged,
        enabled = !uiState.todaySaving,
    )

    OutlinedTextField(
        value = uiState.todayDraftNote,
        onValueChange = onNoteChanged,
        enabled = !uiState.todaySaving,
        label = { Text(stringResource(R.string.day_log_note_label)) },
        supportingText = {
            Text(
                stringResource(
                    R.string.day_log_note_counter,
                    uiState.todayDraftNote.length,
                    MAX_DAY_LOG_NOTE_LENGTH,
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
        maxLines = 4,
    )

    if (uiState.todayError) {
        Text(
            text = stringResource(R.string.day_log_error_save),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }

    Text(
        text = stringResource(R.string.day_edit_settings_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(2.dp))
    Button(
        onClick = onSave,
        enabled = !uiState.todaySaving,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            stringResource(
                if (uiState.todaySaving) R.string.day_log_saving else R.string.day_edit_save,
            ),
        )
    }
}
