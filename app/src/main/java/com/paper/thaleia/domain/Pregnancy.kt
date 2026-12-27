package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

const val PREGNANCY_TERM_WEEKS_FRANCE = 41
const val PREGNANCY_TERM_WEEKS_STANDARD = 40

const val PREGNANCY_PHASE_COUNT = 8
const val MAX_PREGNANCY_PHASE_END_WEEK = 45

val PREGNANCY_PHASE_IDS = listOf(
    "t1_debut",
    "t1_echo",
    "t2_repit",
    "t2_mouvements",
    "t3_installation",
    "t3_xxl",
    "terme",
    "apres_terme",
)

val DEFAULT_PREGNANCY_PHASE_END_WEEKS = listOf(10, 14, 21, 27, 32, 36, 41)

/** Keeps the 7 phase end weeks in order, so each phase starts after the previous one ends. */
fun sanitizePregnancyPhaseEndWeeks(endWeeks: List<Int>): List<Int> {
    val result = DEFAULT_PREGNANCY_PHASE_END_WEEKS.toMutableList()
    endWeeks.forEachIndexed { index, value ->
        if (index in result.indices) {
            val min = if (index == 0) 0 else result[index - 1] + 1
            result[index] = value.coerceIn(min, MAX_PREGNANCY_PHASE_END_WEEK)
        }
    }
    return result
}

fun pregnancyPhaseIndexForWeek(
    week: Int,
    endWeeks: List<Int> = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
): Int {
    val ends = sanitizePregnancyPhaseEndWeeks(endWeeks)
    ends.forEachIndexed { index, end ->
        if (week <= end) return index
    }
    return ends.size
}

fun pregnancyPhaseStartWeek(index: Int, endWeeks: List<Int>): Int? {
    val ends = sanitizePregnancyPhaseEndWeeks(endWeeks)
    return when {
        index in 0..0 -> 0
        index in 1..ends.size -> ends[index - 1] + 1
        else -> null
    }
}

fun pregnancyPhaseEndWeek(index: Int, endWeeks: List<Int>): Int? =
    sanitizePregnancyPhaseEndWeeks(endWeeks).getOrNull(index)

data class PregnancyState(
    val active: Boolean = false,
    val dueDate: LocalDate? = null,
    val startDate: LocalDate? = null,
    val termWeeks: Int = PREGNANCY_TERM_WEEKS_FRANCE,
    val startedOn: LocalDate? = null,
    val endedOn: LocalDate? = null,
    val previousPauseTracking: Boolean = false,
    val babyName: String = "",
    val autoAdvancePhase: Boolean = true,
    val manualPhaseIndex: Int = 0,
    /** Kept for backup compatibility. The app uses the fixed [DEFAULT_PREGNANCY_PHASE_END_WEEKS]. */
    val phaseEndWeeks: List<Int> = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
)

data class PregnancyProgress(
    val week: Int,
    val dayInWeek: Int,
    val daysUntilDue: Long,
    val totalDays: Int,
    val trimester: Int,
    val phaseIndex: Int = pregnancyPhaseIndexForWeek(week),
)

data class PregnancyLogEntry(
    val date: LocalDate,
    val symptoms: String = "",
    val weightKg: Float? = null,
    val note: String = "",
)

data class PregnancyAppointment(
    val id: Long,
    val title: String,
    val date: LocalDate,
    val time: LocalTime = LocalTime.of(9, 0),
    val reminder: Boolean = true,
)

fun pregnancyDueDateFromLmp(lmp: LocalDate, termWeeks: Int): LocalDate =
    lmp.plusDays(termWeeks.toLong() * 7L)

fun pregnancyLmpFromDueDate(dueDate: LocalDate, termWeeks: Int): LocalDate =
    dueDate.minusDays(termWeeks.toLong() * 7L)

fun PregnancyState.effectiveStartDate(): LocalDate? =
    startDate ?: dueDate?.let { pregnancyLmpFromDueDate(it, termWeeks) }

/** Days to mark as pregnancy days when the start moves earlier, including the old start. */
fun pregnancyStartFillDates(oldStart: LocalDate, newStart: LocalDate): List<LocalDate> {
    if (newStart >= oldStart) return emptyList()
    val dates = mutableListOf<LocalDate>()
    var day = newStart
    while (!day.isAfter(oldStart)) {
        dates.add(day)
        day = day.plusDays(1)
    }
    return dates
}

/** Days to unmark when the start moves later, up to the day before the new start. */
fun pregnancyStartClearDates(oldStart: LocalDate, newStart: LocalDate): List<LocalDate> {
    if (newStart <= oldStart) return emptyList()
    val dates = mutableListOf<LocalDate>()
    var day = oldStart
    while (day.isBefore(newStart)) {
        dates.add(day)
        day = day.plusDays(1)
    }
    return dates
}

/**
 * Last day to mark as pregnancy when a day is set as a pregnancy day.
 * It is today, capped at the due date when the pregnancy is already over.
 */
fun pregnancyFillEndDate(dueDate: LocalDate?, today: LocalDate): LocalDate =
    if (dueDate != null && dueDate.isBefore(today)) dueDate else today

/**
 * Days to mark as pregnancy days when [date] is set as a pregnancy day: from [date] up to the
 * fill end date. A day after the end marks only itself.
 */
fun pregnancyFillDates(
    date: LocalDate,
    dueDate: LocalDate?,
    today: LocalDate,
): List<LocalDate> {
    val end = pregnancyFillEndDate(dueDate, today)
    if (date.isAfter(end)) return listOf(date)
    val dates = mutableListOf<LocalDate>()
    var day = date
    while (!day.isAfter(end)) {
        dates.add(day)
        day = day.plusDays(1)
    }
    return dates
}

/** Trimester for a gestational week: first before week 14, second before week 28, else third. */
fun pregnancyTrimesterForWeek(week: Int): Int = when {
    week < 14 -> 1
    week < 28 -> 2
    else -> 3
}

fun pregnancyProgress(state: PregnancyState, today: LocalDate): PregnancyProgress? {
    val due = state.dueDate ?: return null
    val totalDays = state.termWeeks.coerceIn(PREGNANCY_TERM_WEEKS_STANDARD, PREGNANCY_TERM_WEEKS_FRANCE) * 7
    val daysUntilDue = ChronoUnit.DAYS.between(today, due)
    val elapsed = (totalDays - daysUntilDue).coerceAtLeast(0L)
    val week = (elapsed / 7L).toInt()
    val day = (elapsed % 7L).toInt()
    val trimester = pregnancyTrimesterForWeek(week)
    val phaseIndex = if (state.autoAdvancePhase) {
        pregnancyPhaseIndexForWeek(week)
    } else {
        state.manualPhaseIndex.coerceIn(0, PREGNANCY_PHASE_COUNT - 1)
    }
    return PregnancyProgress(
        week = week,
        dayInWeek = day,
        daysUntilDue = daysUntilDue,
        totalDays = totalDays,
        trimester = trimester,
        phaseIndex = phaseIndex,
    )
}
