package com.paper.thaleia.domain

import androidx.annotation.StringRes
import com.paper.thaleia.R
import java.time.LocalDate

/** Topic filter shown on the "Did You Know?" screen. */
enum class DidYouKnowTopic(@param:StringRes val labelRes: Int) {
    CYCLE(R.string.did_you_know_topic_cycle),
    OVULATION(R.string.did_you_know_topic_ovulation),
    PERIODS(R.string.did_you_know_topic_periods),
    PREGNANCY(R.string.did_you_know_topic_pregnancy),
    POSTPARTUM(R.string.did_you_know_topic_postpartum),
    HORMONES(R.string.did_you_know_topic_hormones),
    MYTHS(R.string.did_you_know_topic_myths),
    WELLNESS(R.string.did_you_know_topic_wellness),
}

/**
 * One bundled educational card. All text is local. The source URL is only
 * opened when the user taps it, and the source date is shown on the card.
 */
data class DidYouKnowCard(
    val id: String,
    val topic: DidYouKnowTopic,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
    val sourceName: String,
    val sourceUrl: String,
    val sourceDate: LocalDate?,
)

object DidYouKnowSources {
    const val NHS = "NHS"
    const val MEDLINE_PLUS = "MedlinePlus"
    const val AMELI = "Ameli"
    const val OASH = "Office on Women's Health"

    val allowedHosts: Set<String> = setOf(
        "www.nhs.uk",
        "medlineplus.gov",
        "www.ameli.fr",
        "womenshealth.gov",
    )
}

/** Static, offline content. Add or fix a card here and in the string resources. */
val didYouKnowCards: List<DidYouKnowCard> = listOf(
    DidYouKnowCard(
        id = "cycle_length",
        topic = DidYouKnowTopic.CYCLE,
        titleRes = R.string.did_you_know_cycle_length_title,
        bodyRes = R.string.did_you_know_cycle_length_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
        sourceDate = LocalDate.of(2026, 12, 4),
    ),
    DidYouKnowCard(
        id = "cycle_changes_age",
        topic = DidYouKnowTopic.CYCLE,
        titleRes = R.string.did_you_know_cycle_age_title,
        bodyRes = R.string.did_you_know_cycle_age_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
        sourceDate = LocalDate.of(2026, 12, 4),
    ),
    DidYouKnowCard(
        id = "ovulation_window",
        topic = DidYouKnowTopic.OVULATION,
        titleRes = R.string.did_you_know_ovulation_window_title,
        bodyRes = R.string.did_you_know_ovulation_window_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
        sourceDate = LocalDate.of(2026, 12, 4),
    ),
    DidYouKnowCard(
        id = "ovulation_signs",
        topic = DidYouKnowTopic.OVULATION,
        titleRes = R.string.did_you_know_ovulation_signs_title,
        bodyRes = R.string.did_you_know_ovulation_signs_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
        sourceDate = LocalDate.of(2026, 12, 4),
    ),
    DidYouKnowCard(
        id = "pms",
        topic = DidYouKnowTopic.HORMONES,
        titleRes = R.string.did_you_know_pms_title,
        bodyRes = R.string.did_you_know_pms_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/premenstrual-syndrome",
        sourceDate = LocalDate.of(2026, 12, 7),
    ),
    DidYouKnowCard(
        id = "pmdd",
        topic = DidYouKnowTopic.HORMONES,
        titleRes = R.string.did_you_know_pmdd_title,
        bodyRes = R.string.did_you_know_pmdd_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/premenstrual-syndrome/premenstrual-dysphoric-disorder-pmdd",
        sourceDate = LocalDate.of(2025, 9, 26),
    ),
    DidYouKnowCard(
        id = "period_pain",
        topic = DidYouKnowTopic.PERIODS,
        titleRes = R.string.did_you_know_period_pain_title,
        bodyRes = R.string.did_you_know_period_pain_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/period-problems",
        sourceDate = LocalDate.of(2026, 12, 7),
    ),
    DidYouKnowCard(
        id = "heavy_bleeding",
        topic = DidYouKnowTopic.PERIODS,
        titleRes = R.string.did_you_know_heavy_bleeding_title,
        bodyRes = R.string.did_you_know_heavy_bleeding_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
        sourceDate = LocalDate.of(2026, 12, 4),
    ),
    DidYouKnowCard(
        id = "irregular_periods",
        topic = DidYouKnowTopic.MYTHS,
        titleRes = R.string.did_you_know_irregular_title,
        bodyRes = R.string.did_you_know_irregular_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/period-problems",
        sourceDate = LocalDate.of(2026, 12, 7),
    ),
    DidYouKnowCard(
        id = "tampon_time",
        topic = DidYouKnowTopic.WELLNESS,
        titleRes = R.string.did_you_know_tampon_title,
        bodyRes = R.string.did_you_know_tampon_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle",
        sourceDate = LocalDate.of(2026, 12, 4),
    ),
    DidYouKnowCard(
        id = "cycle_energy",
        topic = DidYouKnowTopic.HORMONES,
        titleRes = R.string.did_you_know_energy_title,
        bodyRes = R.string.did_you_know_energy_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/your-menstrual-cycle-and-your-health",
        sourceDate = LocalDate.of(2026, 12, 3),
    ),
    DidYouKnowCard(
        id = "postpartum_periods",
        topic = DidYouKnowTopic.POSTPARTUM,
        titleRes = R.string.did_you_know_postpartum_title,
        bodyRes = R.string.did_you_know_postpartum_body,
        sourceName = DidYouKnowSources.OASH,
        sourceUrl = "https://womenshealth.gov/menstrual-cycle/period-problems",
        sourceDate = LocalDate.of(2026, 12, 7),
    ),
    DidYouKnowCard(
        id = "pregnancy_dating",
        topic = DidYouKnowTopic.PREGNANCY,
        titleRes = R.string.did_you_know_dating_title,
        bodyRes = R.string.did_you_know_dating_body,
        sourceName = DidYouKnowSources.MEDLINE_PLUS,
        sourceUrl = "https://medlineplus.gov/ency/article/002398.htm",
        sourceDate = LocalDate.of(2023, 8, 23),
    ),
    DidYouKnowCard(
        id = "fetal_senses",
        topic = DidYouKnowTopic.PREGNANCY,
        titleRes = R.string.did_you_know_fetal_senses_title,
        bodyRes = R.string.did_you_know_fetal_senses_body,
        sourceName = DidYouKnowSources.MEDLINE_PLUS,
        sourceUrl = "https://medlineplus.gov/ency/article/002398.htm",
        sourceDate = LocalDate.of(2023, 8, 23),
    ),
    DidYouKnowCard(
        id = "amniotic_fluid",
        topic = DidYouKnowTopic.PREGNANCY,
        titleRes = R.string.did_you_know_amniotic_title,
        bodyRes = R.string.did_you_know_amniotic_body,
        sourceName = DidYouKnowSources.AMELI,
        sourceUrl = "https://www.ameli.fr/assure/sante/devenir-parent/grossesse/grossesse-en-bonne-sante/grossesse/premiers-symptomes-grossesse",
        sourceDate = LocalDate.of(2026, 6, 2),
    ),
    DidYouKnowCard(
        id = "folic_acid",
        topic = DidYouKnowTopic.WELLNESS,
        titleRes = R.string.did_you_know_folic_title,
        bodyRes = R.string.did_you_know_folic_body,
        sourceName = DidYouKnowSources.NHS,
        sourceUrl = "https://www.nhs.uk/best-start-in-life/pregnancy/vitamins-and-supplements-in-pregnancy/",
        sourceDate = LocalDate.of(2023, 6, 13),
    ),
    DidYouKnowCard(
        id = "pregnancy_exercise",
        topic = DidYouKnowTopic.WELLNESS,
        titleRes = R.string.did_you_know_exercise_title,
        bodyRes = R.string.did_you_know_exercise_body,
        sourceName = DidYouKnowSources.NHS,
        sourceUrl = "https://www.nhs.uk/best-start-in-life/pregnancy/exercising-in-pregnancy/",
        sourceDate = LocalDate.of(2023, 8, 4),
    ),
)
