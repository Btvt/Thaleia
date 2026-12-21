package com.paper.thaleia.ui

import androidx.annotation.StringRes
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
