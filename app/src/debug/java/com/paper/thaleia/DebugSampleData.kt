package com.paper.thaleia

import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Debug-only sample data: a full 2026 year of logs with random but coherent cycles,
 * flows, labels, weight and notes. It is loaded from the debug Settings option.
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

        fun addLabel(date: LocalDate, label: LogLabel) {
            if (inYear(date)) entryFor(date).labels += label
        }

        // Start a few days before January so the first cycle is already in progress.
        var cycleStart = yearStart.minusDays(random.nextInt(3, 12).toLong())
        while (!cycleStart.isAfter(yearEnd)) {
            val cycleLength = random.nextInt(25, 33)
            val periodLength = random.nextInt(4, 7)
            val heavyBias = random.nextInt(0, 3) // 0 = lighter periods, 2 = heavier periods

            // Period days: flow goes from heavier to lighter. Labels cluster on the first days.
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
                if (random.nextInt(100) < crampsChance) entry.labels += LogLabel.CRAMPS
                if (dayOffset <= 3 && random.nextInt(100) < 20 + random.nextInt(0, 30)) {
                    entry.labels += LogLabel.BACK_PAIN
                }
                if (dayOffset <= 3 && random.nextInt(100) < 15 + random.nextInt(0, 25)) {
                    entry.labels += LogLabel.HEADACHE
                }
                if (dayOffset <= 2 && random.nextInt(100) < 5 + random.nextInt(0, 25)) {
                    entry.labels += LogLabel.NAUSEA
                }
                if (dayOffset <= 3 && random.nextInt(100) < 20 + random.nextInt(0, 35)) {
                    entry.labels += LogLabel.FATIGUE
                }
                if (random.nextInt(100) < 10) entry.labels += LogLabel.BLOATING
                if (random.nextInt(100) < 12) entry.labels += LogLabel.MOOD_CHANGES
                if (random.nextInt(100) < 25) entry.labels += LogLabel.BLOOD_CLOTS
            }

            // Premenstrual phase: bloating and mood labels in the last week.
            val premenstrualStart = (cycleLength - 7).coerceAtLeast(periodLength)
            for (dayOffset in premenstrualStart until cycleLength) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inYear(date)) continue
                val daysBeforePeriod = cycleLength - dayOffset
                if (daysBeforePeriod <= 4 && random.nextInt(100) < 50) {
                    entryFor(date).labels += LogLabel.BLOATING
                }
                if (daysBeforePeriod <= 5 && random.nextInt(100) < 55) {
                    entryFor(date).labels += LogLabel.MOOD_CHANGES
                }
                if (daysBeforePeriod <= 4 && random.nextInt(100) < 30) {
                    entryFor(date).labels += LogLabel.FATIGUE
                }
                if (random.nextInt(100) < 15) entryFor(date).labels += LogLabel.HEADACHE
                if (random.nextInt(100) < 15) entryFor(date).labels += LogLabel.BACK_PAIN
            }

            // Mid-cycle: fewer labels.
            for (dayOffset in 10 until (cycleLength - 7).coerceAtLeast(10)) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inYear(date)) continue
                if (dayOffset in 12..16) {
                    if (random.nextInt(100) < 15) entryFor(date).labels += LogLabel.HEADACHE
                    if (random.nextInt(100) < 12) entryFor(date).labels += LogLabel.FATIGUE
                } else {
                    if (random.nextInt(100) < 6) entryFor(date).labels += LogLabel.HEADACHE
                    if (random.nextInt(100) < 5) entryFor(date).labels += LogLabel.BACK_PAIN
                }
            }

            // Scattered labels anywhere in the cycle, with a different bias for each cycle.
            val scatteredLabels = LogLabel.inCategory(LogCategory.SYMPTOMS)
                .filterNot { it == LogLabel.ALL_GOOD } +
                LogLabel.inCategory(LogCategory.DIGESTION)
            val cycleBias = scatteredLabels.associateWith { random.nextInt(0, 10) }
            for (dayOffset in 0 until cycleLength) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inYear(date)) continue
                scatteredLabels.forEach { label ->
                    val chance = 2 + cycleBias.getValue(label) + random.nextInt(0, 8)
                    if (random.nextInt(100) < chance) addLabel(date, label)
                }
                if (random.nextInt(100) < 3) addLabel(date, LogLabel.CRAMPS)
            }

            cycleStart = cycleStart.plusDays(cycleLength.toLong())
        }

        val moodLabels = LogLabel.inCategory(LogCategory.MOOD)
        val symptomLabels = LogLabel.inCategory(LogCategory.SYMPTOMS)
        val dischargeLabels = LogLabel.inCategory(LogCategory.DISCHARGE)
        val digestionLabels = LogLabel.inCategory(LogCategory.DIGESTION)

        // Mood, symptoms, discharge, digestion, contraception and weight for every day of the year.
        var weightKg = 58f + random.nextInt(0, 90) / 10f
        var day = yearStart
        while (!day.isAfter(yearEnd)) {
            val entry = entryFor(day)
            entry.addRandomLabels(
                random = random,
                moodLabels = moodLabels,
                symptomLabels = symptomLabels,
                dischargeLabels = dischargeLabels,
                digestionLabels = digestionLabels,
            )
            weightKg = (weightKg + random.nextInt(-4, 5) / 10f).coerceIn(48f, 78f)
            if (random.nextInt(100) < 55) {
                entry.weightKg = (weightKg * 10f).roundToInt() / 10f
            }
            day = day.plusDays(1)
        }

        // "All good" only on days without other symptom labels.
        entries.values.forEach { entry ->
            if (entry.labels.none { it.category == LogCategory.SYMPTOMS } &&
                random.nextInt(100) < 18
            ) {
                entry.labels += LogLabel.ALL_GOOD
            }
        }

        // Make sure every label appears on several days, including the rare ones.
        val allLabels = LogLabel.entries.toList()
        val yearDates = entries.keys.toList()
        allLabels.forEach { label ->
            val minimum = if (label == LogLabel.ALL_GOOD) 8 else 5
            var count = entries.values.count { label in it.labels }
            while (count < minimum) {
                val candidates = yearDates.filter { date ->
                    val entry = entries.getValue(date)
                    label !in entry.labels &&
                        (label != LogLabel.BLOOD_CLOTS || entry.isPeriodDay)
                }
                if (candidates.isEmpty()) break
                val target = entries.getValue(candidates[random.nextInt(candidates.size)])
                target.applyLabel(label)
                count += 1
            }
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
                    labels = entry.labels,
                    note = entry.note,
                    weightKg = entry.weightKg,
                )
            }
    }

    private fun MutableSampleEntry.addRandomLabels(
        random: Random,
        moodLabels: List<LogLabel>,
        symptomLabels: List<LogLabel>,
        dischargeLabels: List<LogLabel>,
        digestionLabels: List<LogLabel>,
    ) {
        val moodCount = when (random.nextInt(100)) {
            in 0 until 20 -> 0
            in 20 until 65 -> 1
            in 65 until 90 -> 2
            else -> 3
        }
        repeat(moodCount) { labels += moodLabels[random.nextInt(moodLabels.size)] }

        val symptomCount = when (random.nextInt(100)) {
            in 0 until 55 -> 0
            in 55 until 85 -> 1
            else -> 2
        }
        repeat(symptomCount) { applyLabel(symptomLabels[random.nextInt(symptomLabels.size)]) }

        val digestionCount = when (random.nextInt(100)) {
            in 0 until 60 -> 0
            in 60 until 90 -> 1
            else -> 2
        }
        repeat(digestionCount) { labels += digestionLabels[random.nextInt(digestionLabels.size)] }

        if (random.nextInt(100) < 60) {
            applyLabel(dischargeLabels[random.nextInt(dischargeLabels.size)])
        }
        if (random.nextInt(100) < 85) {
            val pill = if (random.nextInt(100) < 88) LogLabel.PILL_ON_TIME else LogLabel.PILL_LATE
            applyLabel(pill)
        }
    }

    /** Adds a label and keeps single-select groups and "All good" rules valid. */
    private fun MutableSampleEntry.applyLabel(label: LogLabel) {
        when {
            label.category == LogCategory.DISCHARGE ||
                label.category == LogCategory.CONTRACEPTION -> {
                labels.removeAll { it.category == label.category }
                labels += label
            }
            label == LogLabel.ALL_GOOD -> {
                labels.removeAll { it.category == LogCategory.SYMPTOMS }
                labels += label
            }
            label.category == LogCategory.SYMPTOMS -> {
                labels.remove(LogLabel.ALL_GOOD)
                labels += label
            }
            else -> labels += label
        }
    }

    private data class MutableSampleEntry(
        val date: LocalDate,
        var isPeriodDay: Boolean = false,
        var flow: FlowLevel? = null,
        val labels: MutableSet<LogLabel> = mutableSetOf(),
        var note: String? = null,
        var weightKg: Float? = null,
    )
}
