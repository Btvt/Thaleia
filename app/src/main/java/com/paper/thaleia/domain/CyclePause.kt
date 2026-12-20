package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Calculates the average cycle length excluding any paused periods.
 * 
 * @param cycles The list of completed cycles
 * @param pauseStartDate The start date of the pause (if any)
 * @param pauseEndDate The end date of the pause (if any)  
 * @return The average cycle length in days, or null if insufficient data
 */
fun calculateAverageCycleLengthExcludingPause(
    cycles: List<Cycle>,
    pauseStartDate: LocalDate? = null,
    pauseEndDate: LocalDate? = null
): Int? {
    if (cycles.isEmpty()) return null
    
    // If there's no pause, just calculate normal average
    if (pauseStartDate == null || pauseEndDate == null) {
        return averageCycleLength(cycles)
    }
    
    // Filter out cycles that occurred during the pause period
    val cyclesExcludingPause = cycles.filter { cycle ->
        // A cycle is excluded if it overlaps with the pause period
        // Two intervals overlap if: start1 <= end2 AND start2 <= end1
        val cycleStartsBeforePauseEnd = cycle.startDate.isBefore(pauseEndDate) || cycle.startDate.isEqual(pauseEndDate)
        val pauseStartsBeforeCycleEnd = pauseStartDate.isBefore(cycle.endDate) || pauseStartDate.isEqual(cycle.endDate)
        
        // Include cycles that do NOT overlap with the pause
        cycleStartsBeforePauseEnd && pauseStartsBeforeCycleEnd
    }
    
    if (cyclesExcludingPause.isEmpty()) return null
    
    val totalDays = cyclesExcludingPause.sumOf { 
        val start = it.startDate
        val end = it.endDate
        ChronoUnit.DAYS.between(start, end).toInt() + 1 // +1 to include both start and end dates
    }
    
    return (totalDays / cyclesExcludingPause.size).coerceAtLeast(1)
}

/**
 * Calculates the average cycle length normally (without excluding pauses).
 */
fun calculateAverageCycleLength(cycles: List<Cycle>): Int? {
    if (cycles.isEmpty()) return null
    
    val totalDays = cycles.sumOf { 
        val start = it.startDate
        val end = it.endDate
        ChronoUnit.DAYS.between(start, end).toInt() + 1 // +1 to include both start and end dates
    }
    
    return (totalDays / cycles.size).coerceAtLeast(1)
}