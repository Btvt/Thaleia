package com.paper.thaleia.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.paper.thaleia.R
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel

@StringRes
fun LogCategory.labelRes(): Int = when (this) {
    LogCategory.FLOW -> R.string.log_category_flow
    LogCategory.MOOD -> R.string.log_category_mood
    LogCategory.SYMPTOMS -> R.string.log_category_symptoms
    LogCategory.DISCHARGE -> R.string.log_category_discharge
    LogCategory.DIGESTION -> R.string.log_category_digestion
    LogCategory.CONTRACEPTION -> R.string.log_category_contraception
    LogCategory.PAIN -> R.string.log_category_pain
    LogCategory.SLEEP -> R.string.log_category_sleep
    LogCategory.LIBIDO -> R.string.log_category_libido
    LogCategory.WEIGHT -> R.string.log_category_weight
}

@StringRes
fun LogLabel.labelRes(): Int = when (this) {
    LogLabel.BLOOD_CLOTS -> R.string.log_label_blood_clots
    LogLabel.CALM -> R.string.log_label_calm
    LogLabel.HAPPY -> R.string.log_label_happy
    LogLabel.ENERGETIC -> R.string.log_label_energetic
    LogLabel.CHEERFUL -> R.string.log_label_cheerful
    LogLabel.MOOD_CHANGES -> R.string.log_label_mood_changes
    LogLabel.IRRITABLE -> R.string.log_label_irritable
    LogLabel.SAD -> R.string.log_label_sad
    LogLabel.ANXIOUS -> R.string.log_label_anxious
    LogLabel.DEPRESSED -> R.string.log_label_depressed
    LogLabel.GUILT -> R.string.log_label_guilt
    LogLabel.OBSESSIVE_THOUGHTS -> R.string.log_label_obsessive_thoughts
    LogLabel.LOW_ENERGY -> R.string.log_label_low_energy
    LogLabel.LETHARGIC -> R.string.log_label_lethargic
    LogLabel.LOST -> R.string.log_label_lost
    LogLabel.SELF_CRITICAL -> R.string.log_label_self_critical
    LogLabel.ALL_GOOD -> R.string.log_label_all_good
    LogLabel.CRAMPS -> R.string.log_label_cramps
    LogLabel.BREAST_TENDERNESS -> R.string.log_label_breast_tenderness
    LogLabel.HEADACHE -> R.string.log_label_headache
    LogLabel.ACNE -> R.string.log_label_acne
    LogLabel.BACK_PAIN -> R.string.log_label_back_pain
    LogLabel.FATIGUE -> R.string.log_label_fatigue
    LogLabel.CRAVINGS -> R.string.log_label_cravings
    LogLabel.INSOMNIA -> R.string.log_label_insomnia
    LogLabel.ABDOMINAL_PAIN -> R.string.log_label_abdominal_pain
    LogLabel.VAGINAL_ITCHING -> R.string.log_label_vaginal_itching
    LogLabel.VAGINAL_DRYNESS -> R.string.log_label_vaginal_dryness
    LogLabel.DISCHARGE_NONE -> R.string.log_label_discharge_none
    LogLabel.DISCHARGE_CREAMY -> R.string.log_label_discharge_creamy
    LogLabel.DISCHARGE_WATERY -> R.string.log_label_discharge_watery
    LogLabel.DISCHARGE_STICKY -> R.string.log_label_discharge_sticky
    LogLabel.DISCHARGE_EGG_WHITE -> R.string.log_label_discharge_egg_white
    LogLabel.DISCHARGE_SPOTTING -> R.string.log_label_discharge_spotting
    LogLabel.DISCHARGE_UNUSUAL -> R.string.log_label_discharge_unusual
    LogLabel.DISCHARGE_WHITE_CLUMPY -> R.string.log_label_discharge_white_clumpy
    LogLabel.DISCHARGE_GREY -> R.string.log_label_discharge_grey
    LogLabel.NAUSEA -> R.string.log_label_nausea
    LogLabel.BLOATING -> R.string.log_label_bloating
    LogLabel.CONSTIPATION -> R.string.log_label_constipation
    LogLabel.DIARRHEA -> R.string.log_label_diarrhea
    LogLabel.PILL_ON_TIME -> R.string.log_label_pill_on_time
    LogLabel.PILL_LATE -> R.string.log_label_pill_late
    LogLabel.PAIN_1, LogLabel.SLEEP_1, LogLabel.LIBIDO_1 -> R.string.log_label_level_1
    LogLabel.PAIN_2, LogLabel.SLEEP_2, LogLabel.LIBIDO_2 -> R.string.log_label_level_2
    LogLabel.PAIN_3, LogLabel.SLEEP_3, LogLabel.LIBIDO_3 -> R.string.log_label_level_3
    LogLabel.PAIN_4, LogLabel.SLEEP_4, LogLabel.LIBIDO_4 -> R.string.log_label_level_4
    LogLabel.PAIN_5, LogLabel.SLEEP_5, LogLabel.LIBIDO_5 -> R.string.log_label_level_5
    LogLabel.PAIN_6, LogLabel.SLEEP_6, LogLabel.LIBIDO_6 -> R.string.log_label_level_6
    LogLabel.PAIN_7, LogLabel.SLEEP_7, LogLabel.LIBIDO_7 -> R.string.log_label_level_7
    LogLabel.PAIN_8, LogLabel.SLEEP_8, LogLabel.LIBIDO_8 -> R.string.log_label_level_8
    LogLabel.PAIN_9, LogLabel.SLEEP_9, LogLabel.LIBIDO_9 -> R.string.log_label_level_9
    LogLabel.PAIN_10, LogLabel.SLEEP_10, LogLabel.LIBIDO_10 -> R.string.log_label_level_10
    LogLabel.NIGHT_SWEATS -> R.string.log_label_night_sweats
    LogLabel.RESTLESS_SLEEP -> R.string.log_label_restless_sleep
}

@DrawableRes
fun LogLabel.iconRes(): Int = when (this) {
    LogLabel.BLOOD_CLOTS -> R.drawable.ic_label_blood_clots
    LogLabel.CALM -> R.drawable.ic_label_calm
    LogLabel.HAPPY -> R.drawable.ic_label_happy
    LogLabel.ENERGETIC -> R.drawable.ic_label_energetic
    LogLabel.CHEERFUL -> R.drawable.ic_label_cheerful
    LogLabel.MOOD_CHANGES -> R.drawable.ic_symptom_mood
    LogLabel.IRRITABLE -> R.drawable.ic_label_irritable
    LogLabel.SAD -> R.drawable.ic_label_sad
    LogLabel.ANXIOUS -> R.drawable.ic_label_anxious
    LogLabel.DEPRESSED -> R.drawable.ic_label_depressed
    LogLabel.GUILT -> R.drawable.ic_label_guilt
    LogLabel.OBSESSIVE_THOUGHTS -> R.drawable.ic_label_obsessive_thoughts
    LogLabel.LOW_ENERGY -> R.drawable.ic_label_low_energy
    LogLabel.LETHARGIC -> R.drawable.ic_label_lethargic
    LogLabel.LOST -> R.drawable.ic_label_lost
    LogLabel.SELF_CRITICAL -> R.drawable.ic_label_self_critical
    LogLabel.ALL_GOOD -> R.drawable.ic_label_all_good
    LogLabel.CRAMPS -> R.drawable.ic_symptom_cramps
    LogLabel.BREAST_TENDERNESS -> R.drawable.ic_label_breast_tenderness
    LogLabel.HEADACHE -> R.drawable.ic_symptom_headache
    LogLabel.ACNE -> R.drawable.ic_label_acne
    LogLabel.BACK_PAIN -> R.drawable.ic_symptom_back_pain
    LogLabel.FATIGUE -> R.drawable.ic_symptom_fatigue
    LogLabel.CRAVINGS -> R.drawable.ic_label_cravings
    LogLabel.INSOMNIA -> R.drawable.ic_label_insomnia
    LogLabel.ABDOMINAL_PAIN -> R.drawable.ic_label_abdominal_pain
    LogLabel.VAGINAL_ITCHING -> R.drawable.ic_label_vaginal_itching
    LogLabel.VAGINAL_DRYNESS -> R.drawable.ic_label_vaginal_dryness
    LogLabel.DISCHARGE_NONE -> R.drawable.ic_label_discharge_none
    LogLabel.DISCHARGE_CREAMY -> R.drawable.ic_label_discharge_creamy
    LogLabel.DISCHARGE_WATERY -> R.drawable.ic_label_discharge_watery
    LogLabel.DISCHARGE_STICKY -> R.drawable.ic_label_discharge_sticky
    LogLabel.DISCHARGE_EGG_WHITE -> R.drawable.ic_label_discharge_egg_white
    LogLabel.DISCHARGE_SPOTTING -> R.drawable.ic_label_discharge_spotting
    LogLabel.DISCHARGE_UNUSUAL -> R.drawable.ic_label_discharge_unusual
    LogLabel.DISCHARGE_WHITE_CLUMPY -> R.drawable.ic_label_discharge_white_clumpy
    LogLabel.DISCHARGE_GREY -> R.drawable.ic_label_discharge_grey
    LogLabel.NAUSEA -> R.drawable.ic_symptom_nausea
    LogLabel.BLOATING -> R.drawable.ic_symptom_bloating
    LogLabel.CONSTIPATION -> R.drawable.ic_label_constipation
    LogLabel.DIARRHEA -> R.drawable.ic_label_diarrhea
    LogLabel.PILL_ON_TIME -> R.drawable.ic_label_pill_on_time
    LogLabel.PILL_LATE -> R.drawable.ic_label_pill_late
    LogLabel.PAIN_1, LogLabel.PAIN_2, LogLabel.PAIN_3, LogLabel.PAIN_4, LogLabel.PAIN_5,
    LogLabel.PAIN_6, LogLabel.PAIN_7, LogLabel.PAIN_8, LogLabel.PAIN_9, LogLabel.PAIN_10,
    -> R.drawable.ic_symptom_cramps
    LogLabel.SLEEP_1, LogLabel.SLEEP_2, LogLabel.SLEEP_3, LogLabel.SLEEP_4, LogLabel.SLEEP_5,
    LogLabel.SLEEP_6, LogLabel.SLEEP_7, LogLabel.SLEEP_8, LogLabel.SLEEP_9, LogLabel.SLEEP_10,
    LogLabel.NIGHT_SWEATS, LogLabel.RESTLESS_SLEEP,
    -> R.drawable.ic_label_insomnia
    LogLabel.LIBIDO_1, LogLabel.LIBIDO_2, LogLabel.LIBIDO_3, LogLabel.LIBIDO_4, LogLabel.LIBIDO_5,
    LogLabel.LIBIDO_6, LogLabel.LIBIDO_7, LogLabel.LIBIDO_8, LogLabel.LIBIDO_9, LogLabel.LIBIDO_10,
    -> R.drawable.ic_label_happy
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
    labels = labels,
    flow = flowLevel ?: FlowLevel.NONE,
    note = note,
    weightKg = weightKg,
)
