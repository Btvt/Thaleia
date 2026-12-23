package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class PregnancyTest {
    @Test
    fun `week and due date use the chosen term length`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val due41 = pregnancyDueDateFromLmp(lmp, PREGNANCY_TERM_WEEKS_FRANCE)
        val due40 = pregnancyDueDateFromLmp(lmp, PREGNANCY_TERM_WEEKS_STANDARD)
        assertEquals(LocalDate.of(2026, 10, 15), due41)
        assertEquals(LocalDate.of(2026, 10, 8), due40)

        val progress = pregnancyProgress(
            PregnancyState(active = true, dueDate = due41, termWeeks = 41),
            LocalDate.of(2026, 2, 1),
        )
        assertNotNull(progress)
        assertEquals(4, progress!!.week)
        assertEquals(3, progress.dayInWeek)
        assertEquals(1, progress.trimester)
    }

    @Test
    fun `lmp and due date convert both ways`() {
        val due = LocalDate.of(2027, 5, 20)
        val lmp = pregnancyLmpFromDueDate(due, 41)
        assertEquals(due, pregnancyDueDateFromLmp(lmp, 41))
    }

    @Test
    fun `moving the pregnancy start earlier fills the days in between`() {
        val oldStart = LocalDate.of(2026, 1, 3)
        val newStart = LocalDate.of(2026, 1, 1)
        assertEquals(
            listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2), oldStart),
            pregnancyStartFillDates(oldStart, newStart),
        )
        assertEquals(emptyList<LocalDate>(), pregnancyStartClearDates(oldStart, newStart))
    }

    @Test
    fun `moving the pregnancy start later clears the days in between`() {
        val oldStart = LocalDate.of(2026, 1, 1)
        val newStart = LocalDate.of(2026, 1, 3)
        assertEquals(
            listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2)),
            pregnancyStartClearDates(oldStart, newStart),
        )
        assertEquals(emptyList<LocalDate>(), pregnancyStartFillDates(oldStart, newStart))
    }
}
