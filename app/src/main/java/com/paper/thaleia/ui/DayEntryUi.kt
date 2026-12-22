package com.paper.thaleia.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.paper.thaleia.R
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom

@StringRes
fun Symptom.labelRes(): Int = when (this) {
    Symptom.CRAMPS -> R.string.symptom_cramps
    Symptom.HEADACHE -> R.string.symptom_headache
    Symptom.FATIGUE -> R.string.symptom_fatigue
    Symptom.MOOD_CHANGES -> R.string.symptom_mood_changes
    Symptom.BLOATING -> R.string.symptom_bloating
    Symptom.BACK_PAIN -> R.string.symptom_back_pain
    Symptom.NAUSEA -> R.string.symptom_nausea
}

@DrawableRes
fun Symptom.iconRes(): Int = when (this) {
    Symptom.CRAMPS -> R.drawable.ic_symptom_cramps
    Symptom.HEADACHE -> R.drawable.ic_symptom_headache
    Symptom.FATIGUE -> R.drawable.ic_symptom_fatigue
    Symptom.MOOD_CHANGES -> R.drawable.ic_symptom_mood
    Symptom.BLOATING -> R.drawable.ic_symptom_bloating
    Symptom.BACK_PAIN -> R.drawable.ic_symptom_back_pain
    Symptom.NAUSEA -> R.drawable.ic_symptom_nausea
}

@StringRes
fun FlowLevel.labelRes(): Int = when (this) {
    FlowLevel.NONE -> R.string.day_log_flow_none
    FlowLevel.LIGHT -> R.string.day_log_flow_light
    FlowLevel.MEDIUM -> R.string.day_log_flow_medium
    FlowLevel.HEAVY -> R.string.day_log_flow_heavy
}

@DrawableRes
fun FlowLevel.iconRes(): Int = when (this) {
    FlowLevel.NONE -> R.drawable.ic_flow_light
    FlowLevel.LIGHT -> R.drawable.ic_flow_light
    FlowLevel.MEDIUM -> R.drawable.ic_flow_medium
    FlowLevel.HEAVY -> R.drawable.ic_flow_heavy
}

fun DayEntry.toDayLog(): DayLog = DayLog(
    date = date,
    symptoms = symptoms,
    flow = flowLevel ?: FlowLevel.NONE,
    note = note,
)
