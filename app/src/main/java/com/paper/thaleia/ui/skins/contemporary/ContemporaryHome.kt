package com.paper.thaleia.ui.skins.contemporary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
fun ContemporaryHomeScreen(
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                uiState.isLoading -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    Text(stringResource(R.string.home_loading), style = MaterialTheme.typography.bodyMedium)
                }
                uiState.hasError -> {
                    Text(stringResource(R.string.home_error), color = MaterialTheme.colorScheme.error)
                    SkinOutlinedButton(onClick = actions.onRetry) { Text(stringResource(R.string.home_retry)) }
                }
                else -> {
                    if (uiState.todayDate != null) {
                        SkinCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.home_today_title).uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                    )
                                    SkinTodaySummary(uiState)
                                }
                                if (!uiState.todayExpanded) {
                                    SkinPrimaryButton(onClick = actions.onExpandToday) {
                                        Text("+", style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                            }
                            if (uiState.todayExpanded) {
                                SkinTodayEditor(uiState = uiState, actions = actions)
                            }
                        }
                    }
                    if (uiState.hasCycles) {
                        val phase = uiState.currentPhase
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_phase_title).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                    )
                                    if (phase != null) {
                                        Text(
                                            text = stringResource(phase.labelRes()),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Black,
                                        )
                                        Text(
                                            text = stringResource(phase.personalityRes()),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        SkinActionButton(
                                            onClick = actions.onShowPhaseInfo,
                                            contentDescription = stringResource(R.string.home_phase_about),
                                            iconRes = LocalSkin.current.icons.info,
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(0.75f)
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                SkinCycleRing(
                                    cycleDay = uiState.cycleDay,
                                    averageCycleLengthDays = uiState.averageCycleLengthDays,
                                    currentPhase = phase,
                                )
                            }
                        }
                        if (phase != null) {
                            SkinCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                PhaseWarmMessage(
                                    phase = phase,
                                    hasCycles = uiState.hasCycles,
                                    lateCycleStatus = uiState.lateCycleStatus,
                                )
                            }
                        }
                        val estimate = uiState.estimateDate
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SkinCard(
                                modifier = Modifier.weight(1f),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_estimate_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                )
                                if (estimate != null) {
                                    Text(
                                        text = estimate.formatForDisplay(LocalConfiguration.current.locales[0]),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Black,
                                    )
                                    HomeEstimateSupporting(uiState)
                                } else {
                                    Text(
                                        text = stringResource(R.string.home_estimate_unavailable),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            SkinCard(
                                modifier = Modifier.weight(1f),
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_fertile_window_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                )
                                uiState.fertileWindow?.let { fertile ->
                                    FertileWindowDates(fertile.start, fertile.endInclusive)
                                    uiState.fertileWindowReason?.let { reason ->
                                        Text(reason, style = MaterialTheme.typography.bodySmall)
                                    }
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
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_log_period).uppercase(),
                            fontWeight = FontWeight.Black,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}
