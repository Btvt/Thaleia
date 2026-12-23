package com.paper.thaleia.domain

import java.time.LocalDate

/** One event in the chronological reproductive history. */
enum class ReproductiveEventType(val key: String) {
    PERIOD("period"),
    PREGNANCY("pregnancy"),
    PREGNANCY_LOSS("pregnancy_loss"),
    POSTPARTUM("postpartum"),
    BREASTFEEDING("breastfeeding"),
    HORMONAL_CONTRACEPTION("hormonal_contraception"),
    STOPPED_CONTRACEPTION("stopped_contraception"),
    PERIMENOPAUSE("perimenopause"),
    MENOPAUSE("menopause"),
    OTHER("other");

    companion object {
        fun fromKey(key: String?): ReproductiveEventType? =
            entries.firstOrNull { it.key == key }
    }
}

data class ReproductiveEvent(
    val id: Long,
    val type: ReproductiveEventType,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val note: String = "",
) {
    val isOngoing: Boolean
        get() = endDate == null
}

const val MAX_REPRODUCTIVE_EVENT_NOTE_LENGTH = 300

fun normalizeReproductiveEvents(events: List<ReproductiveEvent>): List<ReproductiveEvent> =
    events
        .filter { it.endDate == null || !it.endDate.isBefore(it.startDate) }
        .sortedWith(compareByDescending<ReproductiveEvent> { it.startDate }.thenByDescending { it.id })
