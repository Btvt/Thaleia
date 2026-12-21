import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarEdgeSelectionTest {
    
    @Test
    fun testLeftEdge() {
        // Test that position at left edge returns Previous
        val bounds = IntRect(0f, 0f, 210f, 180f) // 7 days * 30px width, 6 rows * 30px height
        val result = detectEdge(0f, 50f, bounds, 30, 3) // 30 days, starting on Wednesday (index 3)
        assertEquals(EdgeResult.Previous, result)
    }
    
    @Test
    fun testRightEdge() {
        // Test that position at right edge returns Next
        val bounds = IntRect(0f, 0f, 210f, 180f)
        val result = detectEdge(210f, 50f, bounds, 30, 3)
        assertEquals(EdgeResult.Next, result)
    }
    
    @Test
    fun testEmptyCellBeforeFirst() {
        // Test that position in empty cell before first day returns Previous
        val bounds = IntRect(0f, 0f, 210f, 180f)
        val result = detectEdge(30f, 0f, bounds, 30, 3) // First day is Wednesday (index 3), so cells 0-2 are empty
        assertEquals(EdgeResult.Previous, result)
    }
    
    @Test
    fun testEmptyCellAfterLast() {
        // Test that position in empty cell after last day returns Next
        val bounds = IntRect(0f, 0f, 210f, 180f)
        val daysInMonth = 30
        val firstDayOfMonth = 3 // Wednesday
        
        // Calculate the last day index (0-based)
        val lastDayIndex = firstDayOfMonth + daysInMonth - 1
        
        // Position in empty cell after last day of month
        val col = lastDayIndex + 1 // This would be an empty cell
        val x = col * 30f // 30px per cell
        val result = detectEdge(x, 0f, bounds, daysInMonth, firstDayOfMonth)
        assertEquals(EdgeResult.Next, result)
    }
    
    @Test
    fun testInsideGrid() {
        // Test that position inside the grid returns None
        val bounds = IntRect(0f, 0f, 210f, 180f)
        val result = detectEdge(100f, 50f, bounds, 30, 3)
        assertEquals(EdgeResult.None, result)
    }
    
    @Test
    fun testOutsideBoundsReturnsNone() {
        // Test that position outside bounds returns None
        val bounds = IntRect(0f, 0f, 210f, 180f)
        val result = detectEdge(-10f, 50f, bounds, 30, 3)
        assertEquals(EdgeResult.None, result)
    }
    
    @Test
    fun testFirstDayOfMonthEdge() {
        // Test that position in first day of month returns None (not an edge)
        val bounds = IntRect(0f, 0f, 210f, 180f)
        val result = detectEdge(90f, 50f, bounds, 30, 3) // Position at first day of month
        assertEquals(EdgeResult.None, result)
    }
}