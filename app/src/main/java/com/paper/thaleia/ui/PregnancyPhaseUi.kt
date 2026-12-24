package com.paper.thaleia.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.pregnancyPhaseEndWeek
import com.paper.thaleia.domain.pregnancyPhaseStartWeek

fun pregnancyPhaseTrimester(index: Int): Int = when (index) {
    0, 1 -> 1
    2, 3 -> 2
    else -> 3
}

@StringRes
fun pregnancyTrimesterRes(trimester: Int): Int = when (trimester) {
    1 -> R.string.pregnancy_phase_first
    2 -> R.string.pregnancy_phase_second
    else -> R.string.pregnancy_phase_third
}

@StringRes
fun pregnancyPhaseTrimesterRes(index: Int): Int = pregnancyTrimesterRes(pregnancyPhaseTrimester(index))

@StringRes
fun pregnancyPhaseTitleRes(index: Int): Int = when (index) {
    0 -> R.string.pregnancy_phase_title_0
    1 -> R.string.pregnancy_phase_title_1
    2 -> R.string.pregnancy_phase_title_2
    3 -> R.string.pregnancy_phase_title_3
    4 -> R.string.pregnancy_phase_title_4
    5 -> R.string.pregnancy_phase_title_5
    6 -> R.string.pregnancy_phase_title_6
    else -> R.string.pregnancy_phase_title_7
}

@StringRes
fun pregnancyPhaseDescriptionRes(index: Int): Int = when (index) {
    0 -> R.string.pregnancy_phase_desc_0
    1 -> R.string.pregnancy_phase_desc_1
    2 -> R.string.pregnancy_phase_desc_2
    3 -> R.string.pregnancy_phase_desc_3
    4 -> R.string.pregnancy_phase_desc_4
    5 -> R.string.pregnancy_phase_desc_5
    6 -> R.string.pregnancy_phase_desc_6
    else -> R.string.pregnancy_phase_desc_7
}

@StringRes
fun pregnancyPhaseMessagesArrayRes(index: Int): Int = when (index) {
    0 -> R.array.pregnancy_messages_phase_0
    1 -> R.array.pregnancy_messages_phase_1
    2 -> R.array.pregnancy_messages_phase_2
    3 -> R.array.pregnancy_messages_phase_3
    4 -> R.array.pregnancy_messages_phase_4
    5 -> R.array.pregnancy_messages_phase_5
    6 -> R.array.pregnancy_messages_phase_6
    else -> R.array.pregnancy_messages_phase_7
}

@Composable
fun pregnancyPhaseColor(index: Int): Color = when (pregnancyPhaseTrimester(index)) {
    1 -> MaterialTheme.colorScheme.tertiaryContainer
    2 -> MaterialTheme.colorScheme.secondaryContainer
    else -> MaterialTheme.colorScheme.primaryContainer
}

/** Localized week range for a phase, based on the configured end weeks. */
@Composable
fun pregnancyPhaseWeeksLabel(index: Int, endWeeks: List<Int>): String {
    val start = pregnancyPhaseStartWeek(index, endWeeks) ?: return ""
    val end = pregnancyPhaseEndWeek(index, endWeeks)
    val startWeek = maxOf(1, start)
    return when {
        end == null -> stringResource(R.string.pregnancy_phase_weeks_from, startWeek)
        startWeek == end -> stringResource(R.string.pregnancy_phase_week_one, startWeek)
        else -> stringResource(R.string.pregnancy_phase_weeks_range, startWeek, end)
    }
}

/** Compact option label for the phase picker: trimester and week range. */
@Composable
fun pregnancyPhaseOptionLabel(index: Int, endWeeks: List<Int>): String {
    val phaseNumber = index + 1
    val start = pregnancyPhaseStartWeek(index, endWeeks) ?: return ""
    val end = pregnancyPhaseEndWeek(index, endWeeks)
    val startWeek = maxOf(1, start)
    return when {
        end == null -> stringResource(R.string.pregnancy_phase_option_from, phaseNumber, startWeek)
        startWeek == end -> stringResource(R.string.pregnancy_phase_option_one, phaseNumber, startWeek)
        else -> stringResource(R.string.pregnancy_phase_option_range, phaseNumber, startWeek, end)
    }
}

/** Title on its own centered line, then the week range and the description below. */
@Composable
fun PregnancyPhaseDescriptionText(
    phaseIndex: Int,
    endWeeks: List<Int>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(pregnancyPhaseTitleRes(phaseIndex)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = pregnancyPhaseWeeksLabel(phaseIndex, endWeeks),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(pregnancyPhaseDescriptionRes(phaseIndex)),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
