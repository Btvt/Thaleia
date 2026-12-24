package com.paper.thaleia.domain

/**
 * Fixed baby development framework based on gestational age.
 *
 * Gestational age counts completed weeks and days from the first day of the last menstrual
 * period (LMP), like [pregnancyProgress]. The same weeks are used in French "semaines
 * d'aménorrhée" (SA). Embryonic (fertilization) age is about 2 weeks less than gestational
 * age and is never mixed with it.
 *
 * Trimesters follow ACOG: first 0+0 to 13+6, second 14+0 to 27+6, third 28+0 onward.
 * Embryonic period: up to the end of gestational week 10 (about 8 weeks after fertilization).
 * Fetal period: from gestational week 11. Some lay sources switch earlier, around week 8 to 9.
 *
 * These stages are fixed by medical sources and are not editable by the user. The pregnancy
 * phases in "Pregnancy.kt" describe the mother's experience and stay user-editable.
 * When the due date changes (for example after a dating scan), the current week recalculates
 * and the stage follows automatically. A size difference on a scan is normal variation, not
 * a stage change.
 *
 * Sources:
 * - ACOG, "How Your Fetus Grows During Pregnancy" (FAQ156, January 2024, reviewed March 2026)
 * - NHS, week-by-week guide to pregnancy (weeks 4 to 41) and "Your baby's movements"
 * - WHO, antenatal care recommendation on imaging ultrasound before 24 weeks (2022)
 * - HAS and Ameli (French pregnancy follow-up and scan windows)
 * - Hadlock et al., Radiology 1991 (approximate fetal weight reference)
 *
 * Approximate size and weight must stay ranges, be labelled approximate and name the source.
 * Medical texts need a named official source, else mark them "TODO: verify".
 */

const val BABY_EMBRYONIC_PERIOD_END_WEEK = 10

const val BABY_STAGE_AFTER_DUE_DATE_ID = "after_due_date"

data class BabyDevelopmentStage(
    val id: String,
    /** First completed gestational week in the stage, inclusive. */
    val startWeek: Int,
    /** Last completed gestational week in the stage, inclusive. Null means open ended. */
    val endWeek: Int?,
)

/** Ordered, contiguous stages in completed gestational weeks from the LMP. */
val BABY_DEVELOPMENT_STAGES: List<BabyDevelopmentStage> = listOf(
    BabyDevelopmentStage("early", startWeek = 0, endWeek = 3),
    BabyDevelopmentStage("embryo", startWeek = 4, endWeek = 8),
    BabyDevelopmentStage("embryo_to_fetus", startWeek = 9, endWeek = 12),
    BabyDevelopmentStage("early_fetal", startWeek = 13, endWeek = 16),
    BabyDevelopmentStage("growth_and_movement", startWeek = 17, endWeek = 20),
    BabyDevelopmentStage("stronger_movements", startWeek = 21, endWeek = 24),
    BabyDevelopmentStage("lungs_and_senses", startWeek = 25, endWeek = 28),
    BabyDevelopmentStage("third_trimester_growth", startWeek = 29, endWeek = 32),
    BabyDevelopmentStage("getting_ready", startWeek = 33, endWeek = 36),
    BabyDevelopmentStage("term", startWeek = 37, endWeek = null),
)

/**
 * Stage id for a gestational week and due-date state.
 *
 * [isPastDueDate] is true when the due date is before today. It works for both a 40-week and
 * a 41-week term: the stages up to week 40 are the same, and the "after due date" stage
 * follows the user's own due date.
 */
fun babyDevelopmentStageId(week: Int, isPastDueDate: Boolean = false): String {
    if (isPastDueDate) return BABY_STAGE_AFTER_DUE_DATE_ID
    val safeWeek = week.coerceAtLeast(0)
    return BABY_DEVELOPMENT_STAGES
        .firstOrNull { stage ->
            safeWeek >= stage.startWeek && (stage.endWeek == null || safeWeek <= stage.endWeek)
        }
        ?.id
        ?: BABY_STAGE_AFTER_DUE_DATE_ID
}
