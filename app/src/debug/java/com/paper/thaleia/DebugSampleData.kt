package com.paper.thaleia

import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.CustomCategory
import com.paper.thaleia.domain.CustomLabel
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.DEFAULT_HIDDEN_BUILT_IN_LABELS
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.PregnancyAppointment
import com.paper.thaleia.domain.PregnancyLogEntry
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.ReproductiveEvent
import com.paper.thaleia.domain.ReproductiveEventType
import com.paper.thaleia.domain.pregnancyDueDateFromLmp
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Debug-only sample data: a full 2026 year of logs with random but coherent cycles,
 * flows, labels, custom labels, weight, notes, pregnancy mode, pregnancy logs and
 * appointments, and reproductive history.
 *
 * The pregnancy starts on 3 August 2026, so the sample also covers pregnancy days
 * and the end of periods for the year.
 */
object DebugSampleData {
    private const val SAMPLE_YEAR = 2026
    private const val SAMPLE_TERM_WEEKS = 41
    private val PREGNANCY_START = LocalDate.of(SAMPLE_YEAR, 8, 3)

    const val CUSTOM_CATEGORY_ID = "cc_sample_energy"
    const val CUSTOM_LABEL_ENERGY_HIGH = "cl_sample_energy_high"
    const val CUSTOM_LABEL_ENERGY_LOW = "cl_sample_energy_low"
    const val CUSTOM_LABEL_SLEEP_SHIFT = "cl_sample_sleep_shift"
    const val CUSTOM_LABEL_SUGAR_CRAVING = "cl_sample_sugar_craving"

    @JvmStatic
    fun sampleEntries(): List<DayEntry> = buildSampleEntries()

    @JvmStatic
    fun sampleCustomCatalog(): CustomLogCatalog = CustomLogCatalog(
        categories = listOf(CustomCategory(CUSTOM_CATEGORY_ID, "Energy")),
        labels = listOf(
            CustomLabel(CUSTOM_LABEL_ENERGY_HIGH, "High energy", CUSTOM_CATEGORY_ID),
            CustomLabel(CUSTOM_LABEL_ENERGY_LOW, "Low energy", CUSTOM_CATEGORY_ID),
            CustomLabel(CUSTOM_LABEL_SLEEP_SHIFT, "Night shift", LogCategory.SLEEP.key),
            CustomLabel(CUSTOM_LABEL_SUGAR_CRAVING, "Sugar craving", LogCategory.SYMPTOMS.key),
        ),
        hiddenBuiltInLabels = DEFAULT_HIDDEN_BUILT_IN_LABELS,
    )

    @JvmStatic
    fun samplePregnancyState(): PregnancyState = PregnancyState(
        active = true,
        dueDate = pregnancyDueDateFromLmp(PREGNANCY_START, SAMPLE_TERM_WEEKS),
        startDate = PREGNANCY_START,
        termWeeks = SAMPLE_TERM_WEEKS,
        startedOn = PREGNANCY_START,
        endedOn = null,
        previousPauseTracking = false,
        babyName = "Charlie",
        autoAdvancePhase = true,
        manualPhaseIndex = 0,
    )

    @JvmStatic
    fun samplePregnancyLogs(): List<PregnancyLogEntry> {
        val symptoms = listOf(
            "A little tired today.",
            "Good energy, short walk outside.",
            "Mild back ache in the evening.",
            "Nausea in the morning, better after lunch.",
            "Feeling calm and rested.",
            "Baby moved a lot this afternoon.",
        )
        val notes = listOf(
            "Resting more and drinking water.",
            "Bought a few baby clothes.",
            "Midwife said everything looks normal.",
            "Sleeping better with a pillow between the knees.",
            "Took a slow walk in the park.",
        )
        val logs = mutableListOf<PregnancyLogEntry>()
        var day = PREGNANCY_START
        var index = 0
        while (!day.isAfter(LocalDate.of(SAMPLE_YEAR, 12, 31))) {
            logs += PregnancyLogEntry(
                date = day,
                symptoms = symptoms[index % symptoms.size],
                weightKg = ((59.0f + index * 0.3f) * 10f).roundToInt() / 10f,
                note = notes[index % notes.size],
            )
            day = day.plusDays(14)
            index += 1
        }
        return logs
    }

    @JvmStatic
    fun samplePregnancyAppointments(): List<PregnancyAppointment> = listOf(
        PregnancyAppointment(
            id = 0L,
            title = "First ultrasound",
            date = LocalDate.of(2026, 9, 7),
            time = LocalTime.of(9, 30),
        ),
        PregnancyAppointment(
            id = 0L,
            title = "Blood test",
            date = LocalDate.of(2026, 9, 21),
            time = LocalTime.of(8, 30),
            reminder = false,
        ),
        PregnancyAppointment(
            id = 0L,
            title = "Midwife visit",
            date = LocalDate.of(2026, 10, 12),
            time = LocalTime.of(10, 0),
        ),
        PregnancyAppointment(
            id = 0L,
            title = "Anatomy scan",
            date = LocalDate.of(2026, 11, 9),
            time = LocalTime.of(11, 0),
        ),
        PregnancyAppointment(
            id = 0L,
            title = "Midwife visit",
            date = LocalDate.of(2026, 12, 7),
            time = LocalTime.of(10, 0),
        ),
        PregnancyAppointment(
            id = 0L,
            title = "Midwife visit",
            date = LocalDate.of(2027, 1, 11),
            time = LocalTime.of(10, 0),
        ),
        PregnancyAppointment(
            id = 0L,
            title = "Birth preparation",
            date = LocalDate.of(2027, 2, 8),
            time = LocalTime.of(14, 0),
        ),
    )

    @JvmStatic
    fun sampleReproductiveEvents(): List<ReproductiveEvent> = listOf(
        ReproductiveEvent(
            id = 0L,
            type = ReproductiveEventType.HORMONAL_CONTRACEPTION,
            startDate = LocalDate.of(2023, 1, 1),
            endDate = LocalDate.of(2023, 12, 31),
            note = "Daily pill",
        ),
        ReproductiveEvent(
            id = 0L,
            type = ReproductiveEventType.STOPPED_CONTRACEPTION,
            startDate = LocalDate.of(2024, 1, 1),
            note = "Stopped the pill",
        ),
        ReproductiveEvent(
            id = 0L,
            type = ReproductiveEventType.PREGNANCY,
            startDate = LocalDate.of(2024, 2, 1),
            endDate = LocalDate.of(2024, 10, 10),
            note = "First pregnancy",
        ),
        ReproductiveEvent(
            id = 0L,
            type = ReproductiveEventType.POSTPARTUM,
            startDate = LocalDate.of(2024, 10, 10),
            endDate = LocalDate.of(2024, 11, 10),
            note = "Postpartum recovery",
        ),
        ReproductiveEvent(
            id = 0L,
            type = ReproductiveEventType.BREASTFEEDING,
            startDate = LocalDate.of(2024, 10, 10),
            endDate = LocalDate.of(2025, 4, 30),
            note = "Breastfeeding",
        ),
        ReproductiveEvent(
            id = 0L,
            type = ReproductiveEventType.OTHER,
            startDate = LocalDate.of(2025, 5, 1),
            note = "Cycle returned after breastfeeding",
        ),
        ReproductiveEvent(
            id = 0L,
            type = ReproductiveEventType.PREGNANCY,
            startDate = PREGNANCY_START,
            note = "Second pregnancy",
        ),
    )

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

        fun inCycleRange(date: LocalDate): Boolean = inYear(date) && date.isBefore(PREGNANCY_START)

        fun addLabel(date: LocalDate, label: LogLabel) {
            if (inCycleRange(date)) entryFor(date).labels += label
        }

        // Start a few days before January so the first cycle is already in progress.
        var cycleStart = yearStart.minusDays(random.nextInt(3, 12).toLong())
        while (!cycleStart.isAfter(yearEnd) && cycleStart.isBefore(PREGNANCY_START)) {
            val cycleLength = random.nextInt(25, 33)
            val periodLength = random.nextInt(4, 7)
            val heavyBias = random.nextInt(0, 3) // 0 = lighter periods, 2 = heavier periods

            // Period days: flow goes from heavier to lighter. Labels cluster on the first days.
            for (dayOffset in 0 until periodLength) {
                val date = cycleStart.plusDays(dayOffset.toLong())
                if (!inCycleRange(date)) continue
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
                if (!inCycleRange(date)) continue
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
                if (!inCycleRange(date)) continue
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
                if (!inCycleRange(date)) continue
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
            if (!day.isBefore(PREGNANCY_START)) {
                entry.isPregnancyDay = true
            }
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

        // Pain, sleep and libido use a 1..10 scale: one level per category per day.
        val painLabels = LogLabel.inCategory(LogCategory.PAIN).sortedBy { it.scaleValue }
        val sleepLabels = LogLabel.inCategory(LogCategory.SLEEP).filter { it.scaleValue != null }
            .sortedBy { it.scaleValue }
        val libidoLabels = LogLabel.inCategory(LogCategory.LIBIDO).sortedBy { it.scaleValue }
        entries.values.forEach { entry ->
            // Pain is higher on period days and lighter during pregnancy.
            if (random.nextInt(100) < 70) {
                val level = when {
                    entry.isPeriodDay -> random.nextInt(4, 9)
                    entry.isPregnancyDay -> random.nextInt(1, 5)
                    else -> random.nextInt(1, 7)
                }
                entry.labels += painLabels[level - 1]
            }
            if (random.nextInt(100) < 60) {
                val level = if (entry.isPregnancyDay) {
                    random.nextInt(4, 9)
                } else {
                    random.nextInt(2, 10)
                }
                entry.labels += sleepLabels[level - 1]
            }
            if (random.nextInt(100) < 55) {
                val level = when {
                    entry.isPeriodDay -> random.nextInt(1, 5)
                    entry.isPregnancyDay -> random.nextInt(1, 7)
                    else -> random.nextInt(1, 10)
                }
                entry.labels += libidoLabels[level - 1]
            }
        }

        // "All good" only on days without other symptom labels.
        entries.values.forEach { entry ->
            if (entry.labels.none { it.category == LogCategory.SYMPTOMS } &&
                random.nextInt(100) < 18
            ) {
                entry.labels += LogLabel.ALL_GOOD
            }
        }

        // Make sure every label appears on several days, including the rare ones and each scale level.
        val allLabels = LogLabel.entries.toList()
        val yearDates = entries.keys.toList()
        allLabels.forEach { label ->
            val minimum = if (label == LogLabel.ALL_GOOD) 8 else 5
            var count = entries.values.count { label in it.labels }
            while (count < minimum) {
                val candidates = yearDates.filter { date ->
                    val entry = entries.getValue(date)
                    label !in entry.labels &&
                        (label != LogLabel.BLOOD_CLOTS || entry.isPeriodDay) &&
                        (label.scaleValue == null ||
                            entry.labels.none { it.category == label.category && it.scaleValue != null })
                }
                if (candidates.isEmpty()) break
                val target = entries.getValue(candidates[random.nextInt(candidates.size)])
                target.applyLabel(label)
                count += 1
            }
        }

        // Custom labels from the sample catalog appear on some days.
        entries.values.forEach { entry ->
            val dayOfYear = entry.date.dayOfYear
            if (dayOfYear % 5 == 0) {
                entry.customLabels += if ((dayOfYear / 5) % 2 == 0) {
                    CUSTOM_LABEL_ENERGY_HIGH
                } else {
                    CUSTOM_LABEL_ENERGY_LOW
                }
            }
            if (dayOfYear % 7 == 0) entry.customLabels += CUSTOM_LABEL_SLEEP_SHIFT
            if (dayOfYear % 11 == 0) entry.customLabels += CUSTOM_LABEL_SUGAR_CRAVING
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
                    isPregnancyDay = entry.isPregnancyDay,
                    flowLevel = if (entry.isPeriodDay) entry.flow ?: FlowLevel.MEDIUM else null,
                    labels = entry.labels,
                    note = entry.note,
                    weightKg = entry.weightKg,
                    customLabels = entry.customLabels,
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
            label.scaleValue != null -> {
                labels.removeAll { it.category == label.category && it.scaleValue != null }
                labels += label
            }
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
        var isPregnancyDay: Boolean = false,
        var flow: FlowLevel? = null,
        val labels: MutableSet<LogLabel> = mutableSetOf(),
        var note: String? = null,
        var weightKg: Float? = null,
        val customLabels: MutableSet<String> = mutableSetOf(),
    )
}
