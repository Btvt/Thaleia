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
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle
    CyclePhase.LUTEAL -> R.string.phase_luteal
}

@StringRes
fun CyclePhase.codeRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_code_menstrual
    CyclePhase.FOLLICULAR -> R.string.phase_code_follicular
    CyclePhase.MID_CYCLE -> R.string.phase_code_mid_cycle
    CyclePhase.LUTEAL -> R.string.phase_code_luteal
}

@StringRes
fun CyclePhase.descriptionRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_description
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_description
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_description
    CyclePhase.LUTEAL -> R.string.phase_luteal_description
}

@StringRes
fun CyclePhase.feelingsRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_feelings
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_feelings
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_feelings
    CyclePhase.LUTEAL -> R.string.phase_luteal_feelings
}

@StringRes
fun CyclePhase.pregnancyRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_pregnancy
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_pregnancy
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_pregnancy
    CyclePhase.LUTEAL -> R.string.phase_luteal_pregnancy
}

@StringRes
fun CyclePhase.tipsRes(): Int = when (this) {
    CyclePhase.MENSTRUAL -> R.string.phase_menstrual_tips
    CyclePhase.FOLLICULAR -> R.string.phase_follicular_tips
    CyclePhase.MID_CYCLE -> R.string.phase_mid_cycle_tips
    CyclePhase.LUTEAL -> R.string.phase_luteal_tips
}

@Composable
fun phaseColor(phase: CyclePhase): Color = when (phase) {
    CyclePhase.MENSTRUAL -> MaterialTheme.colorScheme.primaryContainer
    CyclePhase.FOLLICULAR -> MaterialTheme.colorScheme.secondaryContainer
    CyclePhase.MID_CYCLE -> MaterialTheme.colorScheme.tertiaryContainer
    CyclePhase.LUTEAL -> MaterialTheme.colorScheme.surfaceVariant
}
