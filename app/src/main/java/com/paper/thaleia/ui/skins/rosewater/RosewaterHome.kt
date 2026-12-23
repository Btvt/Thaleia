package com.paper.thaleia.ui.skins.rosewater

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.ui.LocalCategoryOrder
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
import com.paper.thaleia.ui.core.SkinChip
import com.paper.thaleia.ui.core.SkinCycleProgression
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.core.SkinTodayEditor
import com.paper.thaleia.ui.core.SkinTodaySummary
import com.paper.thaleia.ui.core.periodCountdownLabel
import com.paper.thaleia.ui.core.rememberHomeGreeting
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.home.HomeUiState
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.personalityRes
import com.paper.thaleia.ui.theme.LocalDarkTheme
import com.paper.thaleia.ui.theme.LocalSkin

@Composable
fun RosewaterHomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    val locale = LocalConfiguration.current.locales[0]
    SkinPageScaffold(
        title = rememberHomeGreeting(),
        titleBadge = { DebugBadge() },
        kicker = stringResource(R.string.app_name),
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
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
                    if (uiState.pregnancyActive) {
                        PregnancyHomeCard(
                            uiState = uiState,
                            onOpenPregnancy = actions.onOpenPregnancy,
                            onOpenJournal = actions.onOpenJournal,
                            onShowInfo = actions.onShowPregnancyInfo,
                        )
                        RosewaterTodayCard(uiState, actions)
                    } else if (uiState.hasCycles) {
                        RosewaterHero(uiState, actions)
                        RosewaterTodayCard(uiState, actions)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SkinCard(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_estimate_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                val estimate = uiState.estimateDate
                                if (estimate != null) {
                                    Text(
                                        text = estimate.formatForDisplay(locale),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    periodCountdownLabel(uiState)?.let { countdown ->
                                        Text(
                                            text = countdown,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.home_estimate_unavailable),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            SkinCard(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_fertile_window_title),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                val fertile = uiState.fertileWindow
                                if (fertile != null) {
                                    FertileWindowDates(fertile.start, fertile.endInclusive)
                                    uiState.fertileWindowReason?.let { reason ->
                                        Text(
                                            text = reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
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
                                HomeEstimateSupporting(uiState)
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
private fun RosewaterHero(uiState: HomeUiState, actions: HomeActions) {
    val phase = uiState.currentPhase
    if (phase == null && uiState.cycleDay == null) return
    val dark = LocalDarkTheme.current
    val art = LocalSkin.current.art
    val heroColors = if (dark) art.darkHero else art.lightHero
    val onHero = if (dark) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSecondary
    val range = uiState.highlights.phase
    val average = (uiState.averageCycleLengthDays ?: 28).coerceAtLeast(1)
    val fraction = ((uiState.cycleDay ?: 0).toFloat() / average.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(heroColors))
            .then(
                if (range != null) {
                    Modifier.clickable { actions.onShowOnCalendar(range) }
                } else {
                    Modifier
                },
            )
            .padding(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_phase_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = onHero.copy(alpha = 0.82f),
                    )
                    if (phase != null) {
                        Text(
                            text = stringResource(phase.labelRes()),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = onHero,
                        )
                        Text(
                            text = stringResource(phase.personalityRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onHero.copy(alpha = 0.86f),
                        )
                    }
                }
                Box(
                    modifier = Modifier.size(128.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 12.dp.toPx()
                        drawArc(
                            color = onHero.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = onHero,
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.cycleDay?.toString() ?: "—",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = onHero,
                        )
                        Text(
                            text = stringResource(R.string.home_cycle_day_label_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = onHero.copy(alpha = 0.84f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val countdown = periodCountdownLabel(uiState)
                if (countdown != null) {
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = onHero,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(onHero.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (phase != null) {
                    IconButton(
                        onClick = actions.onShowPhaseInfo,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.info),
                            contentDescription = stringResource(R.string.home_phase_about),
                            tint = onHero,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (phase != null) {
                CompositionLocalProvider(LocalContentColor provides onHero) {
                    PhaseWarmMessage(
                        phase = phase,
                        hasCycles = uiState.hasCycles,
                        lateCycleStatus = uiState.lateCycleStatus,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = onHero),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RosewaterTodayCard(uiState: HomeUiState, actions: HomeActions) {
    if (uiState.todayDate == null) return
    val visibleCategories = LocalCategoryOrder.current
    val quickLabels = listOf(
        LogLabel.CALM,
        LogLabel.ENERGETIC,
        LogLabel.CRAMPS,
        LogLabel.HEADACHE,
        LogLabel.FATIGUE,
    ).filter { it.category in visibleCategories }
    SkinCard(modifier = Modifier.fillMaxWidth()) {
        SkinSectionTitle(title = stringResource(R.string.home_quick_checkin_title))
        if (quickLabels.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickLabels.forEach { label ->
                    SkinChip(
                        label = stringResource(label.labelRes()),
                        selected = label in uiState.todayDraftLabels,
                        onClick = {
                            actions.onTodayLabelToggled(label)
                            if (!uiState.todayExpanded) actions.onExpandToday()
                        },
                        enabled = !uiState.todaySaving,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(label.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }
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
