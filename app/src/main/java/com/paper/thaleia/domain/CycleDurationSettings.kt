package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val MIN_CUSTOM_CYCLE_LENGTH_DAYS = 15
const val MAX_CUSTOM_CYCLE_LENGTH_DAYS = 60
const val MIN_CUSTOM_PERIOD_DURATION_DAYS = 1
const val MAX_CUSTOM_PERIOD_DURATION_DAYS = 10
const val MIN_CUSTOM_PHASE_DAYS = 1
const val MAX_CUSTOM_PHASE_DAYS = 30

/**
 * Optional durations set by the user in Settings. A null value means
 * "let me guess": the app estimates that value from logged cycles.
 */
data class CycleDurationSettings(
    val cycleLengthDays: Int? = null,
    val periodDurationDays: Int? = null,
    val follicularPhaseDays: Int? = null,
    val ovulatoryPhaseDays: Int? = null,
    val lutealPhaseDays: Int? = null,
) {
    val hasCustomPhaseLengths: Boolean
        get() = periodDurationDays != null &&
            follicularPhaseDays != null &&
            ovulatoryPhaseDays != null &&
            lutealPhaseDays != null

    val hasCustomCycleLength: Boolean
        get() = cycleLengthDays != null || hasCustomPhaseLengths

    val hasAnyCustom: Boolean
        get() = cycleLengthDays != null ||
            periodDurationDays != null ||
            follicularPhaseDays != null ||
            ovulatoryPhaseDays != null ||
            lutealPhaseDays != null

    fun sanitized(): CycleDurationSettings = copy(
        cycleLengthDays = cycleLengthDays?.coerceIn(
            MIN_CUSTOM_CYCLE_LENGTH_DAYS,
            MAX_CUSTOM_CYCLE_LENGTH_DAYS,
        ),
        periodDurationDays = periodDurationDays?.coerceIn(
            MIN_CUSTOM_PERIOD_DURATION_DAYS,
            MAX_CUSTOM_PERIOD_DURATION_DAYS,
        ),
        follicularPhaseDays = follicularPhaseDays?.coerceIn(
            MIN_CUSTOM_PHASE_DAYS,
            MAX_CUSTOM_PHASE_DAYS,
        ),
        ovulatoryPhaseDays = ovulatoryPhaseDays?.coerceIn(
            MIN_CUSTOM_PHASE_DAYS,
            MAX_CUSTOM_PHASE_DAYS,
        ),
        lutealPhaseDays = lutealPhaseDays?.coerceIn(
            MIN_CUSTOM_PHASE_DAYS,
            MAX_CUSTOM_PHASE_DAYS,
        ),
    )

    internal fun customPhaseSum(): Int? {
        if (!hasCustomPhaseLengths) return null
        return listOfNotNull(
            periodDurationDays,
            follicularPhaseDays,
            ovulatoryPhaseDays,
            lutealPhaseDays,
        ).sum().coerceIn(MIN_CUSTOM_CYCLE_LENGTH_DAYS, MAX_CUSTOM_CYCLE_LENGTH_DAYS)
    }
}

fun effectiveCycleLength(
    cycles: List<Cycle>,
    settings: CycleDurationSettings = CycleDurationSettings(),
): Int? {
    val sanitized = settings.sanitized()
    sanitized.cycleLengthDays?.let { return it }
    sanitized.customPhaseSum()?.let { return it }
    return averageCycleLength(cycles)
}

fun effectivePeriodDuration(
    cycles: List<Cycle>,
    settings: CycleDurationSettings = CycleDurationSettings(),
): Int? = settings.sanitized().periodDurationDays ?: averagePeriodDuration(cycles)

class CyclePhaseRanges(
    val menstrual: IntRange,
    val follicular: IntRange,
    val ovulatory: IntRange,
    val luteal: IntRange,
) {
    fun phaseFor(cycleDay: Int): CyclePhase? = when {
        cycleDay in menstrual -> CyclePhase.MENSTRUAL
        cycleDay in follicular -> CyclePhase.FOLLICULAR
        cycleDay in ovulatory -> CyclePhase.OVULATORY
        cycleDay in luteal -> CyclePhase.LUTEAL
        else -> null
    }

    fun rangeFor(phase: CyclePhase): IntRange = when (phase) {
        CyclePhase.MENSTRUAL -> menstrual
        CyclePhase.FOLLICULAR -> follicular
        CyclePhase.OVULATORY -> ovulatory
        CyclePhase.LUTEAL -> luteal
    }
}

fun cyclePhaseRanges(
    cycleLengthDays: Int,
    periodDurationDays: Int,
    settings: CycleDurationSettings = CycleDurationSettings(),
): CyclePhaseRanges {
    val sanitized = settings.sanitized()
    val cycleLength = cycleLengthDays.coerceAtLeast(1)
    val periodLength = periodDurationDays.coerceIn(1, cycleLength)

    val defaultOvulatoryDay = (cycleLength + 1) / 2
    val defaultOvulatoryStart = maxOf(periodLength + 1, defaultOvulatoryDay - 1)
    val defaultOvulatoryEnd = minOf(cycleLength - 1, defaultOvulatoryDay + 1)
    val defaultOvulatoryLength = maxOf(0, defaultOvulatoryEnd - defaultOvulatoryStart + 1)
    val defaultFollicularLength = maxOf(0, defaultOvulatoryStart - periodLength - 1)

    val ovulatoryLength = sanitized.ovulatoryPhaseDays ?: defaultOvulatoryLength
    val follicularLength = sanitized.follicularPhaseDays ?: defaultFollicularLength

    val menstrualEnd = minOf(periodLength, cycleLength)
    val menstrual = 1..menstrualEnd

    val (follicular, ovulatory, luteal) = if (sanitized.lutealPhaseDays != null) {
        val lutealStart = maxOf(
            menstrualEnd + 1,
            cycleLength - sanitized.lutealPhaseDays + 1,
        ).coerceAtMost(cycleLength + 1)
        val lutealRange = if (lutealStart <= cycleLength) lutealStart..cycleLength else IntRange.EMPTY
        val ovulatoryEnd = minOf(lutealStart - 1, cycleLength)
        val ovulatoryStart = maxOf(menstrualEnd + 1, ovulatoryEnd - ovulatoryLength + 1)
        val ovulatoryRange = if (ovulatoryLength > 0 && ovulatoryStart <= ovulatoryEnd) {
            ovulatoryStart..ovulatoryEnd
        } else {
            IntRange.EMPTY
        }
        val follicularEnd = maxOf(menstrualEnd, ovulatoryStart - 1)
        val follicularRange = if (menstrualEnd + 1 <= follicularEnd) {
            (menstrualEnd + 1)..follicularEnd
        } else {
            IntRange.EMPTY
        }
        Triple(follicularRange, ovulatoryRange, lutealRange)
    } else {
        val follicularStart = menstrualEnd + 1
        val follicularEnd = minOf(cycleLength, menstrualEnd + follicularLength)
        val follicularRange = if (follicularStart <= follicularEnd) {
            follicularStart..follicularEnd
        } else {
            IntRange.EMPTY
        }
        val ovulatoryStart = (follicularEnd + 1).coerceAtMost(cycleLength + 1)
        val ovulatoryEnd = minOf(cycleLength, ovulatoryStart + ovulatoryLength - 1)
        val ovulatoryRange = if (ovulatoryLength > 0 && ovulatoryStart <= ovulatoryEnd) {
            ovulatoryStart..ovulatoryEnd
        } else {
            IntRange.EMPTY
        }
        val lutealStart = maxOf(menstrualEnd + 1, ovulatoryEnd + 1)
        val lutealRange = if (lutealStart <= cycleLength) lutealStart..cycleLength else IntRange.EMPTY
        Triple(follicularRange, ovulatoryRange, lutealRange)
    }

    return CyclePhaseRanges(
        menstrual = menstrual,
        follicular = follicular,
        ovulatory = ovulatory,
        luteal = luteal,
    )
}

fun cyclePhaseDayRangeForDate(
    cycles: List<Cycle>,
    averageCycleLengthDays: Int?,
    averagePeriodDurationDays: Int?,
    date: LocalDate,
    settings: CycleDurationSettings = CycleDurationSettings(),
): IntRange? {
    val sanitized = settings.sanitized()
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays ?: return null
    val periodLength = effectivePeriodDuration(cycles, sanitized) ?: averagePeriodDurationDays ?: return null
    val latestStart = cycles
        .map { it.startDate }
        .filter { !it.isAfter(date) }
        .maxOrNull()
        ?: return null
    val cycleDay = (ChronoUnit.DAYS.between(latestStart, date) + 1).toInt()
    val phase = cyclePhaseForCycleDay(cycleDay, cycleLength, periodLength, sanitized) ?: return null
    return cyclePhaseRanges(cycleLength, periodLength, sanitized)
        .rangeFor(phase)
        .takeIf { !it.isEmpty() }
}
