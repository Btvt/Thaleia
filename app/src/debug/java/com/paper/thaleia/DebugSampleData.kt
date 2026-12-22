package com.paper.thaleia

import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import java.time.LocalDate
import kotlin.random.Random

/**
 * Debug-only sample data: a full 2026 year of logs with random but coherent cycles,
 * flows, symptoms and notes. It is loaded from the debug Settings option.
 */
object DebugSampleData {
    private const val SAMPLE_YEAR = 2026

    @JvmStatic
    fun sampleEntries(): List<DayEntry> = buildSampleEntries()

    private fun buildSampleEntries(): List<DayEntry> {
        val random = Random(SAMPLE_YEAR * 31 + 7)
        val yearStart = LocalDate.of(SAMPLE_YEAR, 1, 1)
        val yearEnd = LocalDate.of(SAMPLE_YEAR, 12, 31)
        val entries = linkedMapOf<LocalDate, MutableSampleEntry>()
        val notes = listOf(
            "Rough start. Resting with a hot water bottle.",
            "Low energy today, early night.",
            "Good energy today. Long walk outside.",
            "Cramps eased after lunch.",
            "Feeling a bit anxious, took it slow.",
            "Headache in the afternoon.",
            "Calm day, nothing special to report.",
            "Bloated and tired, wore comfy clothes.",
        )

        fun entryFor(date: LocalDate): MutableSampleEntry =
            entries.getOrPut(date) { MutableSampleEntry(date) }

        fun inYear(date: LocalDate): Boolean = !date.isBefore(yearStart) && !date.isAfter(yearEnd)

        fun addSymptom(date: LocalDate, symptom: Symptom) {
            if (inYear(date)) entryFor(date).symptoms += symptom
        }

        // Start a few days before January so the first cycle is already in progress.
        var cycleStart = yearStart.minusDays(random.nextInt(3, 12).toLong())
        while (!cycleStart.isAfter(yearEnd)) {
            val cycleLength = random.nextInt(25, 33)
            val periodLength = random.nextInt(4, 7)
            val heavyBias = random.nextInt(0, 3) // 0 = lighter periods, 2 = heavier periods

            // Period days: flow goes from heavier to lighter. Symptoms cluster on the first days.
            for (dayOffset in 0 until periodLength) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inYear(date)) continue
                val entry = entryFor(date)
                entry.isPeriodDay = true
                entry.flow = when (dayOffset) {
                    0 -> if (heavyBias == 2) FlowLevel.HEAVY else FlowLevel.MEDIUM
                    1 -> if (heavyBias >= 1) FlowLevel.HEAVY else FlowLevel.MEDIUM
                    2 -> when (heavyBias) {
                        2 -> FlowLevel.HEAVY
                        1 -> FlowLevel.MEDIUM
                        else -> FlowLevel.LIGHT
                    }
                    3 -> if (heavyBias == 2 && random.nextInt(100) < 40) FlowLevel.MEDIUM else FlowLevel.LIGHT
                    else -> FlowLevel.LIGHT
                }
                val jitter = random.nextInt(-20, 21)
                val crampsChance = (when (dayOffset) {
                    0 -> 85
                    1 -> 75
                    2 -> 45
                    3 -> 20
                    else -> 10
                } + jitter).coerceIn(0, 100)
                if (random.nextInt(100) < crampsChance) entry.symptoms += Symptom.CRAMPS
                if (dayOffset <= 3 && random.nextInt(100) < 20 + random.nextInt(0, 30)) {
                    entry.symptoms += Symptom.BACK_PAIN
                }
                if (dayOffset <= 3 && random.nextInt(100) < 15 + random.nextInt(0, 25)) {
                    entry.symptoms += Symptom.HEADACHE
                }
                if (dayOffset <= 2 && random.nextInt(100) < 5 + random.nextInt(0, 25)) {
                    entry.symptoms += Symptom.NAUSEA
                }
                if (dayOffset <= 3 && random.nextInt(100) < 20 + random.nextInt(0, 35)) {
                    entry.symptoms += Symptom.FATIGUE
                }
                if (random.nextInt(100) < 10) entry.symptoms += Symptom.BLOATING
                if (random.nextInt(100) < 12) entry.symptoms += Symptom.MOOD_CHANGES
            }

            // Premenstrual phase: bloating and mood changes in the last week.
            val premenstrualStart = (cycleLength - 7).coerceAtLeast(periodLength)
            for (dayOffset in premenstrualStart until cycleLength) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inYear(date)) continue
                val daysBeforePeriod = cycleLength - dayOffset
                if (daysBeforePeriod <= 4 && random.nextInt(100) < 50) {
                    entryFor(date).symptoms += Symptom.BLOATING
                }
                if (daysBeforePeriod <= 5 && random.nextInt(100) < 55) {
                    entryFor(date).symptoms += Symptom.MOOD_CHANGES
                }
                if (daysBeforePeriod <= 4 && random.nextInt(100) < 30) {
                    entryFor(date).symptoms += Symptom.FATIGUE
                }
                if (random.nextInt(100) < 15) entryFor(date).symptoms += Symptom.HEADACHE
                if (random.nextInt(100) < 15) entryFor(date).symptoms += Symptom.BACK_PAIN
            }

            // Mid-cycle: fewer symptoms.
            for (dayOffset in 10 until (cycleLength - 7).coerceAtLeast(10)) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inYear(date)) continue
                if (dayOffset in 12..16) {
                    if (random.nextInt(100) < 15) entryFor(date).symptoms += Symptom.HEADACHE
                    if (random.nextInt(100) < 12) entryFor(date).symptoms += Symptom.FATIGUE
                } else {
                    if (random.nextInt(100) < 6) entryFor(date).symptoms += Symptom.HEADACHE
                    if (random.nextInt(100) < 5) entryFor(date).symptoms += Symptom.BACK_PAIN
                }
            }

            // Scattered symptoms anywhere in the cycle, with a different bias for each cycle.
            val scatteredSymptoms = listOf(
                Symptom.HEADACHE,
                Symptom.FATIGUE,
                Symptom.BLOATING,
                Symptom.MOOD_CHANGES,
                Symptom.BACK_PAIN,
                Symptom.NAUSEA,
            )
            val cycleBias = scatteredSymptoms.associateWith { random.nextInt(0, 10) }
            for (dayOffset in 0 until cycleLength) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inYear(date)) continue
                scatteredSymptoms.forEach { symptom ->
                    val chance = 2 + cycleBias.getValue(symptom) + random.nextInt(0, 8)
                    if (random.nextInt(100) < chance) addSymptom(date, symptom)
                }
                if (random.nextInt(100) < 3) addSymptom(date, Symptom.CRAMPS)
            }

            cycleStart = cycleStart.plusDays(cycleLength.toLong())
        }

        // Notes on some logged days.
        entries.values.forEach { entry ->
            if (entry.note == null && random.nextInt(100) < 8) {
                entry.note = notes[random.nextInt(notes.size)]
            }
        }

        return entries.values
            .sortedBy { it.date }
            .map { entry ->
                DayEntry(
                    date = entry.date,
                    isPeriodDay = entry.isPeriodDay,
                    flowLevel = if (entry.isPeriodDay) entry.flow ?: FlowLevel.MEDIUM else null,
                    symptoms = entry.symptoms,
                    note = entry.note,
                )
            }
    }

    private data class MutableSampleEntry(
        val date: LocalDate,
        var isPeriodDay: Boolean = false,
        var flow: FlowLevel? = null,
        val symptoms: MutableSet<Symptom> = mutableSetOf(),
        var note: String? = null,
    )
}
