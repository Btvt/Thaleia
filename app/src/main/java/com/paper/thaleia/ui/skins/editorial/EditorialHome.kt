package com.paper.thaleia.ui.skins.editorial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.ui.core.FertileWindowDates
import com.paper.thaleia.ui.core.HomeActions
import com.paper.thaleia.ui.core.HomeEstimateSupporting
import com.paper.thaleia.ui.core.PhaseWarmMessage
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinCycleProgression
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.core.SkinTodayEditor
import com.paper.thaleia.ui.core.SkinTodaySummary
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.home.HomeUiState
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.personalityRes
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.theme.phaseIcon

@Composable
fun EditorialHomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    val locale = LocalConfiguration.current.locales[0]
    SkinPageScaffold(
        title = stringResource(R.string.app_name),
        kicker = stringResource(R.string.home_today_title),
        subtitle = uiState.todayDate?.formatForDisplay(locale),
        actions = {
            SkinActionButton(
                onClick = actions.onOpenNotifications,
                contentDescription = stringResource(R.string.home_open_notifications),
                iconRes = LocalSkin.current.icons.notifications,
            )
            SkinActionButton(
                onClick = actions.onOpenHelp,
                contentDescription = stringResource(R.string.home_open_help),
                iconRes = LocalSkin.current.icons.help,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            HomeStateBlock(uiState, actions)
            if (!uiState.isLoading && !uiState.hasError) {
                if (uiState.todayDate != null) {
                    SkinCard(modifier = Modifier.fillMaxWidth()) {
                        SkinSectionTitle(title = stringResource(R.string.home_today_title))
                        SkinTodaySummary(uiState)
                        if (uiState.todayExpanded) {
                            SkinTodayEditor(uiState = uiState, actions = actions)
                        } else {
                            SkinOutlinedButton(
                                onClick = actions.onExpandToday,
                                enabled = !uiState.todaySaving && uiState.todayDate != null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.home_today_tell_me))
                            }
                        }
                    }
                }
                if (uiState.hasCycles) {
                    EditorialPhase(uiState, actions)
                    EditorialFertile(uiState, actions)
                    EditorialEstimate(uiState, actions)
                    if (uiState.cycleDay != null) {
                        SectionLabel(stringResource(R.string.home_cycle_day, uiState.cycleDay))
                        uiState.progression?.let { progression ->
                            SkinCycleProgression(
                                progression = progression,
                                cycleDay = uiState.cycleDay,
                                averageCycleLengthDays = uiState.averageCycleLengthDays,
                                currentPhase = uiState.currentPhase,
                                onClick = actions.onOpenCalendar,
                            )
                        }
                    }
                } else {
                    SkinCard(modifier = Modifier.fillMaxWidth()) {
                        SkinSectionTitle(title = stringResource(R.string.home_empty_title))
                        Text(
                            text = stringResource(R.string.home_empty_body),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                SkinPrimaryButton(
                    onClick = actions.onOpenCalendar,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(LocalSkin.current.icons.calendar),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.home_log_period))
                }
            }
        }
    }
}

@Composable
private fun HomeStateBlock(uiState: HomeUiState, actions: HomeActions) {
    when {
        uiState.isLoading -> Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator()
            Text(stringResource(R.string.home_loading), style = MaterialTheme.typography.bodyMedium)
        }
        uiState.hasError -> {
            Text(stringResource(R.string.home_error), color = MaterialTheme.colorScheme.error)
            SkinOutlinedButton(onClick = actions.onRetry) { Text(stringResource(R.string.home_retry)) }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
private fun EditorialPhase(uiState: HomeUiState, actions: HomeActions) {
    val phase = uiState.currentPhase ?: return
    val range = uiState.highlights.phase
    val showOnCalendarLabel = stringResource(R.string.home_cell_show_on_calendar)
    SkinCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = range?.let { { actions.onShowOnCalendar(it) } },
    ) {
        SkinSectionTitle(title = stringResource(R.string.home_phase_title))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(LocalSkin.current.icons.phaseIcon(phase)),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(phase.labelRes()),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(phase.personalityRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                uiState.cycleDay?.let { day ->
                    Text(
                        text = stringResource(R.string.home_phase_days_single, day),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            SkinActionButton(
                onClick = actions.onShowPhaseInfo,
                contentDescription = stringResource(R.string.home_phase_about),
                iconRes = LocalSkin.current.icons.info,
            )
        }
        PhaseWarmMessage(
            phase = phase,
            hasCycles = uiState.hasCycles,
            lateCycleStatus = uiState.lateCycleStatus,
        )
        if (range != null) {
            Text(
                text = showOnCalendarLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun EditorialFertile(uiState: HomeUiState, actions: HomeActions) {
    val fertile = uiState.fertileWindow ?: return
    val range = uiState.highlights.fertileWindow
    SkinCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = range?.let { { actions.onShowOnCalendar(it) } },
    ) {
        SkinSectionTitle(title = stringResource(R.string.home_fertile_window_title))
        FertileWindowDates(
            start = fertile.start,
            endInclusive = fertile.endInclusive,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            text = "${fertile.start.formatForDisplay(LocalConfiguration.current.locales[0])} - ${fertile.endInclusive.formatForDisplay(LocalConfiguration.current.locales[0])}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.fertileWindowReason?.let { reason ->
            Text(text = reason, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EditorialEstimate(uiState: HomeUiState, actions: HomeActions) {
    val estimateDate = uiState.estimateDate
    val locale = LocalConfiguration.current.locales[0]
    if (estimateDate != null) {
        val range = uiState.highlights.estimatedPeriod
        SkinCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = range?.let { { actions.onShowOnCalendar(it) } },
        ) {
            SkinSectionTitle(title = stringResource(R.string.home_estimate_title))
            Text(
                text = estimateDate.formatForDisplay(locale),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            HomeEstimateSupporting(uiState)
        }
    } else {
        SkinCard(modifier = Modifier.fillMaxWidth()) {
            SkinSectionTitle(title = stringResource(R.string.home_estimate_title))
            Text(
                text = stringResource(R.string.home_estimate_unavailable),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
