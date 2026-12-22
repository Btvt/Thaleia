package com.paper.thaleia.ui.skins.aether

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.ui.core.FertileWindowDates
import com.paper.thaleia.ui.core.HomeActions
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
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
                    if (uiState.hasCycles) {
                        AetherSkyHero(uiState, actions)
                        val phase = uiState.currentPhase
                        if (phase != null) {
                            SkinCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            ) {
                                PhaseWarmMessage(
                                    phase = phase,
                                    hasCycles = uiState.hasCycles,
                                    lateCycleStatus = uiState.lateCycleStatus,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val fertile = uiState.fertileWindow
                            if (fertile != null) {
                                val range = uiState.highlights.fertileWindow
                                SkinCard(
                                    modifier = Modifier.weight(1.15f),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
                                    onClick = range?.let { { actions.onShowOnCalendar(it) } },
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_fertile_window_title),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FertileWindowDates(fertile.start, fertile.endInclusive)
                                    uiState.fertileWindowReason?.let { reason ->
                                        Text(
                                            text = reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            SkinCard(
                                modifier = Modifier.weight(0.85f),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_estimate_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val estimate = uiState.estimateDate
                                if (estimate != null) {
                                    Text(
                                        text = estimate.formatForDisplay(locale),
                                        fontFamily = FontFamily.Serif,
                                        style = MaterialTheme.typography.titleMedium,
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
                    if (uiState.hasCycles) {
                        uiState.cycleDay?.let { day ->
                            SkinCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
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
}

@Composable
private fun AetherSkyHero(uiState: HomeUiState, actions: HomeActions) {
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
            .clip(RoundedCornerShape(32.dp))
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
            val sun = Offset(size.width * 0.78f, size.height * 0.34f)
            drawCircle(
                color = if (dark) Color(0xFFB8D9F0).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.42f),
                radius = size.width * 0.15f,
                center = sun,
            )
            drawCircle(
                color = onHero.copy(alpha = 0.07f),
                radius = size.width * 0.24f,
                center = sun,
            )
            val arcTopLeft = Offset(size.width * 0.16f, size.height * 0.54f)
            val arcSize = Size(size.width * 1.15f, size.height * 0.95f)
            drawArc(
                color = onHero.copy(alpha = 0.12f),
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawArc(
                color = onHero.copy(alpha = 0.07f),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(size.width * 0.03f, size.height * 0.66f),
                size = Size(size.width * 1.15f, size.height * 0.95f),
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(phase?.labelRes() ?: R.string.home_cycle_horizon),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.6.sp,
                    color = onHero.copy(alpha = 0.82f),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = actions.onShowPhaseInfo,
                    enabled = phase != null,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        painter = painterResource(LocalSkin.current.icons.info),
                        contentDescription = stringResource(R.string.home_phase_about),
                        tint = onHero.copy(alpha = if (phase != null) 1f else 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(46.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.cycleDay?.toString() ?: "—",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 76.sp,
                        lineHeight = 78.sp,
                        color = onHero,
                    )
                    Text(
                        text = stringResource(R.string.home_cycle_day_label_short).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = onHero.copy(alpha = 0.76f),
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (phase != null) {
                        Text(
                            text = stringResource(phase.personalityRes()),
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            style = MaterialTheme.typography.titleMedium,
                            color = onHero,
                            textAlign = TextAlign.End,
                        )
                    }
                    periodCountdownLabel(uiState)?.let { countdown ->
                        Text(
                            text = countdown,
                            style = MaterialTheme.typography.labelMedium,
                            color = onHero.copy(alpha = 0.82f),
                            textAlign = TextAlign.End,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
