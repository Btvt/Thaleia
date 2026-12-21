package com.paper.thaleia.ui

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
fun phaseColor(phase: CyclePhase): Color = when (phase) {
    CyclePhase.MENSTRUAL -> MaterialTheme.colorScheme.primaryContainer
    CyclePhase.FOLLICULAR -> MaterialTheme.colorScheme.secondaryContainer
    CyclePhase.OVULATORY -> MaterialTheme.colorScheme.tertiaryContainer
    CyclePhase.LUTEAL -> MaterialTheme.colorScheme.surfaceVariant
}
