package com.paper.thaleia.domain

import java.time.LocalDate

enum class Symptom(val key: String) {
    CRAMPS("cramps"),
    HEADACHE("headache"),
    FATIGUE("fatigue"),
    MOOD_CHANGES("mood_changes"),
    BLOATING("bloating"),
    BACK_PAIN("back_pain"),
    NAUSEA("nausea");

    companion object {
        private val byKey = entries.associateBy { it.key }

        fun fromKey(key: String?): Symptom? = key?.trim()?.let(byKey::get)
    }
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
    val symptoms: Set<Symptom> = emptySet(),
    val flow: FlowLevel = FlowLevel.NONE,
    val note: String? = null,
)
