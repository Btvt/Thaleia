package com.paper.thaleia.ui.calendar

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Represents a date range for selection.
 */
data class DateRange(val start: LocalDate, val end: LocalDate)

/**
 * Represents the result of edge detection in calendar selection.
 */
sealed class EdgeResult {
    object None : EdgeResult()
    object Previous : EdgeResult()
    object Next : EdgeResult()
}

/**
 * Simple rectangle class for bounds representation.
 */
data class IntRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Calendar gesture handler for drag selection with auto-paging behavior.
 */
class CalendarGestureHandler(
    private val coroutineScope: CoroutineScope,
    private val onMonthChange: (LocalDate) -> Unit,
    private val onSelectionComplete: (DateRange) -> Unit,
    private val onDragCancelled: () -> Unit
) {
    
    private var dragAnchor: LocalDate? = null
    private var currentFingerPosition: LocalDate? = null
    private var autoPagingTimer: kotlinx.coroutines.Job? = null
    private var isDragging = false
    
    /**
     * Start a new drag operation.
     */
    fun startDrag(dateUnderFinger: LocalDate) {
        isDragging = true
        dragAnchor = dateUnderFinger
        currentFingerPosition = dateUnderFinger
        
        // Initialize the drag selection
        updateSelectionHighlight(dateUnderFinger)
    }
    
    /**
     * Move finger during drag operation.
     */
    fun moveFinger(dateUnderFinger: LocalDate) {
        currentFingerPosition = dateUnderFinger
        
        // Update highlight immediately
        updateSelectionHighlight(dateUnderFinger)
        
        // Check if we need to auto-paging
        checkAndStartAutoPaging(dateUnderFinger)
    }
    
    /**
     * End drag operation.
     */
    fun endDrag() {
        isDragging = false
        cancelAutoPaging()
        
        if (dragAnchor != null && currentFingerPosition != null) {
            // Show confirmation dialog with real dates
            val startDate = if (dragAnchor!! < currentFingerPosition!!) 
                dragAnchor!! else currentFingerPosition!!
            val endDate = if (dragAnchor!! > currentFingerPosition!!) 
                dragAnchor!! else currentFingerPosition!!
            
            onSelectionComplete(DateRange(startDate, endDate))
        } else {
            // No valid selection
            onDragCancelled()
        }
        
        // Reset state
        dragAnchor = null
        currentFingerPosition = null
    }
    
    /**
     * Check if auto-paging should start based on finger position.
     */
    private fun checkAndStartAutoPaging(dateUnderFinger: LocalDate) {
        // Determine if finger is at an edge or over empty cell
        val isAtEdge = isFingerAtMonthEdge(dateUnderFinger)
        
        if (isAtEdge) {
            startAutoPaging()
        } else {
            cancelAutoPaging()
        }
    }
    
    /**
     * Start auto-paging timer.
     */
    private fun startAutoPaging() {
        // Cancel any existing timer
        cancelAutoPaging()
        
        // Start new timer with 600ms delay and 800ms repeat
        autoPagingTimer = coroutineScope.launch {
            delay(600)
            
            while (isDragging && autoPagingTimer?.isActive == true) {
                // Page to next/previous month based on finger position
                // This would be determined by the actual edge detection logic
                val newMonth = LocalDate.now().plusMonths(1) // Placeholder - real implementation needed
                
                // Trigger month change
                onMonthChange(newMonth)
                
                delay(800)
            }
        }
    }
    
    /**
     * Cancel auto-paging timer.
     */
    private fun cancelAutoPaging() {
        autoPagingTimer?.cancel()
        autoPagingTimer = null
    }
    
    /**
     * Check if finger is at month edge using the CalendarEdgeSelection logic.
     * 
     * Note: This is a simplified version. In a real implementation, this would
     * integrate with actual touch coordinates and calendar bounds from the UI layer.
     */
    private fun isFingerAtMonthEdge(dateUnderFinger: LocalDate): Boolean {
        // This function should be implemented to use the actual edge detection logic
        // For now, it returns true to simulate that auto-paging would start
        // In a real implementation, this would:
        // 1. Convert dateUnderFinger to screen coordinates
        // 2. Use CalendarEdgeSelection.detectEdge() with actual bounds
        // 3. Return true when finger is at left/right edge of calendar grid
        
        return false // Placeholder - real implementation needed
    }
    
    /**
     * Update the selection highlight.
     */
    private fun updateSelectionHighlight(dateUnderFinger: LocalDate) {
        // In a real implementation, this would update the UI to show the highlighted range
        // from anchor to current finger position
    }
    
    /**
     * Handle configuration changes (like rotation) by cancelling drag.
     */
    fun cancelDragOnRotation() {
        if (isDragging) {
            isDragging = false
            cancelAutoPaging()
            onDragCancelled()
            dragAnchor = null
            currentFingerPosition = null
        }
    }
    
    /**
     * Get current drag anchor.
     */
    fun getDragAnchor(): LocalDate? = dragAnchor
    
    /**
     * Check if drag is currently active.
     */
    fun isDragging(): Boolean = isDragging
    
    // This method would be called from the UI layer with actual touch coordinates
    fun onFingerMove(x: Float, y: Float, bounds: IntRect, daysInMonth: Int, firstDayOfMonth: Int) {
        // In a real implementation, this would:
        // 1. Convert x,y to date using calendar layout information
        // 2. Call detectEdge() from CalendarEdgeSelection.kt
        // 3. Trigger auto-paging if needed
        
        val edgeResult = detectEdge(x, y, bounds, daysInMonth, firstDayOfMonth)
        
        when (edgeResult) {
            is EdgeResult.Previous -> {
                // Start paging to previous month
                startAutoPagingToPrevious()
            }
            is EdgeResult.Next -> {
                // Start paging to next month
                startAutoPagingToNext()
            }
            else -> {
                // Stop auto-paging if not at edge
                cancelAutoPaging()
            }
        }
    }
    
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
    private fun detectEdge(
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
        val daysInFirstWeek = kotlin.math.min(7 - firstDayIndex, daysInMonth)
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
     * Start auto-paging to previous month.
     */
    private fun startAutoPagingToPrevious() {
        // This would implement actual paging to previous month
        // For now, it's a placeholder that triggers the onMonthChange callback
        val newMonth = LocalDate.now().minusMonths(1)
        onMonthChange(newMonth)
        
        // Also start timer for continuous paging
        startAutoPaging()
    }
    
    /**
     * Start auto-paging to next month.
     */
    private fun startAutoPagingToNext() {
        // This would implement actual paging to next month  
        // For now, it's a placeholder that triggers the onMonthChange callback
        val newMonth = LocalDate.now().plusMonths(1)
        onMonthChange(newMonth)
        
        // Also start timer for continuous paging
        startAutoPaging()
    }
}

