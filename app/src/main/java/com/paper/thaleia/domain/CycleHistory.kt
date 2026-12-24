package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One logged period shown in the calendar history screen. */
data class PeriodHistoryEntry(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val durationDays: Int,
    val cycleLengthDays: Int?,
)

/** One pregnancy (current or past event) shown in the calendar history screen. */
data class PregnancyHistoryEntry(
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val dueDate: LocalDate?,
    val isOngoing: Boolean,
    val durationDays: Int,
    val progressWeeks: Int?,
    val progressDaysInWeek: Int?,
)

/** Newest period first. The cycle length is the gap to the next period start. */
fun buildPeriodHistory(cycles: List<Cycle>): List<PeriodHistoryEntry> {
    val ascending = cycles
        .filter { it.endDate == null || !it.endDate.isBefore(it.startDate) }
        .sortedBy { it.startDate }
    return ascending.mapIndexed { index, cycle ->
        val end = cycle.endDate ?: cycle.startDate
        val nextStart = ascending.getOrNull(index + 1)?.startDate
        PeriodHistoryEntry(
            startDate = cycle.startDate,
            endDate = end,
            durationDays = (ChronoUnit.DAYS.between(cycle.startDate, end) + 1L).toInt().coerceAtLeast(1),
            cycleLengthDays = nextStart?.let {
                ChronoUnit.DAYS.between(cycle.startDate, it).toInt().takeIf { days -> days > 0 }
            },
        )
    }.reversed()
}

/**
 * Pregnancy entries from the current pregnancy state plus any pregnancy
 * events saved in the reproductive history. Newest start date first.
 */
fun buildPregnancyHistory(
    state: PregnancyState,
    events: List<ReproductiveEvent>,
    today: LocalDate,
): List<PregnancyHistoryEntry> {
    val entries = mutableListOf<PregnancyHistoryEntry>()
    val effectiveStart = state.effectiveStartDate()
    if (state.active && effectiveStart != null) {
        val end = state.endedOn
        val ongoing = end == null
        val elapsedEnd = end ?: if (today.isBefore(effectiveStart)) effectiveStart else today
        val progress = if (ongoing) pregnancyProgress(state, today) else null
        entries += PregnancyHistoryEntry(
            startDate = effectiveStart,
            endDate = end,
            dueDate = state.dueDate,
            isOngoing = ongoing,
            durationDays = ChronoUnit.DAYS.between(effectiveStart, elapsedEnd).toInt().coerceAtLeast(0),
            progressWeeks = progress?.week,
            progressDaysInWeek = progress?.dayInWeek,
        )
    }
    events
        .filter { it.type == ReproductiveEventType.PREGNANCY }
        .forEach { event ->
            val end = event.endDate
            entries += PregnancyHistoryEntry(
                startDate = event.startDate,
                endDate = end,
                dueDate = null,
                isOngoing = end == null,
                durationDays = ChronoUnit.DAYS
                    .between(event.startDate, end ?: today)
                    .toInt()
                    .coerceAtLeast(0),
                progressWeeks = null,
                progressDaysInWeek = null,
            )
        }
    return entries.sortedByDescending { it.startDate }
}

/** Calendar range to highlight when a period history entry is opened. */
fun PeriodHistoryEntry.toCalendarRange(): CalendarDateRange =
    CalendarDateRange(startDate, maxOf(startDate, endDate))

/** Calendar range to highlight when a pregnancy history entry is opened. */
fun PregnancyHistoryEntry.toCalendarRange(today: LocalDate = LocalDate.now()): CalendarDateRange {
    val end = endDate ?: dueDate ?: maxOf(startDate, today)
    return CalendarDateRange(startDate, maxOf(startDate, end))
}
