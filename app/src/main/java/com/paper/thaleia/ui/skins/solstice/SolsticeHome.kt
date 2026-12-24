package com.paper.thaleia.ui.skins.solstice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.HorizontalDivider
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
import com.paper.thaleia.ui.core.HomeEstimateSupporting
import com.paper.thaleia.ui.core.PhaseWarmMessage
import com.paper.thaleia.ui.core.PregnancyHomeCard
import com.paper.thaleia.ui.core.PregnancyHomeActions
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
fun SolsticeHomeScreen(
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
            verticalArrangement = Arrangement.spacedBy(20.dp),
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
                            onOpenBaby = actions.onOpenBaby,
                            onShowInfo = actions.onShowPregnancyInfo,
                        )
                    } else if (uiState.hasCycles) {
                        SolsticeSunHero(uiState, actions)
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
                        SolsticeQuickRow(uiState, actions)
                        SolsticeTodayCard(uiState, actions)
                    }
                    if (uiState.hasCycles && !uiState.pregnancyActive) {
                        SolsticeForecastJournal(uiState, actions)
                        uiState.cycleDay?.let { day -> SolsticeRhythm(day, uiState, actions) }
                    }                }
            }
        }
    }
}

/** A round sun disc holds the cycle day, with no rectangular hero card. */
@Composable
private fun SolsticeSunHero(uiState: HomeUiState, actions: HomeActions) {
    val phase = uiState.currentPhase
    if (phase == null && uiState.cycleDay == null) return
    val dark = LocalDarkTheme.current
    val art = LocalSkin.current.art
    val sunColors = if (dark) {
        art.darkHero
    } else {
        listOf(art.lightHero.first(), art.lightHero.last(), art.accents[3])
    }
    val onSun = if (dark) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onPrimary
    val locale = LocalConfiguration.current.locales[0]
    val range = uiState.highlights.phase
    val ringColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f)
    val ringColorSoft = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.07f)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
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
                        .background(MaterialTheme.colorScheme.secondary),
                )
                Text(
                    text = stringResource(R.string.home_phase_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = actions.onShowPhaseInfo,
                enabled = phase != null,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    painter = painterResource(LocalSkin.current.icons.info),
                    contentDescription = stringResource(R.string.home_phase_about),
                    tint = MaterialTheme.colorScheme.onBackground.copy(
                        alpha = if (phase != null) 1f else 0.35f,
                    ),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(228.dp)
                .clip(CircleShape)
                .then(
                    if (range != null) {
                        Modifier.clickable { actions.onShowOnCalendar(range) }
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outer = size.minDimension / 2f
                drawCircle(color = ringColor, radius = outer, style = Stroke(width = 1.dp.toPx()))
                drawCircle(color = ringColorSoft, radius = outer - 9.dp.toPx(), style = Stroke(width = 1.dp.toPx()))
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = sunColors,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                    radius = outer - 22.dp.toPx(),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = uiState.cycleDay?.toString() ?: "—",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 68.sp,
                    lineHeight = 72.sp,
                    color = onSun,
                )
                Text(
                    text = stringResource(R.string.home_cycle_day_label_short).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp,
                    color = onSun.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (phase != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(phase.labelRes()),
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(phase.personalityRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Row(
            modifier = Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            periodCountdownLabel(uiState)?.let { countdown ->
                Text(
                    text = countdown,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            uiState.estimateDate?.let { estimate ->
                Text(
                    text = estimate.formatForDisplay(locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** Quick check-in sits directly on the page, not inside a card. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SolsticeQuickRow(uiState: HomeUiState, actions: HomeActions) {
    val visibleCategories = LocalCategoryOrder.current
    val quickLabels = listOf(
        LogLabel.CALM,
        LogLabel.ENERGETIC,
        LogLabel.CRAMPS,
        LogLabel.HEADACHE,
        LogLabel.FATIGUE,
    ).filter { it.category in visibleCategories }
    if (quickLabels.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
            )
            Text(
                text = stringResource(R.string.home_quick_checkin_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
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
}

@Composable
private fun SolsticeTodayCard(uiState: HomeUiState, actions: HomeActions) {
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

/** One warm journal card with two rows, split by a hairline. */
@Composable
private fun SolsticeForecastJournal(uiState: HomeUiState, actions: HomeActions) {
    val locale = LocalConfiguration.current.locales[0]
    SkinCard(modifier = Modifier.fillMaxWidth()) {
        val estimate = uiState.estimateDate
        val estimateRange = uiState.highlights.estimatedPeriod
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (estimateRange != null) {
                        Modifier.clickable { actions.onShowOnCalendar(estimateRange) }
                    } else {
                        Modifier
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                Text(
                    text = stringResource(R.string.home_estimate_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                periodCountdownLabel(uiState)?.let { countdown ->
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (estimate != null) {
                Text(
                    text = estimate.formatForDisplay(locale),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                HomeEstimateSupporting(uiState)
            } else {
                Text(
                    text = stringResource(R.string.home_estimate_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        val fertile = uiState.fertileWindow
        if (fertile != null) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            val range = uiState.highlights.fertileWindow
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                    Text(
                        text = stringResource(R.string.home_fertile_window_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                FertileWindowDates(fertile.start, fertile.endInclusive)
                uiState.fertileWindowReason?.let { reason ->
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PregnancyHomeActions(
                    onOpenPregnancy = actions.onOpenPregnancy,
                    onOpenJournal = actions.onOpenJournal,
                    onOpenBaby = actions.onOpenBaby,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SolsticeRhythm(day: Int, uiState: HomeUiState, actions: HomeActions) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
