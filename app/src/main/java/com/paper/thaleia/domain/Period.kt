package com.paper.thaleia.domain

import java.time.LocalDate

data class Period(
    val start: LocalDate,
    val end: LocalDate,
    val length: Int
)

/**
 * Groups consecutive days into periods.
 * 
 * @param days Set of LocalDate representing days to group
 * @return List of Periods sorted by start date, where each period represents a sequence of consecutive days
 */
fun groupPeriodDays(days: Set<LocalDate>): List<Period> {
    if (days.isEmpty()) return emptyList()
    
    // Sort the days
    val sortedDays = days.sorted()
    
    val periods = mutableListOf<Period>()
    var start = sortedDays[0]
    var end = sortedDays[0]
    
    for (i in 1 until sortedDays.size) {
        val currentDay = sortedDays[i]
        // Check if current day is consecutive to the previous day
        if (currentDay == end.plusDays(1)) {
            // Extend the current period
            end = currentDay
        } else {
            // End the current period and start a new one
            periods.add(Period(start, end, (end.toEpochDay() - start.toEpochDay() + 1).toInt()))
            start = currentDay
            end = currentDay
        }
    }
    
    // Add the last period
    periods.add(Period(start, end, (end.toEpochDay() - start.toEpochDay() + 1).toInt()))
    
    return periods
}

/**
 * Returns the consecutive run of period days that contains [date], or null
 * when [date] is not a period day.
 */
fun periodContaining(days: Set<LocalDate>, date: LocalDate): Period? {
    if (date !in days) return null

    var start = date
    while (start.minusDays(1) in days) {
        start = start.minusDays(1)
    }
    var end = date
    while (end.plusDays(1) in days) {
        end = end.plusDays(1)
    }
    return Period(
        start = start,
        end = end,
        length = (end.toEpochDay() - start.toEpochDay() + 1).toInt(),
    )
}
