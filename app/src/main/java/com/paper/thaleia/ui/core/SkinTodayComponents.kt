package com.paper.thaleia.ui.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.ui.DayLogLabelEditor
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.LocalCustomLogCatalog
import com.paper.thaleia.ui.SectionHeader
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.formatWeightKgInput
import com.paper.thaleia.ui.home.HomeUiState
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.theme.LocalAppSkin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkinTodaySummary(
    uiState: HomeUiState,
    modifier: Modifier = Modifier,
) {
    val skin = LocalAppSkin.current
    val locale = LocalConfiguration.current.locales[0]
    val visibleCategories = LocalCategoryOrder.current
    val catalog = LocalCustomLogCatalog.current
    val labels = uiState.todayLabels
        .filter { it.category in visibleCategories && it !in catalog.hiddenBuiltInLabels }
        .sortedBy { it.ordinal }
    val customLabels = uiState.todayCustomLabels.mapNotNull { catalog.label(it) }.filter { custom ->
        val builtIn = LogCategory.fromKey(custom.categoryKey)
        if (builtIn != null) {
            builtIn in visibleCategories
        } else {
            catalog.category(custom.categoryKey) != null &&
                !catalog.isCategoryHidden(custom.categoryKey)
        }
    }
    val showWeight = uiState.todayWeightKg != null && LogCategory.WEIGHT in visibleCategories
    val hasAnything =         uiState.todayIsPeriodDay || uiState.todayIsPregnancyDay || labels.isNotEmpty() || customLabels.isNotEmpty() ||
        showWeight || uiState.todayNote.isNotBlank()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        uiState.todayDate?.let { date ->
            Text(
                text = date.formatForDisplay(locale),
                style = if (skin == AppSkin.EDITORIAL) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.bodySmall
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!hasAnything) {
            Text(
                text = stringResource(R.string.home_today_nothing_logged),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            if (uiState.todayIsPeriodDay) {
                if (LogCategory.FLOW in visibleCategories) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            painter = painterResource(uiState.todayFlow.iconRes()),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(uiState.todayFlow.labelRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.home_today_not_period),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (labels.isNotEmpty()) {
                if (skin == AppSkin.MINIMALIST) {
                    val labelTexts = labels.map { stringResource(it.labelRes()) }
                    Text(
                        text = labelTexts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    val pillContainer = when (skin) {
                        AppSkin.ROSEWATER -> MaterialTheme.colorScheme.primaryContainer
                        AppSkin.AETHER -> MaterialTheme.colorScheme.secondaryContainer
                        AppSkin.SOLSTICE -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> Color.Transparent
                    }
                    val pillContent = when (skin) {
                        AppSkin.ROSEWATER -> MaterialTheme.colorScheme.onPrimaryContainer
                        AppSkin.AETHER -> MaterialTheme.colorScheme.onSecondaryContainer
                        AppSkin.SOLSTICE -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        labels.forEach { label ->
                            val description = stringResource(label.labelRes())
                            when (skin) {
                                AppSkin.BOTANICAL -> SkinChip(label = description, selected = false, onClick = {}, enabled = false)
                                AppSkin.ROSEWATER, AppSkin.AETHER, AppSkin.SOLSTICE -> Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(pillContainer)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .semantics { contentDescription = description },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(label.iconRes()),
                                        contentDescription = null,
                                        tint = pillContent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = description,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pillContent,
                                    )
                                }
                                else -> Row(
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .semantics { contentDescription = description },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(label.iconRes()),
                                        contentDescription = description,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    if (skin == AppSkin.EDITORIAL) {
                                        Text(text = description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (customLabels.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    customLabels.forEach { customLabel ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Text(
                                text = customLabel.name,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
            if (showWeight) {
                uiState.todayWeightKg?.let { weight ->
                    Text(
                        text = stringResource(R.string.home_today_weight_summary, formatWeightKgInput(weight)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            if (uiState.todayNote.isNotBlank()) {
                Text(
                    text = stringResource(R.string.home_today_note_summary, uiState.todayNote),
                    style = if (skin == AppSkin.EDITORIAL) {
                        MaterialTheme.typography.bodyLarge
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkinTodayEditor(
    uiState: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val periodDayLabel = stringResource(R.string.day_edit_period_day)
    val pregnancyDayLabel = stringResource(R.string.calendar_day_pregnancy)
    val visibleCategories = LocalCategoryOrder.current
    val catalog = LocalCustomLogCatalog.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = periodDayLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = uiState.todayDraftIsPeriodDay,
                    onCheckedChange = actions.onTodayPeriodDayChanged,
                    enabled = !uiState.todaySaving,
                    modifier = Modifier.semantics { contentDescription = periodDayLabel },
                )
            }
            if (uiState.pregnancyActive) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = pregnancyDayLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = uiState.todayDraftIsPregnancyDay,
                        onCheckedChange = actions.onTodayPregnancyDayChanged,
                        enabled = !uiState.todaySaving,
                        modifier = Modifier.semantics { contentDescription = pregnancyDayLabel },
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
                        selected = uiState.todayDraftFlow == flow,
                        onClick = { actions.onTodayFlowSelected(flow) },
                        enabled = uiState.todayDraftIsPeriodDay && !uiState.todaySaving,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(flow.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
                if (LogLabel.BLOOD_CLOTS !in catalog.hiddenBuiltInLabels) {
                    SkinChip(
                        label = stringResource(LogLabel.BLOOD_CLOTS.labelRes()),
                        selected = LogLabel.BLOOD_CLOTS in uiState.todayDraftLabels,
                        onClick = { actions.onTodayLabelToggled(LogLabel.BLOOD_CLOTS) },
                        enabled = uiState.todayDraftIsPeriodDay && !uiState.todaySaving,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(LogLabel.BLOOD_CLOTS.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }
        DayLogLabelEditor(
            selectedLabels = uiState.todayDraftLabels,
            onLabelToggled = actions.onTodayLabelToggled,
            selectedCustomLabels = uiState.todayDraftCustomLabels,
            onCustomLabelToggled = actions.onTodayCustomLabelToggled,
            weightText = uiState.todayDraftWeightText,
            onWeightChanged = actions.onTodayWeightChanged,
            enabled = !uiState.todaySaving,
        )
        OutlinedTextField(
            value = uiState.todayDraftNote,
            onValueChange = actions.onTodayNoteChanged,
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
        Spacer(Modifier.height(2.dp))
        SkinPrimaryButton(
            onClick = actions.onSaveToday,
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
}
