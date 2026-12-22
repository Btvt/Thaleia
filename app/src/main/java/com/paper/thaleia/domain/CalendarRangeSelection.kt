package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class CalendarDateRange(
    val startDate: LocalDate,
    val endDate: LocalDate,
) {
    init {
        require(!endDate.isBefore(startDate)) { "End date must not be before start date" }
    }

    val dayCount: Int
        get() = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1

    operator fun contains(date: LocalDate): Boolean =
        !date.isBefore(startDate) && !date.isAfter(endDate)

    fun toCycle(): Cycle = Cycle(startDate = startDate, endDate = endDate)
}

fun calendarDateRange(first: LocalDate, second: LocalDate): CalendarDateRange =
    if (first.isAfter(second)) {
        CalendarDateRange(second, first)
    } else {
        CalendarDateRange(first, second)
    }

/** Month to open when a range is highlighted from Home. */
fun calendarMonthForRange(range: CalendarDateRange): YearMonth =
    YearMonth.from(range.startDate)

data class CalendarRangeSelection(
    val anchorDate: LocalDate,
    val focusDate: LocalDate = anchorDate,
) {
    val range: CalendarDateRange
        get() = calendarDateRange(anchorDate, focusDate)

    val startDate: LocalDate
        get() = range.startDate

    val endDate: LocalDate
        get() = range.endDate

    val dayCount: Int
        get() = range.dayCount

    operator fun contains(date: LocalDate): Boolean = date in range

    fun withFocus(date: LocalDate): CalendarRangeSelection =
        copy(focusDate = date)
}

/** Pure selection state: selecting a day clears any Home highlight. */
data class CalendarSelectionState(
    val selectedDate: LocalDate? = null,
    val highlightRange: CalendarDateRange? = null,
) {
    fun select(date: LocalDate): CalendarSelectionState =
        copy(selectedDate = date, highlightRange = null)

    fun highlight(range: CalendarDateRange?): CalendarSelectionState =
        copy(selectedDate = null, highlightRange = range)

    fun clearSelection(): CalendarSelectionState = copy(selectedDate = null)

    fun leave(): CalendarSelectionState = CalendarSelectionState()
}
