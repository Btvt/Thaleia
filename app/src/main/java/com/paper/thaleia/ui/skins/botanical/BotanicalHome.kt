package com.paper.thaleia.ui.skins.botanical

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
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.ui.core.FertileWindowDates
import com.paper.thaleia.ui.core.HomeActions
import com.paper.thaleia.ui.core.HomeEstimateSupporting
import com.paper.thaleia.ui.core.PhaseWarmMessage
import com.paper.thaleia.ui.core.PregnancyHomeCard
import com.paper.thaleia.ui.core.PregnancyHomeActions
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.DebugBadge
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinCycleProgression
import com.paper.thaleia.ui.core.SkinCycleRing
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
fun BotanicalHomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    SkinPageScaffold(
        title = stringResource(R.string.app_name),
        titleBadge = { DebugBadge() },
        kicker = stringResource(R.string.appearance_preview_today),
        subtitle = stringResource(R.string.skin_botanical_tagline),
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
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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
                else -> {
                    BotanicalCycleHero(uiState, actions)
                    if (uiState.todayDate != null) {
                        SkinCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        ) {
                            SkinSectionTitle(title = stringResource(R.string.home_today_title))
                            SkinTodaySummary(uiState)
                            if (uiState.todayExpanded) {
                                SkinTodayEditor(uiState = uiState, actions = actions)
                            } else {
                                SkinPrimaryButton(
                                    onClick = actions.onExpandToday,
                                    enabled = !uiState.todaySaving,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.home_today_tell_me))
                                }
                            }
                        }
                    }
                    if (uiState.pregnancyActive) {
                        PregnancyHomeCard(
                            uiState = uiState,
                            onOpenPregnancy = actions.onOpenPregnancy,
                            onOpenJournal = actions.onOpenJournal,
                            onOpenBaby = actions.onOpenBaby,
                            onShowInfo = actions.onShowPregnancyInfo,
                        )
                    } else if (uiState.hasCycles) {
                        uiState.fertileWindow?.let { fertile ->
                            val range = uiState.highlights.fertileWindow
                            SkinCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                onClick = range?.let { { actions.onShowOnCalendar(it) } },
                            ) {
                                SkinSectionTitle(title = stringResource(R.string.home_fertile_window_title))
                                FertileWindowDates(fertile.start, fertile.endInclusive)
                                uiState.fertileWindowReason?.let { reason ->
                                    Text(reason, style = MaterialTheme.typography.bodyMedium)
                                }
                                PregnancyHomeActions(
                                    onOpenPregnancy = actions.onOpenPregnancy,
                                    onOpenJournal = actions.onOpenJournal,
                                    onOpenBaby = actions.onOpenBaby,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        val estimate = uiState.estimateDate
                        SkinCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            onClick = uiState.highlights.estimatedPeriod?.let { range ->
                                { actions.onShowOnCalendar(range) }
                            },
                        ) {
                            SkinSectionTitle(title = stringResource(R.string.home_estimate_title))
                            if (estimate != null) {
                                Text(
                                    text = estimate.formatForDisplay(LocalConfiguration.current.locales[0]),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                HomeEstimateSupporting(uiState)
                            } else {
                                Text(
                                    text = stringResource(R.string.home_estimate_unavailable),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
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
                    }                }
            }
        }
    }
}

@Composable
private fun BotanicalCycleHero(uiState: HomeUiState, actions: HomeActions) {
    val phase = uiState.currentPhase
    if (phase == null && uiState.cycleDay == null) return
    val range = uiState.highlights.phase
    SkinCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = range?.let { { actions.onShowOnCalendar(it) } },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SkinCycleRing(
                cycleDay = uiState.cycleDay,
                averageCycleLengthDays = uiState.averageCycleLengthDays,
                currentPhase = phase,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (phase != null) {
                    Text(
                        text = stringResource(R.string.home_phase_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(phase.labelRes()),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(phase.personalityRes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SkinActionButton(
                        onClick = actions.onShowPhaseInfo,
                        contentDescription = stringResource(R.string.home_phase_about),
                        iconRes = LocalSkin.current.icons.info,
                    )
                }
            }
        }
        if (phase != null) {
            PhaseWarmMessage(
                phase = phase,
                hasCycles = uiState.hasCycles,
                lateCycleStatus = uiState.lateCycleStatus,
            )
        }
    }
}
