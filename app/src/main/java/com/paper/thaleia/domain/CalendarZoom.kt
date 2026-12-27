package com.paper.thaleia.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters

/** Zoom level of the calendar view: one week, one month or one year. */
enum class CalendarZoom { WEEK, MONTH, YEAR }

/** Monday of the week that contains [date]. */
fun calendarWeekStart(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** The seven days of the week that starts on [weekStart], Monday first. */
fun calendarWeekDates(weekStart: LocalDate): List<LocalDate> =
    (0L..6L).map { weekStart.plusDays(it) }

/** ISO week number of [date], from 1 to 53. */
fun calendarWeekNumber(date: LocalDate): Int =
    date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

/** ISO week-based year of [date]. */
fun calendarWeekYear(date: LocalDate): Int =
    date.get(IsoFields.WEEK_BASED_YEAR)

/** Monday dates of every ISO week of [year], in order. */
fun calendarWeeksInYear(year: Int): List<LocalDate> {
    var monday = calendarWeekStart(LocalDate.of(year, 1, 4))
    val weeks = mutableListOf<LocalDate>()
    while (monday.get(IsoFields.WEEK_BASED_YEAR) == year) {
        weeks.add(monday)
        monday = monday.plusWeeks(1)
    }
    return weeks
}

/** The twelve months of [year], from January to December. */
fun calendarYearMonths(year: Int): List<YearMonth> =
    (1..12).map { YearMonth.of(year, it) }
