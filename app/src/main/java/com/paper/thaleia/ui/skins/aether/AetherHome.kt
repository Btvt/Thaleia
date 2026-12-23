package com.paper.thaleia.ui.skins.aether

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.ui.core.FertileWindowDates
import com.paper.thaleia.ui.core.HomeActions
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
import com.paper.thaleia.ui.core.periodCountdownLabel
import com.paper.thaleia.ui.core.rememberHomeGreeting
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.home.HomeUiState
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.personalityRes
import com.paper.thaleia.ui.theme.LocalDarkTheme
import com.paper.thaleia.ui.theme.LocalSkin

@Composable
fun AetherHomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    val locale = LocalConfiguration.current.locales[0]
    SkinPageScaffold(
        title = stringResource(R.string.app_name),
        titleBadge = { DebugBadge() },
        kicker = rememberHomeGreeting().uppercase(),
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
                .verticalScroll(rememberScrollState()),
        ) {
            when {
                uiState.isLoading -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.home_loading), style = MaterialTheme.typography.bodyMedium)
                }
                uiState.hasError -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.home_error), color = MaterialTheme.colorScheme.error)
                    SkinOutlinedButton(onClick = actions.onRetry) { Text(stringResource(R.string.home_retry)) }
                }
                else -> {
                    if (uiState.hasCycles && !uiState.pregnancyActive) {
                        AetherSkyBand(uiState, actions)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        if (uiState.pregnancyActive) {
                            PregnancyHomeCard(
                                uiState = uiState,
                                onOpenPregnancy = actions.onOpenPregnancy,
                                onOpenJournal = actions.onOpenJournal,
                                onShowInfo = actions.onShowPregnancyInfo,
                            )
                        } else if (uiState.hasCycles) {
                            uiState.currentPhase?.let { phase -> AetherWarmMessage(phase, uiState) }
                            AetherForecastRow(uiState, actions)
                        } else {
                            SkinCard(modifier = Modifier.fillMaxWidth()) {
                                SkinSectionTitle(title = stringResource(R.string.home_empty_title))
                                Text(
                                    text = stringResource(R.string.home_empty_body),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                        if (uiState.todayDate != null) {
                            SkinCard(modifier = Modifier.fillMaxWidth()) {
                                SkinSectionTitle(title = stringResource(R.string.home_today_title))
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
                        if (uiState.hasCycles && !uiState.pregnancyActive) {
                            uiState.cycleDay?.let { day -> AetherCycleHorizon(day, uiState, actions) }
                        }                    }
                }
            }
        }
    }
}

/** Full-width sky band with a centered sun dial. No card frame, so it reads as open air. */
@Composable
private fun AetherSkyBand(uiState: HomeUiState, actions: HomeActions) {
    val phase = uiState.currentPhase
    if (phase == null && uiState.cycleDay == null) return
    val dark = LocalDarkTheme.current
    val art = LocalSkin.current.art
    val heroColors = if (dark) {
        listOf(art.darkHero.first(), art.darkSoft.last())
    } else {
        listOf(art.lightHero.first(), art.lightHero.last(), art.lightSoft.last())
    }
    val onHero = MaterialTheme.colorScheme.onBackground
    val range = uiState.highlights.phase
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(Brush.verticalGradient(heroColors))
            .then(
                if (range != null) {
                    Modifier.clickable { actions.onShowOnCalendar(range) }
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val sunCenter = Offset(size.width * 0.5f, size.height * 0.38f)
            val sunRadius = size.width * 0.25f
            drawCircle(
                color = if (dark) Color(0xFFB8D9F0).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.5f),
                radius = sunRadius,
                center = sunCenter,
            )
            drawCircle(
                color = onHero.copy(alpha = 0.10f),
                radius = sunRadius * 1.22f,
                center = sunCenter,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            val horizonY = size.height * 0.86f
            drawLine(
                color = onHero.copy(alpha = 0.20f),
                start = Offset(0f, horizonY),
                end = Offset(size.width, horizonY),
                strokeWidth = 1.dp.toPx(),
            )
            drawArc(
                color = onHero.copy(alpha = 0.10f),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(size.width * 0.06f, horizonY - size.width * 0.32f),
                size = Size(size.width * 0.88f, size.width * 0.64f),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_phase_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = onHero.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = actions.onShowPhaseInfo,
                    enabled = phase != null,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(LocalSkin.current.icons.info),
                        contentDescription = stringResource(R.string.home_phase_about),
                        tint = onHero.copy(alpha = if (phase != null) 0.9f else 0.35f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = uiState.cycleDay?.toString() ?: "—",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                fontSize = 92.sp,
                lineHeight = 96.sp,
                color = onHero,
            )
            Text(
                text = stringResource(R.string.home_cycle_day_label_short).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 2.sp,
                color = onHero.copy(alpha = 0.72f),
            )
            if (phase != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(phase.labelRes()),
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.titleLarge,
                    color = onHero,
                )
                Text(
                    text = stringResource(phase.personalityRes()),
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = onHero.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center,
                )
            }
            periodCountdownLabel(uiState)?.let { countdown ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = countdown,
                    style = MaterialTheme.typography.labelMedium,
                    color = onHero.copy(alpha = 0.86f),
                )
            }
        }
    }
}

/** Open quote line with a thin gradient rule instead of a card. */
@Composable
private fun AetherWarmMessage(phase: CyclePhase, uiState: HomeUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
                    ),
                ),
        )
        PhaseWarmMessage(
            phase = phase,
            hasCycles = uiState.hasCycles,
            lateCycleStatus = uiState.lateCycleStatus,
            modifier = Modifier.weight(1f),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                lineHeight = 26.sp,
            ),
        )
    }
}

/** Estimate and fertile window share one open row, split by a hairline. */
@Composable
private fun AetherForecastRow(uiState: HomeUiState, actions: HomeActions) {
    val locale = LocalConfiguration.current.locales[0]
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val estimate = uiState.estimateDate
        val estimateRange = uiState.highlights.estimatedPeriod
        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (estimateRange != null) {
                        Modifier.clickable { actions.onShowOnCalendar(estimateRange) }
                    } else {
                        Modifier
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.home_estimate_title).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (estimate != null) {
                Text(
                    text = estimate.formatForDisplay(locale),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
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
                )
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        )
        val fertile = uiState.fertileWindow
        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    uiState.highlights.fertileWindow?.let { range ->
                        Modifier.clickable { actions.onShowOnCalendar(range) }
                    } ?: Modifier,
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_fertile_window_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
            if (fertile != null) {
                FertileWindowDates(
                    start = fertile.start,
                    endInclusive = fertile.endInclusive,
                    modifier = Modifier.padding(top = 2.dp),
                )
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
}

@Composable
private fun AetherCycleHorizon(day: Int, uiState: HomeUiState, actions: HomeActions) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SkinSectionTitle(title = stringResource(R.string.home_cycle_horizon))
        Text(
            text = stringResource(R.string.home_cycle_day, day),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
