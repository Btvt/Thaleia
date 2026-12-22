/**
 * Represents a date in the calendar.
 */
data class CalendarDate(
    val year: Int,
    val month: Int, // 1-12
    val day: Int // 1-31
) {
    companion object {
        fun fromEpochDays(epochDays: Long): CalendarDate {
            // Simplified date calculation - in a real implementation this would use proper date math
            return CalendarDate(2025, 1, 1) // placeholder
        }
    }
}

/**
 * Represents the result of drag selection.
 */
data class DragSelection(
    val anchor: CalendarDate?,
    val highlightedRange: ClosedRange<CalendarDate>?
)

/**
 * Calendar ViewModel for handling drag selection across months.
 */
class CalendarViewModel {
    private var dragAnchor: CalendarDate? = null
    
    /**
     * Sets the drag anchor point.
     *
     * @param date The date to set as anchor
     */
    fun setDragAnchor(date: CalendarDate) {
        dragAnchor = date
    }
    
    /**
     * Computes the highlighted range between anchor and current finger position.
     *
     * @param currentDate The current date under finger
     * @return DragSelection with anchor and highlighted range
     */
    fun computeDragSelection(currentDate: CalendarDate): DragSelection {
        if (dragAnchor == null) {
            return DragSelection(null, null)
        }
        
        val anchor = dragAnchor!!
        
        // Determine the start and end dates for the range
        val startDate = if (isBefore(anchor, currentDate)) anchor else currentDate
        val endDate = if (isBefore(anchor, currentDate)) currentDate else anchor
        
        return DragSelection(anchor, startDate..endDate)
    }
    
    /**
     * Cancels the current drag selection.
     */
    fun cancelDrag() {
        dragAnchor = null
    }
    
    /**
     * Checks if one date is before another.
     *
     * @param date1 First date
     * @param date2 Second date
     * @return true if date1 is before date2
     */
    private fun isBefore(date1: CalendarDate, date2: CalendarDate): Boolean {
        return when {
            date1.year < date2.year -> true
            date1.year > date2.year -> false
            date1.month < date2.month -> true
            date1.month > date2.month -> false
            date1.day < date2.day -> true
            else -> false // Same date
        }
    }
    
    /**
     * Gets the current drag anchor.
     *
     * @return The current anchor date or null if none set
     */
    fun getDragAnchor(): CalendarDate? = dragAnchor
}

/**
 * Test class for drag selection functionality.
 */
class CalendarDragSelectionTest {
    
    @Test
    fun testForwardIntoNextMonth() {
        val viewModel = CalendarViewModel()
        val anchor = CalendarDate(2025, 1, 28) // End of January
        val currentDate = CalendarDate(2025, 2, 3) // Beginning of February
        
        viewModel.setDragAnchor(anchor)
        val result = viewModel.computeDragSelection(currentDate)
        
        assertNotNull(result.anchor)
        assertNotNull(result.highlightedRange)
        
        assertEquals(anchor, result.anchor)
        assertEquals(anchor, result.highlightedRange!!.start)
        assertEquals(currentDate, result.highlightedRange!!.endInclusive)
    }
    
    @Test
    fun testBackwardIntoPreviousMonth() {
        val viewModel = CalendarViewModel()
        val anchor = CalendarDate(2025, 2, 3) // Beginning of February
        val currentDate = CalendarDate(2025, 1, 28) // End of January
        
        viewModel.setDragAnchor(anchor)
        val result = viewModel.computeDragSelection(currentDate)
        
        assertNotNull(result.anchor)
        assertNotNull(result.highlightedRange)
        
        assertEquals(anchor, result.anchor)
        assertEquals(currentDate, result.highlightedRange!!.start)
        assertEquals(anchor, result.highlightedRange!!.endInclusive)
    }
    
    @Test
    fun testAcrossYearBoundary() {
        val viewModel = CalendarViewModel()
        val anchor = CalendarDate(2024, 12, 25) // End of December
        val currentDate = CalendarDate(2025, 1, 5) // Beginning of January
        
        viewModel.setDragAnchor(anchor)
        val result = viewModel.computeDragSelection(currentDate)
        
        assertNotNull(result.anchor)
        assertNotNull(result.highlightedRange)
        
        assertEquals(anchor, result.anchor)
        assertEquals(currentDate, result.highlightedRange!!.start)
        assertEquals(anchor, result.highlightedRange!!.endInclusive)
    }
    
    @Test
    fun testSameDay() {
        val viewModel = CalendarViewModel()
        val anchor = CalendarDate(2025, 1, 15)
        
        viewModel.setDragAnchor(anchor)
        val result = viewModel.computeDragSelection(anchor)
        
        assertNotNull(result.anchor)
        assertNotNull(result.highlightedRange)
        
        assertEquals(anchor, result.anchor)
        assertEquals(anchor, result.highlightedRange!!.start)
        assertEquals(anchor, result.highlightedRange!!.endInclusive)
    }
    
    @Test
    fun testThreeMonthsApart() {
        val viewModel = CalendarViewModel()
        val anchor = CalendarDate(2025, 1, 15)
        val currentDate = CalendarDate(2025, 4, 15) // Three months later
        
        viewModel.setDragAnchor(anchor)
        val result = viewModel.computeDragSelection(currentDate)
        
        assertNotNull(result.anchor)
        assertNotNull(result.highlightedRange)
        
        assertEquals(anchor, result.anchor)
        assertEquals(anchor, result.highlightedRange!!.start)
        assertEquals(currentDate, result.highlightedRange!!.endInclusive)
    }
    
    @Test
    fun testDragCancelled() {
        val viewModel = CalendarViewModel()
        val anchor = CalendarDate(2025, 1, 15)
        
        viewModel.setDragAnchor(anchor)
        viewModel.cancelDrag()
        val result = viewModel.computeDragSelection(CalendarDate(2025, 1, 20))
        
        assertNull(result.anchor)
        assertNull(result.highlightedRange)
    }
    
    @Test
    fun testNoAnchorSet() {
        val viewModel = CalendarViewModel()
        val result = viewModel.computeDragSelection(CalendarDate(2025, 1, 15))
        
        assertNull(result.anchor)
        assertNull(result.highlightedRange)
    }
}