package com.paper.thaleia.ui.core

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleProgression
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.PregnancyProgress
import com.paper.thaleia.ui.formatShortForDisplay
import com.paper.thaleia.ui.home.HomeUiState
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.nextCyclePhaseWarmMessage
import com.paper.thaleia.ui.phaseColor
import com.paper.thaleia.ui.pregnancyPhaseColor
import com.paper.thaleia.ui.randomCyclePhaseWarmMessage
import com.paper.thaleia.ui.theme.LocalAppSkin
import com.paper.thaleia.ui.theme.LocalSkin
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private const val MESSAGE_ROTATION_MILLIS = 4 * 60 * 60 * 1000L

@Composable
fun rememberHomeGreeting(): String {
    val hour = remember { LocalTime.now().hour }
    return stringResource(
        when {
            hour < 12 -> R.string.home_greeting_morning
            hour < 18 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        },
    )
}

/** Short countdown to the next estimated period, or null when there is no usable estimate. */
@Composable
fun periodCountdownLabel(uiState: HomeUiState): String? {
    val today = uiState.todayDate ?: return null
    val estimate = uiState.estimateDate ?: return null
    val days = ChronoUnit.DAYS.between(today, estimate).toInt()
    return when {
        days > 1 -> stringResource(R.string.home_period_in_days, days)
        days in 0..1 -> stringResource(R.string.home_period_today)
        else -> null
    }
}

@Composable
fun PhaseWarmMessage(
    phase: CyclePhase,
    hasCycles: Boolean,
    lateCycleStatus: LateCycleStatus?,
    modifier: Modifier = Modifier,
    textStyle: TextStyle? = null,
) {
    if (lateCycleStatus == null && hasCycles) {
        var messageRes by rememberSaveable(phase) {
            mutableIntStateOf(randomCyclePhaseWarmMessage(phase))
        }
        LaunchedEffect(phase) {
            while (true) {
                delay(MESSAGE_ROTATION_MILLIS)
                messageRes = nextCyclePhaseWarmMessage(phase, messageRes)
            }
        }
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                text = stringResource(messageRes, LocalDate.now().year),
                style = textStyle ?: MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
            )
            IconButton(
                onClick = { messageRes = nextCyclePhaseWarmMessage(phase, messageRes) },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(LocalSkin.current.icons.refresh),
                    contentDescription = stringResource(R.string.home_phase_new_message),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    } else {
        Text(
            text = stringResource(R.string.home_phase_neutral_message),
            style = textStyle ?: MaterialTheme.typography.bodyMedium,
            modifier = modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun SkinCycleProgression(
    progression: CycleProgression,
    cycleDay: Int,
    averageCycleLengthDays: Int?,
    currentPhase: CyclePhase?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalAppSkin.current
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val startLabel = progression.startDate.formatShortForDisplay(locale)
    val endLabel = progression.endDate.formatShortForDisplay(locale)
    val average = averageCycleLengthDays ?: progression.days.size
    val description = if (currentPhase != null) {
        stringResource(
            R.string.home_progression_description,
            cycleDay,
            average,
            stringResource(currentPhase.labelRes()),
        )
    } else {
        stringResource(R.string.home_progression_description_no_phase, cycleDay, average)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (skin == AppSkin.BOTANICAL) 16.dp else 0.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(
                when (skin) {
                    AppSkin.AETHER -> 3.dp
                    AppSkin.BOTANICAL, AppSkin.ROSEWATER, AppSkin.SOLSTICE -> 2.dp
                    else -> 2.dp
                },
            ),
            verticalAlignment = Alignment.Bottom,
        ) {
            progression.days.forEach { day ->
                val color = phaseColor(day.phase)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(
                            when (skin) {
                                AppSkin.EDITORIAL -> if (day.isToday) 16.dp else 7.dp
                                AppSkin.BOTANICAL -> if (day.isToday) 18.dp else 12.dp
                                AppSkin.MINIMALIST -> if (day.isToday) 22.dp else 14.dp
                                AppSkin.ROSEWATER -> if (day.isToday) 24.dp else 16.dp
                                AppSkin.AETHER -> if (day.isToday) 20.dp else 12.dp
                                AppSkin.SOLSTICE -> if (day.isToday) 26.dp else 16.dp
                            },
                        )
                        .clip(
                            when (skin) {
                                AppSkin.EDITORIAL -> RoundedCornerShape(1.dp)
                                else -> RoundedCornerShape(50)
                            },
                        )
                        .background(if (day.isToday) MaterialTheme.colorScheme.onSurface else color)
                        .then(
                            if (skin == AppSkin.EDITORIAL && day.isToday) {
                                Modifier.border(1.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(1.dp))
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = startLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.home_progression_end_label, endLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (skin == AppSkin.MINIMALIST) {
            Text(
                text = stringResource(R.string.home_cycle_day, cycleDay),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
fun SkinCycleRing(
    cycleDay: Int?,
    averageCycleLengthDays: Int?,
    currentPhase: CyclePhase?,
    modifier: Modifier = Modifier,
) {
    val skin = LocalAppSkin.current
    val average = (averageCycleLengthDays ?: 28).coerceAtLeast(1)
    val day = cycleDay ?: 0
    val fraction = (day.toFloat() / average.toFloat()).coerceIn(0f, 1f)
    val progressColor = currentPhase?.let { phaseColor(it) } ?: MaterialTheme.colorScheme.surfaceVariant
    val ringPrimary = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(if (skin == AppSkin.BOTANICAL) 150.dp else 128.dp)) {
                val stroke = 12.dp.toPx()
                drawArc(
                    color = progressColor.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = ringPrimary,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (cycleDay != null) cycleDay.toString() else "—",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.home_cycle_day_label_short),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Ring that fills across the pregnancy, with the current week in the centre. */
@Composable
fun SkinPregnancyRing(
    progress: PregnancyProgress?,
    modifier: Modifier = Modifier,
) {
    val skin = LocalAppSkin.current
    val total = (progress?.totalDays ?: 1).coerceAtLeast(1)
    val elapsed = progress?.let {
        (it.totalDays - it.daysUntilDue).coerceIn(0L, it.totalDays.toLong())
    } ?: 0L
    val fraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val phaseColor = if (progress != null) {
        pregnancyPhaseColor(progress.phaseIndex)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val ringPrimary = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(if (skin == AppSkin.BOTANICAL) 150.dp else 128.dp)) {
                val stroke = 12.dp.toPx()
                drawArc(
                    color = phaseColor.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = ringPrimary,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = progress?.week?.toString() ?: "—",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.pregnancy_week_label_short),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
