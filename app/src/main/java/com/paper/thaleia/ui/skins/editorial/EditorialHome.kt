package com.paper.thaleia.ui.skins.editorial

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.ui.core.FertileWindowDates
import com.paper.thaleia.ui.core.HomeActions
import com.paper.thaleia.ui.core.HomeEstimateSupporting
import com.paper.thaleia.ui.core.PhaseWarmMessage
import com.paper.thaleia.ui.core.JournalPillButton
import com.paper.thaleia.ui.core.PregnancyHomeCard
import com.paper.thaleia.ui.core.PregnancyPillButton
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.DebugBadge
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
fun EditorialHomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    val locale = LocalConfiguration.current.locales[0]
    SkinPageScaffold(
        title = stringResource(R.string.app_name),
        titleBadge = { DebugBadge() },
        kicker = stringResource(R.string.skin_editorial_tagline),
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
            verticalArrangement = Arrangement.spacedBy(24.dp),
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
                    EditorialLead(uiState, actions)

                    if (uiState.todayDate != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorialIndexLabel(
                                index = "02",
                                title = stringResource(R.string.home_today_title),
                            )
                            SkinCard(modifier = Modifier.fillMaxWidth()) {
                                SkinTodaySummary(uiState)
                                if (uiState.todayExpanded) {
                                    SkinTodayEditor(uiState = uiState, actions = actions)
                                } else {
                                    SkinOutlinedButton(
                                        onClick = actions.onExpandToday,
                                        enabled = !uiState.todaySaving,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(stringResource(R.string.home_today_tell_me))
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.pregnancyActive) {
                        PregnancyHomeCard(
                            uiState = uiState,
                            onOpenPregnancy = actions.onOpenPregnancy,
                            onOpenJournal = actions.onOpenJournal,
                            onShowInfo = actions.onShowPregnancyInfo,
                        )
                    } else if (uiState.hasCycles) {
                        EditorialForecast(uiState, actions)
                        uiState.cycleDay?.let { day ->
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                EditorialIndexLabel(
                                    index = "05",
                                    title = stringResource(R.string.home_cycle_day, day),
                                )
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
                }
            }
        }
    }
}

@Composable
private fun EditorialIndexLabel(
    index: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = index,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(18.dp)
                .height(1.dp)
                .then(Modifier),
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f))
        }
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EditorialLead(uiState: HomeUiState, actions: HomeActions) {
    val phase = uiState.currentPhase
    val cycleDay = uiState.cycleDay
    if (phase == null && cycleDay == null) return
    val range = uiState.highlights.phase
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialIndexLabel(
            index = "01",
            title = stringResource(
                if (phase != null) R.string.home_phase_title else R.string.home_cycle_day,
                cycleDay ?: 0,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (phase != null) {
                    Text(
                        text = stringResource(phase.labelRes()),
                        fontFamily = FontFamily.Cursive,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        fontSize = 56.sp,
                        lineHeight = 60.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(phase.personalityRes()),
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            Column(
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = cycleDay?.toString() ?: "—",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 72.sp,
                    lineHeight = 72.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.home_cycle_day_label_short).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f))
        if (phase != null) {
            PhaseWarmMessage(
                phase = phase,
                hasCycles = uiState.hasCycles,
                lateCycleStatus = uiState.lateCycleStatus,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 25.sp,
                ),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (phase != null) {
                SkinActionButton(
                    onClick = actions.onShowPhaseInfo,
                    contentDescription = stringResource(R.string.home_phase_about),
                    iconRes = LocalSkin.current.icons.info,
                )
            }
            Spacer(Modifier.weight(1f))
            if (range != null) {
                TextButton(onClick = { actions.onShowOnCalendar(range) }) {
                    Text(
                        text = stringResource(R.string.home_cell_show_on_calendar),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialForecast(uiState: HomeUiState, actions: HomeActions) {
    val locale = LocalConfiguration.current.locales[0]
    val fertile = uiState.fertileWindow
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EditorialIndexLabel(
                index = "03",
                title = stringResource(R.string.home_estimate_title),
            )
            val estimate = uiState.estimateDate
            if (estimate != null) {
                val range = uiState.highlights.estimatedPeriod
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (range != null) {
                                Modifier.clickable { actions.onShowOnCalendar(range) }
                            } else {
                                Modifier
                            },
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = estimate.formatForDisplay(locale),
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 25.sp,
                        lineHeight = 29.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    HomeEstimateSupporting(uiState)
                }
            } else {
                Text(
                    text = stringResource(R.string.home_estimate_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (fertile != null) {
            val range = uiState.highlights.fertileWindow
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorialIndexLabel(
                        index = "04",
                        title = stringResource(R.string.home_fertile_window_title),
                        modifier = Modifier.weight(1f),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (range != null) {
                                Modifier.clickable { actions.onShowOnCalendar(range) }
                            } else {
                                Modifier
                            },
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FertileWindowDates(
                        start = fertile.start,
                        endInclusive = fertile.endInclusive,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        text = "${fertile.start.formatForDisplay(locale)} - ${fertile.endInclusive.formatForDisplay(locale)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    uiState.fertileWindowReason?.let { reason ->
                        Text(text = reason, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JournalPillButton(
                            onClick = actions.onOpenJournal,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        PregnancyPillButton(
                            onClick = actions.onOpenPregnancy,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
