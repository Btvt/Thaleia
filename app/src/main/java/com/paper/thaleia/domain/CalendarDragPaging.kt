package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.YearMonth

/** Edge of the visible month grid that triggers a month transition while dragging. */
enum class CalendarDragEdge { NONE, PREVIOUS, NEXT }

const val CALENDAR_EDGE_DELAY_MILLIS = 600L

// The outer weekday column on each side of the grid counts as the edge zone.
private const val EDGE_FRACTION = 1f / 7f

/**
 * Returns which month edge the finger is in, based on its horizontal position.
 * Positions outside the grid are clamped so dragging past the edge still pages.
 */
fun calendarDragEdge(offsetX: Float, width: Float): CalendarDragEdge {
    if (width <= 0f) return CalendarDragEdge.NONE
    val x = offsetX.coerceIn(0f, width)
    return when {
        x <= width * EDGE_FRACTION -> CalendarDragEdge.PREVIOUS
        x >= width * (1f - EDGE_FRACTION) -> CalendarDragEdge.NEXT
        else -> CalendarDragEdge.NONE
    }
}

/** Builds the six-week grid for a month, padding with nulls before and after. */
fun calendarGridWeeks(month: YearMonth): List<List<LocalDate?>> {
    val filledWeeks = monthGridDates(month).chunked(7)
    return filledWeeks + List(6 - filledWeeks.size) { List<LocalDate?>(7) { null } }
}

/** Maps a position inside the grid to the date in that cell, if any. */
fun dateAtCalendarOffset(
    offsetX: Float,
    offsetY: Float,
    weeks: List<List<LocalDate?>>,
    width: Float,
    height: Float,
): LocalDate? {
    if (width <= 0f || height <= 0f) return null
    val col = (offsetX / width * 7).toInt().coerceIn(0, 6)
    val row = (offsetY / height * 6).toInt().coerceIn(0, 5)
    return weeks.getOrNull(row)?.getOrNull(col)
}

/**
 * Returns the selection focus after the visible month changes during a drag:
 * the first day when moving forward in time, the last day when moving back.
 */
fun focusDateInMonth(month: YearMonth, previousFocus: LocalDate): LocalDate =
    if (month > YearMonth.from(previousFocus)) {
        month.atDay(1)
    } else {
        month.atEndOfMonth()
    }
