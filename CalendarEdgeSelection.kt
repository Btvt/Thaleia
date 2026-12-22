/**
 * Represents the result of edge detection in calendar selection.
 */
sealed class EdgeResult {
    object None : EdgeResult()
    object Previous : EdgeResult()
    object Next : EdgeResult()
}

import kotlin.math.min

/**
 * Determines if a finger position is at an edge that triggers auto-paging.
 *
 * @param x The x-coordinate of the finger position
 * @param y The y-coordinate of the finger position
 * @param bounds The calendar bounds (left, top, right, bottom)
 * @param daysInMonth Number of days in the current month
 * @param firstDayOfMonth The day of week for the first day of the month (0 = Sunday, 6 = Saturday)
 * @return EdgeResult indicating if position is at edge and what direction to go
 */
fun detectEdge(
    x: Float,
    y: Float,
    bounds: IntRect,
    daysInMonth: Int,
    firstDayOfMonth: Int
): EdgeResult {
    val (left, top, right, bottom) = bounds
    
    // Check if position is outside the calendar grid entirely
    if (x < left || x > right || y < top || y > bottom) {
        return EdgeResult.None
    }
    
    // Calculate cell dimensions based on 7 columns and 6 rows max
    val cellWidth = (right - left) / 7f
    val cellHeight = (bottom - top) / 6f
    
    // Calculate which cell the finger is in
    val col = ((x - left) / cellWidth).toInt()
    val row = ((y - top) / cellHeight).toInt()
    
    // Check if position is at the edges of the calendar grid
    if (col == 0) {
        return EdgeResult.Previous
    } else if (col == 6) {
        return EdgeResult.Next
    }
    
    // Check if position is in an empty cell before the first day or after the last day
    val firstDayIndex = firstDayOfMonth
    val lastDayIndex = firstDayIndex + daysInMonth - 1
    
    // In the first row, check if we're in an empty cell before the first day
    if (row == 0 && col < firstDayIndex) {
        return EdgeResult.Previous
    }
    
    // In the first row, check if we're in an empty cell after the last day
    if (row == 0 && col > lastDayIndex) {
        return EdgeResult.Next
    }
    
    // Check for empty cells in subsequent rows
    val daysInFirstWeek = minOf(7 - firstDayIndex, daysInMonth)
    val remainingDays = daysInMonth - daysInFirstWeek
    
    if (row > 0) {
        val rowStartDay = firstDayIndex + daysInFirstWeek + (row - 1) * 7
        val rowEndDay = rowStartDay + 6
        
        // Check if this is an empty cell in a later week
        if (col >= 0 && col <= 6 && (rowStartDay + col) > daysInMonth) {
            return EdgeResult.Next
        }
    }
    
    return EdgeResult.None
}

/**
 * Timer model for auto-paging during drag selection.
 * This is a simplified implementation that would be used in conjunction with 
 * actual Android timer mechanisms or other scheduling systems.
 */
class AutoPagingTimer {
    private var isRunning = false
    private var callback: (() -> Unit)? = null
    
    /**
     * Starts the auto-paging timer with specified delays.
     *
     * @param firstDelayMs Time in milliseconds before first page change (600ms)
     * @param repeatDelayMs Time between subsequent page changes (800ms)
     * @param onTick Callback to execute when timer ticks
     */
    fun start(firstDelayMs: Long = 600, repeatDelayMs: Long = 800, onTick: () -> Unit) {
        if (isRunning) return
        
        isRunning = true
        callback = onTick
        
        // This would be implemented with actual Android scheduling mechanisms
        // For unit testing purposes, we'll just simulate the behavior
    }
    
    /**
     * Stops the auto-paging timer.
     */
    fun stop() {
        isRunning = false
        callback = null
    }
}

/**
 * Simple rectangle class for bounds representation.
 */
data class IntRect(val left: Float, val top: Float, val right: Float, val bottom: Float)
