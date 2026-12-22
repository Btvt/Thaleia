package com.paper.thaleia.ui.skins.minimalist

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

@Composable
fun MinimalistHomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    SkinPageScaffold(
        title = stringResource(R.string.app_name),
        kicker = stringResource(R.string.appearance_preview_today),
        subtitle = uiState.todayDate?.formatForDisplay(LocalConfiguration.current.locales[0]),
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                uiState.isLoading -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.home_loading), style = MaterialTheme.typography.bodyMedium)
                }
                uiState.hasError -> {
                    Text(stringResource(R.string.home_error), color = MaterialTheme.colorScheme.error)
                    SkinOutlinedButton(onClick = actions.onRetry) { Text(stringResource(R.string.home_retry)) }
                }
                else -> {
                    if (uiState.todayDate != null) {
                        SkinCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_today_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!uiState.todayExpanded) {
                                    SkinOutlinedButton(
                                        onClick = actions.onExpandToday,
                                        enabled = !uiState.todaySaving,
                                    ) {
                                        Text(stringResource(R.string.home_today_tell_me))
                                    }
                                }
                            }
                            SkinTodaySummary(uiState)
                            if (uiState.todayExpanded) {
                                SkinTodayEditor(uiState = uiState, actions = actions)
                            }
                        }
                    }
                    if (uiState.hasCycles) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val phase = uiState.currentPhase
                            SkinCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.home_phase_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                if (phase != null) {
                                    Text(
                                        text = stringResource(phase.labelRes()),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(phase.personalityRes()),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    uiState.cycleDay?.let { day ->
                                        Text(
                                            text = stringResource(R.string.home_phase_days_single, day),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                    SkinActionButton(
                                        onClick = actions.onShowPhaseInfo,
                                        contentDescription = stringResource(R.string.home_phase_about),
                                        iconRes = LocalSkin.current.icons.info,
                                    )
                                }
                            }
                            SkinCard(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.home_estimate_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                val estimate = uiState.estimateDate
                                if (estimate != null) {
                                    Text(
                                        text = estimate.formatForDisplay(LocalConfiguration.current.locales[0]),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    HomeEstimateSupporting(uiState)
                                    if (uiState.highlights.estimatedPeriod != null) {
                                        Text(
                                            text = stringResource(R.string.home_cell_show_on_calendar),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.home_estimate_unavailable),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                        if (uiState.currentPhase != null) {
                            SkinCard(modifier = Modifier.fillMaxWidth()) {
                                PhaseWarmMessage(
                                    phase = uiState.currentPhase,
                                    hasCycles = uiState.hasCycles,
                                    lateCycleStatus = uiState.lateCycleStatus,
                                )
                            }
                        }
                        uiState.fertileWindow?.let { fertile ->
                            SkinCard(modifier = Modifier.fillMaxWidth()) {
                                SkinSectionTitle(title = stringResource(R.string.home_fertile_window_title))
                                FertileWindowDates(fertile.start, fertile.endInclusive)
                                uiState.fertileWindowReason?.let { reason ->
                                    Text(reason, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        uiState.cycleDay?.let { day ->
                            SkinCard(modifier = Modifier.fillMaxWidth()) {
                                SkinSectionTitle(title = stringResource(R.string.home_cycle_day, day))
                                uiState.progression?.let { progression ->
                                    SkinCycleProgression(
                                        progression = progression,
                                        cycleDay = day,
                                        averageCycleLengthDays = uiState.averageCycleLengthDays,
                                        currentPhase = uiState.currentPhase,
                                        onClick = actions.onOpenCalendar,
                                    )
                                }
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
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_log_period).uppercase(),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
