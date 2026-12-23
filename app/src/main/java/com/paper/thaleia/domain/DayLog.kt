package com.paper.thaleia.domain

import java.time.LocalDate
import kotlin.math.roundToInt

enum class LogCategory(val key: String) {
    FLOW("flow"),
    MOOD("mood"),
    SYMPTOMS("symptoms"),
    PAIN("pain"),
    SLEEP("sleep"),
    LIBIDO("libido"),
    DISCHARGE("discharge"),
    DIGESTION("digestion"),
    CONTRACEPTION("contraception"),
    WEIGHT("weight");

    companion object {
        private val byKey = entries.associateBy { it.key }

        fun fromKey(key: String?): LogCategory? = key?.trim()?.let(byKey::get)
    }
}

/**
 * Every toggleable label the user can log for a day.
 *
 * Keys are stored in the database and in exports, so they must stay stable.
 */
enum class LogLabel(val key: String, val category: LogCategory, val scaleValue: Int? = null) {
    BLOOD_CLOTS("blood_clots", LogCategory.FLOW),

    CALM("calm", LogCategory.MOOD),
    HAPPY("happy", LogCategory.MOOD),
    ENERGETIC("energetic", LogCategory.MOOD),
    CHEERFUL("cheerful", LogCategory.MOOD),
    MOOD_CHANGES("mood_changes", LogCategory.MOOD),
    IRRITABLE("irritable", LogCategory.MOOD),
    SAD("sad", LogCategory.MOOD),
    ANXIOUS("anxious", LogCategory.MOOD),
    DEPRESSED("depressed", LogCategory.MOOD),
    GUILT("guilt", LogCategory.MOOD),
    OBSESSIVE_THOUGHTS("obsessive_thoughts", LogCategory.MOOD),
    LOW_ENERGY("low_energy", LogCategory.MOOD),
    LETHARGIC("lethargic", LogCategory.MOOD),
    LOST("lost", LogCategory.MOOD),
    SELF_CRITICAL("self_critical", LogCategory.MOOD),

    ALL_GOOD("all_good", LogCategory.SYMPTOMS),
    CRAMPS("cramps", LogCategory.SYMPTOMS),
    BREAST_TENDERNESS("breast_tenderness", LogCategory.SYMPTOMS),
    HEADACHE("headache", LogCategory.SYMPTOMS),
    ACNE("acne", LogCategory.SYMPTOMS),
    BACK_PAIN("back_pain", LogCategory.SYMPTOMS),
    FATIGUE("fatigue", LogCategory.SYMPTOMS),
    CRAVINGS("cravings", LogCategory.SYMPTOMS),
    INSOMNIA("insomnia", LogCategory.SYMPTOMS),
    ABDOMINAL_PAIN("abdominal_pain", LogCategory.SYMPTOMS),
    VAGINAL_ITCHING("vaginal_itching", LogCategory.SYMPTOMS),
    VAGINAL_DRYNESS("vaginal_dryness", LogCategory.SYMPTOMS),

    DISCHARGE_NONE("discharge_none", LogCategory.DISCHARGE),
    DISCHARGE_CREAMY("discharge_creamy", LogCategory.DISCHARGE),
    DISCHARGE_WATERY("discharge_watery", LogCategory.DISCHARGE),
    DISCHARGE_STICKY("discharge_sticky", LogCategory.DISCHARGE),
    DISCHARGE_EGG_WHITE("discharge_egg_white", LogCategory.DISCHARGE),
    DISCHARGE_SPOTTING("discharge_spotting", LogCategory.DISCHARGE),
    DISCHARGE_UNUSUAL("discharge_unusual", LogCategory.DISCHARGE),
    DISCHARGE_WHITE_CLUMPY("discharge_white_clumpy", LogCategory.DISCHARGE),
    DISCHARGE_GREY("discharge_grey", LogCategory.DISCHARGE),

    NAUSEA("nausea", LogCategory.DIGESTION),
    BLOATING("bloating", LogCategory.DIGESTION),
    CONSTIPATION("constipation", LogCategory.DIGESTION),
    DIARRHEA("diarrhea", LogCategory.DIGESTION),

    PILL_ON_TIME("pill_on_time", LogCategory.CONTRACEPTION),
    PILL_LATE("pill_late", LogCategory.CONTRACEPTION),

    PAIN_1("pain_1", LogCategory.PAIN, 1),
    PAIN_2("pain_2", LogCategory.PAIN, 2),
    PAIN_3("pain_3", LogCategory.PAIN, 3),
    PAIN_4("pain_4", LogCategory.PAIN, 4),
    PAIN_5("pain_5", LogCategory.PAIN, 5),
    PAIN_6("pain_6", LogCategory.PAIN, 6),
    PAIN_7("pain_7", LogCategory.PAIN, 7),
    PAIN_8("pain_8", LogCategory.PAIN, 8),
    PAIN_9("pain_9", LogCategory.PAIN, 9),
    PAIN_10("pain_10", LogCategory.PAIN, 10),

    SLEEP_1("sleep_1", LogCategory.SLEEP, 1),
    SLEEP_2("sleep_2", LogCategory.SLEEP, 2),
    SLEEP_3("sleep_3", LogCategory.SLEEP, 3),
    SLEEP_4("sleep_4", LogCategory.SLEEP, 4),
    SLEEP_5("sleep_5", LogCategory.SLEEP, 5),
    SLEEP_6("sleep_6", LogCategory.SLEEP, 6),
    SLEEP_7("sleep_7", LogCategory.SLEEP, 7),
    SLEEP_8("sleep_8", LogCategory.SLEEP, 8),
    SLEEP_9("sleep_9", LogCategory.SLEEP, 9),
    SLEEP_10("sleep_10", LogCategory.SLEEP, 10),
    NIGHT_SWEATS("night_sweats", LogCategory.SLEEP),
    RESTLESS_SLEEP("restless_sleep", LogCategory.SLEEP),

    LIBIDO_1("libido_1", LogCategory.LIBIDO, 1),
    LIBIDO_2("libido_2", LogCategory.LIBIDO, 2),
    LIBIDO_3("libido_3", LogCategory.LIBIDO, 3),
    LIBIDO_4("libido_4", LogCategory.LIBIDO, 4),
    LIBIDO_5("libido_5", LogCategory.LIBIDO, 5),
    LIBIDO_6("libido_6", LogCategory.LIBIDO, 6),
    LIBIDO_7("libido_7", LogCategory.LIBIDO, 7),
    LIBIDO_8("libido_8", LogCategory.LIBIDO, 8),
    LIBIDO_9("libido_9", LogCategory.LIBIDO, 9),
    LIBIDO_10("libido_10", LogCategory.LIBIDO, 10);

    companion object {
        private val byKey = entries.associateBy { it.key }

        fun fromKey(key: String?): LogLabel? = key?.trim()?.let(byKey::get)

        fun inCategory(category: LogCategory): List<LogLabel> =
            entries.filter { it.category == category }
    }
}

private val SINGLE_SELECT_CATEGORIES = setOf(
    LogCategory.DISCHARGE,
    LogCategory.CONTRACEPTION,
)

/**
 * Adds or removes [label]. Single-select categories keep only one label.
 * "All good" clears the other symptom labels, and any symptom label clears "All good".
 */
fun toggleLogLabel(selected: Set<LogLabel>, label: LogLabel): Set<LogLabel> {
    if (label in selected) return selected - label
    val next = when {
        label.scaleValue != null ->
            selected.filterNot { it.category == label.category && it.scaleValue != null }
        label.category in SINGLE_SELECT_CATEGORIES ->
            selected.filterNot { it.category == label.category }
        label == LogLabel.ALL_GOOD ->
            selected.filterNot { it.category == LogCategory.SYMPTOMS }
        label.category == LogCategory.SYMPTOMS ->
            selected.filterNot { it == LogLabel.ALL_GOOD }
        else -> selected
    }
    return next.toSet() + label
}

enum class FlowLevel(val key: String) {
    NONE("none"),
    LIGHT("light"),
    MEDIUM("medium"),
    HEAVY("heavy");

    companion object {
        private val byKey = entries.associateBy { it.key }

        fun fromKey(key: String?): FlowLevel? = key?.trim()?.let(byKey::get)
    }
}

data class DayLog(
    val date: LocalDate,
    val labels: Set<LogLabel> = emptySet(),
    val flow: FlowLevel = FlowLevel.NONE,
    val note: String? = null,
    val weightKg: Float? = null,
)

const val MIN_WEIGHT_KG = 20f
const val MAX_WEIGHT_KG = 500f

fun normalizeWeightKg(value: Float?): Float? {
    if (value == null || value.isNaN() || value.isInfinite()) return null
    if (value < MIN_WEIGHT_KG || value > MAX_WEIGHT_KG) return null
    return (value * 10f).roundToInt() / 10f
}

fun parseWeightKg(text: String): Float? =
    normalizeWeightKg(text.trim().replace(',', '.').toFloatOrNull())
