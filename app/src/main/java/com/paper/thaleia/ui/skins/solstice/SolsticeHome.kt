package com.paper.thaleia.ui.skins.solstice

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.core.FertileWindowDates
import com.paper.thaleia.ui.core.HomeActions
import com.paper.thaleia.ui.core.PhaseWarmMessage
import com.paper.thaleia.ui.core.SkinActionButton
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
fun SolsticeHomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
) {
    val locale = LocalConfiguration.current.locales[0]
    SkinPageScaffold(
        title = rememberHomeGreeting(),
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
            verticalArrangement = Arrangement.spacedBy(18.dp),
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
                        SolsticeHero(uiState, actions)
                        uiState.currentPhase?.let { phase ->
                            SkinCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            ) {
                                PhaseWarmMessage(
                                    phase = phase,
                                    hasCycles = uiState.hasCycles,
                                    lateCycleStatus = uiState.lateCycleStatus,
                                )
                            }
                        }
                        SolsticeQuickCard(uiState, actions)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SkinCard(
                                modifier = Modifier.weight(1f),
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_estimate_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val estimate = uiState.estimateDate
                                if (estimate != null) {
                                    Text(
                                        text = estimate.formatForDisplay(locale),
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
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
                            SkinCard(
                                modifier = Modifier.weight(1f),
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_fertile_window_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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
                        if (uiState.todayDate != null) {
                            SolsticeQuickCard(uiState, actions)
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
private fun SolsticeHero(uiState: HomeUiState, actions: HomeActions) {
    val phase = uiState.currentPhase
    if (phase == null && uiState.cycleDay == null) return
    val dark = LocalDarkTheme.current
    val art = LocalSkin.current.art
    val heroColors = if (dark) {
        art.darkHero
    } else {
        listOf(art.lightHero.first(), art.lightHero.last(), art.accents[3])
    }
    val onHero = if (dark) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onPrimary
    val locale = LocalConfiguration.current.locales[0]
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
            val center = Offset(size.width * 0.5f, size.height * 0.74f)
            drawCircle(
                color = Color(0xFFFFE2B8).copy(alpha = 0.32f),
                radius = size.height * 0.34f,
                center = center,
            )
            drawCircle(
                color = Color(0xFFFFE2B8).copy(alpha = 0.20f),
                radius = size.height * 0.52f,
                center = center,
            )
            drawCircle(
                color = Color(0xFFFFF1DC).copy(alpha = 0.26f),
                radius = size.height * 0.70f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawLine(
                color = onHero.copy(alpha = 0.18f),
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 1.dp.toPx(),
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(onHero.copy(alpha = 0.75f)),
                    )
                    Text(
                        text = stringResource(phase?.labelRes() ?: R.string.home_cycle_horizon),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = onHero,
                    )
                }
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
            if (phase != null) {
                Text(
                    text = stringResource(phase.personalityRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = onHero.copy(alpha = 0.86f),
                )
            }
            Spacer(Modifier.height(34.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.cycleDay?.toString() ?: "—",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 68.sp,
                        lineHeight = 70.sp,
                        color = onHero,
                    )
                    Text(
                        text = stringResource(R.string.home_cycle_day_label_short).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = onHero.copy(alpha = 0.82f),
                    )
                    if (phase != null) {
                        Text(
                            text = stringResource(phase.labelRes()),
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            style = MaterialTheme.typography.titleMedium,
                            color = onHero,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    periodCountdownLabel(uiState)?.let { countdown ->
                        Text(
                            text = countdown,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = onHero,
                            textAlign = TextAlign.End,
                        )
                    }
                    uiState.estimateDate?.let { estimate ->
                        Text(
                            text = estimate.formatForDisplay(locale),
                            style = MaterialTheme.typography.labelMedium,
                            color = onHero.copy(alpha = 0.84f),
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SolsticeQuickCard(uiState: HomeUiState, actions: HomeActions) {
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
