package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.sqrt

enum class CycleRegularity {
    REGULAR,
    SLIGHTLY_IRREGULAR,
    IRREGULAR,
    UNKNOWN,
}

data class CycleLengthEntry(
    val startDate: LocalDate,
    val lengthDays: Int,
)

data class MonthComparison(
    val month: YearMonth,
    val loggedDays: Int,
    val periodDays: Int,
    val cycleStarts: Int,
)

data class SymptomPhaseFrequency(
    val label: LogLabel,
    val phase: CyclePhase,
    val cyclesWithLabel: Int,
    val totalCycles: Int,
) {
    val percent: Int
        get() = if (totalCycles > 0) cyclesWithLabel * 100 / totalCycles else 0
}

data class PredictionRange(
    val earliest: LocalDate,
    val latest: LocalDate,
    val basedOnCycles: Int,
)

data class PregnancySummary(
    val active: Boolean = false,
    val startDate: LocalDate? = null,
    val dueDate: LocalDate? = null,
    val week: Int? = null,
    val dayInWeek: Int? = null,
    val trimester: Int? = null,
    val loggedDays: Int = 0,
    val weightCount: Int = 0,
    val firstWeightKg: Float? = null,
    val latestWeightKg: Float? = null,
    val minWeightKg: Float? = null,
    val maxWeightKg: Float? = null,
    val averageWeightKg: Float? = null,
    val appointmentCount: Int = 0,
)

data class AdvancedStatistics(
    val cycleLengths: List<CycleLengthEntry> = emptyList(),
    val averageCycleLengthDays: Int? = null,
    val shortestCycleDays: Int? = null,
    val longestCycleDays: Int? = null,
    val averagePeriodDurationDays: Int? = null,
    val regularity: CycleRegularity = CycleRegularity.UNKNOWN,
    val variabilityDays: Int? = null,
    val variabilityStdDev: Double? = null,
    val monthComparisons: List<MonthComparison> = emptyList(),
    val symptomPhaseFrequencies: List<SymptomPhaseFrequency> = emptyList(),
    val prediction: PredictionRange? = null,
    val predictionsEnabled: Boolean = true,
    val completeCycles: Int = 0,
    val pregnancy: PregnancySummary = PregnancySummary(),
)

private const val SYMPTOM_PHASE_MIN_CYCLES = 3
private const val SYMPTOM_PHASE_MIN_CYCLES_WITH_LABEL = 3
private const val MONTH_COMPARISON_COUNT = 6

fun computeAdvancedStatistics(
    cycles: List<Cycle>,
    entries: List<DayEntryValues>,
    settings: CycleDurationSettings,
    pregnancy: PregnancyState,
    pregnancyLogs: List<PregnancyLogEntry>,
    pregnancyAppointments: List<PregnancyAppointment>,
    today: LocalDate,
    predictionsEnabled: Boolean = true,
): AdvancedStatistics {
    val starts = cycles.map { it.startDate }.distinct().sorted()
    val lengthPairs = mutableListOf<Pair<LocalDate, Int>>()
    starts.zipWithNext { earlier, later ->
        val days = ChronoUnit.DAYS.between(earlier, later).toInt()
        if (days in MIN_CYCLE_LENGTH_DAYS..MAX_CYCLE_LENGTH_DAYS) {
            lengthPairs.add(earlier to days)
        }
    }
    val lengths = lengthPairs.map { it.second }
    val sanitized = settings.sanitized()

    val averageCycle = if (lengths.isEmpty()) {
        null
    } else {
        roundPositive(lengths.average())
    }
    val shortest = lengths.minOrNull()
    val longest = lengths.maxOrNull()
    val variability = if (shortest != null && longest != null) longest - shortest else null
    val stdDev = if (lengths.isEmpty()) {
        null
    } else {
        val mean = lengths.average()
        sqrt(lengths.sumOf { (it - mean) * (it - mean) } / lengths.size)
    }
    // Irregularity needs at least two complete cycle lengths. Missing data is not irregularity.
    val regularity = when {
        lengths.size < 2 || variability == null -> CycleRegularity.UNKNOWN
        variability <= 3 -> CycleRegularity.REGULAR
        variability <= MAX_CYCLE_VARIATION_DAYS -> CycleRegularity.SLIGHTLY_IRREGULAR
        else -> CycleRegularity.IRREGULAR
    }

    val periodDuration = averagePeriodDuration(cycles) ?: averagePeriodFromEntries(entries)
    val effectiveAvgCycle = averageCycle ?: effectiveCycleLength(cycles, sanitized)

    val entriesByDate = entries.associateBy { it.date }
    val months = (MONTH_COMPARISON_COUNT - 1 downTo 0).map { back ->
        YearMonth.from(today).minusMonths(back.toLong())
    }
    val monthComparisons = months.map { month ->
        val logged = entries.count { entry ->
            YearMonth.from(entry.date) == month &&
                (
                    entry.isPeriodDay || entry.isPregnancyDay || entry.labels.isNotEmpty() ||
                        entry.customLabels.isNotEmpty() || entry.weightKg != null ||
                        !entry.note.isNullOrBlank()
                    )
        }
        val periodDays = entries.count { it.isPeriodDay && YearMonth.from(it.date) == month }
        val cycleStarts = starts.count { YearMonth.from(it) == month }
        MonthComparison(month, logged, periodDays, cycleStarts)
    }

    val completeCycleStarts = lengthPairs.map { it.first }
    val symptomFrequencies = symptomPhaseFrequencies(
        cycles = cycles,
        entriesByDate = entriesByDate,
        completeCycleStarts = completeCycleStarts,
        averageCycleLength = effectiveAvgCycle,
        averagePeriodDuration = periodDuration,
        settings = sanitized,
    )

    val recent = recentCycleLengths(cycles)
    val prediction = if (predictionsEnabled && recent.isNotEmpty() && starts.isNotEmpty()) {
        val lastStart = starts.last()
        val minLength = recent.min()
        val maxLength = recent.max()
        val earliest = lastStart.plusDays(minLength.toLong())
        val latest = lastStart.plusDays(maxLength.toLong())
        if (earliest == latest) {
            PredictionRange(
                earliest = earliest.minusDays(1),
                latest = latest.plusDays(1),
                basedOnCycles = recent.size,
            )
        } else {
            PredictionRange(earliest, latest, recent.size)
        }
    } else {
        null
    }

    return AdvancedStatistics(
        cycleLengths = lengthPairs.map { CycleLengthEntry(it.first, it.second) },
        averageCycleLengthDays = averageCycle,
        shortestCycleDays = shortest,
        longestCycleDays = longest,
        averagePeriodDurationDays = periodDuration,
        regularity = regularity,
        variabilityDays = variability,
        variabilityStdDev = stdDev,
        monthComparisons = monthComparisons,
        symptomPhaseFrequencies = symptomFrequencies,
        prediction = prediction,
        predictionsEnabled = predictionsEnabled,
        completeCycles = completeCycleStarts.size,
        pregnancy = pregnancySummary(
            pregnancy = pregnancy,
            entries = entries,
            logs = pregnancyLogs,
            appointmentCount = pregnancyAppointments.size,
            today = today,
        ),
    )
}

private fun symptomPhaseFrequencies(
    cycles: List<Cycle>,
    entriesByDate: Map<LocalDate, DayEntryValues>,
    completeCycleStarts: List<LocalDate>,
    averageCycleLength: Int?,
    averagePeriodDuration: Int?,
    settings: CycleDurationSettings,
): List<SymptomPhaseFrequency> {
    if (completeCycleStarts.size < SYMPTOM_PHASE_MIN_CYCLES) return emptyList()
    val startIndex = cycles.map { it.startDate }.distinct().sorted()
    val nextStarts = startIndex.zipWithNext().toMap()
    val counts = mutableMapOf<Pair<LogLabel, CyclePhase>, Int>()
    completeCycleStarts.forEach { start ->
        val next = nextStarts[start] ?: return@forEach
        val seen = mutableSetOf<Pair<LogLabel, CyclePhase>>()
        var date = start
        while (date.isBefore(next)) {
            val entry = entriesByDate[date]
            if (entry != null && entry.labels.isNotEmpty()) {
                val phase = cyclePhaseForDate(
                    cycles = cycles,
                    averageCycleLengthDays = averageCycleLength,
                    averagePeriodDurationDays = averagePeriodDuration,
                    date = date,
                    settings = settings,
                )
                if (phase != null) {
                    entry.labels.forEach { label ->
                        if (label.category != LogCategory.FLOW && label.scaleValue == null) {
                            seen.add(label to phase)
                        }
                    }
                }
            }
            date = date.plusDays(1)
        }
        seen.forEach { counts[it] = (counts[it] ?: 0) + 1 }
    }
    val total = completeCycleStarts.size
    return counts.entries
        .filter { it.value >= SYMPTOM_PHASE_MIN_CYCLES_WITH_LABEL && it.value * 2 >= total }
        .sortedWith(
            compareByDescending<Map.Entry<Pair<LogLabel, CyclePhase>, Int>> { it.value }
                .thenBy { it.key.first.ordinal }
                .thenBy { it.key.second.ordinal },
        )
        .take(10)
        .map { SymptomPhaseFrequency(it.key.first, it.key.second, it.value, total) }
}

private fun averagePeriodFromEntries(entries: List<DayEntryValues>): Int? {
    val periods = groupPeriodDays(entries.filter { it.isPeriodDay }.map { it.date }.toSet())
    if (periods.isEmpty()) return null
    return roundPositive(periods.map { it.length }.average())
}

private fun pregnancySummary(
    pregnancy: PregnancyState,
    entries: List<DayEntryValues>,
    logs: List<PregnancyLogEntry>,
    appointmentCount: Int,
    today: LocalDate,
): PregnancySummary {
    if (!pregnancy.active) return PregnancySummary()
    val progress = pregnancyProgress(pregnancy, today)
    val start = pregnancy.effectiveStartDate()
    val due = pregnancy.dueDate ?: start?.let { pregnancyDueDateFromLmp(it, pregnancy.termWeeks) }
    val weights = logs.sortedBy { it.date }.mapNotNull { it.weightKg }
    return PregnancySummary(
        active = true,
        startDate = start,
        dueDate = due,
        week = progress?.week,
        dayInWeek = progress?.dayInWeek,
        trimester = progress?.trimester,
        loggedDays = entries.count { it.isPregnancyDay },
        weightCount = weights.size,
        firstWeightKg = weights.firstOrNull(),
        latestWeightKg = weights.lastOrNull(),
        minWeightKg = weights.minOrNull(),
        maxWeightKg = weights.maxOrNull(),
        averageWeightKg = weights.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
        appointmentCount = appointmentCount,
    )
}

private fun roundPositive(value: Double): Int = kotlin.math.floor(value + 0.5).toInt()
