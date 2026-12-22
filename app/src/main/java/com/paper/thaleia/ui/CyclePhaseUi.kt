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
import com.paper.thaleia.domain.CyclePhase

@StringRes
fun CyclePhase.labelRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual
    CyclePhase.FOLLICULAR -> R.string.phase_follicular
    CyclePhase.OVULATORY -> R.string.phase_ovulatory
    CyclePhase.LUTEAL -> R.string.phase_luteal
}

@StringRes
fun CyclePhase.codeRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_code_menstrual
    CyclePhase.FOLLICULAR -> R.string.phase_code_follicular
    CyclePhase.OVULATORY -> R.string.phase_code_ovulatory
    CyclePhase.LUTEAL -> R.string.phase_code_luteal
}

@StringRes
fun CyclePhase.descriptionRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_description
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_description
    CyclePhase.OVULATORY -> R.string.phase_ovulatory_description
    CyclePhase.LUTEAL -> R.string.phase_luteal_description
}

@StringRes
fun CyclePhase.personalityRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_personality_menstrual
    CyclePhase.FOLLICULAR -> R.string.phase_personality_follicular
    CyclePhase.OVULATORY -> R.string.phase_personality_ovulatory
    CyclePhase.LUTEAL -> R.string.phase_personality_luteal
}

@StringRes
fun CyclePhase.feelingsRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_feelings
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_feelings
    CyclePhase.OVULATORY -> R.string.phase_ovulatory_feelings
    CyclePhase.LUTEAL -> R.string.phase_luteal_feelings
}

@StringRes
fun CyclePhase.pregnancyRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_pregnancy
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_pregnancy
    CyclePhase.OVULATORY -> R.string.phase_ovulatory_pregnancy
    CyclePhase.LUTEAL -> R.string.phase_luteal_pregnancy
}

@StringRes
fun CyclePhase.tipsRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_tips
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_tips
    CyclePhase.OVULATORY -> R.string.phase_ovulatory_tips
    CyclePhase.LUTEAL -> R.string.phase_luteal_tips
}

@Composable
fun PhaseDescriptionText(
    @StringRes descriptionRes: Int,
    modifier: Modifier = Modifier,
) {
    val text = stringResource(descriptionRes)
    val separatorIndex = text.indexOf('·')
    if (separatorIndex <= 0) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier,
        )
        return
    }
    val mainSection = text.substring(0, separatorIndex).trim()
    val rest = text.substring(separatorIndex + 1).trim()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = mainSection,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = rest,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun phaseColor(phase: CyclePhase): Color = when (phase) {
    CyclePhase.MENSTRUAL -> MaterialTheme.colorScheme.primaryContainer
    CyclePhase.FOLLICULAR -> MaterialTheme.colorScheme.secondaryContainer
    CyclePhase.OVULATORY -> MaterialTheme.colorScheme.tertiaryContainer
    CyclePhase.LUTEAL -> MaterialTheme.colorScheme.surfaceVariant
}
