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
    fun `week starts at zero on the lmp date`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val due = pregnancyDueDateFromLmp(lmp, 41)
        val progress = pregnancyProgress(
            PregnancyState(active = true, dueDate = due, termWeeks = 41),
            lmp,
        )
        assertEquals(0, progress!!.week)
        assertEquals(0, progress.dayInWeek)
        assertEquals(287L, progress.daysUntilDue)
        assertEquals(1, progress.trimester)
    }

    @Test
    fun `trimester boundaries follow ACOG weeks`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val due = pregnancyDueDateFromLmp(lmp, 41)
        val state = PregnancyState(active = true, dueDate = due, termWeeks = 41)

        val lastFirstTrimesterDay = pregnancyProgress(state, lmp.plusDays(97))!! // 13 weeks 6 days
        assertEquals(13, lastFirstTrimesterDay.week)
        assertEquals(6, lastFirstTrimesterDay.dayInWeek)
        assertEquals(1, lastFirstTrimesterDay.trimester)

        val firstSecondTrimesterDay = pregnancyProgress(state, lmp.plusDays(98))!! // 14 weeks 0 days
        assertEquals(14, firstSecondTrimesterDay.week)
        assertEquals(0, firstSecondTrimesterDay.dayInWeek)
        assertEquals(2, firstSecondTrimesterDay.trimester)

        val lastSecondTrimesterDay = pregnancyProgress(state, lmp.plusDays(195))!! // 27 weeks 6 days
        assertEquals(27, lastSecondTrimesterDay.week)
        assertEquals(2, lastSecondTrimesterDay.trimester)

        val firstThirdTrimesterDay = pregnancyProgress(state, lmp.plusDays(196))!! // 28 weeks 0 days
        assertEquals(28, firstThirdTrimesterDay.week)
        assertEquals(3, firstThirdTrimesterDay.trimester)
    }

    @Test
    fun `weeks past the due date are not capped`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val due = pregnancyDueDateFromLmp(lmp, 40)
        val progress = pregnancyProgress(
            PregnancyState(active = true, dueDate = due, termWeeks = 40),
            due.plusDays(7),
        )
        assertEquals(41, progress!!.week)
        assertEquals(-7L, progress.daysUntilDue)
        assertEquals(3, progress.trimester)
    }

    @Test
    fun `default phases include their end week`() {
        assertEquals(0, pregnancyPhaseIndexForWeek(0))
        assertEquals(0, pregnancyPhaseIndexForWeek(10))
        assertEquals(1, pregnancyPhaseIndexForWeek(11))
        assertEquals(1, pregnancyPhaseIndexForWeek(14))
        assertEquals(2, pregnancyPhaseIndexForWeek(15))
        assertEquals(6, pregnancyPhaseIndexForWeek(40))
        assertEquals(6, pregnancyPhaseIndexForWeek(41))
        assertEquals(7, pregnancyPhaseIndexForWeek(42))
    }

    @Test
    fun `saved custom phase end weeks do not change the phase`() {
        val lmp = LocalDate.of(2026, 1, 1)
        val due = pregnancyDueDateFromLmp(lmp, 41)
        val state = PregnancyState(
            active = true,
            dueDate = due,
            termWeeks = 41,
            phaseEndWeeks = listOf(9, 13, 20, 26, 31, 35, 40),
        )
        val progress = pregnancyProgress(state, lmp.plusDays(10 * 7L))
        assertEquals(10, progress!!.week)
        assertEquals(0, progress.phaseIndex)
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
    fun `setting an earlier pregnancy day fills up to today`() {
        val today = LocalDate.of(2026, 3, 10)
        val due = LocalDate.of(2026, 9, 1)
        val dates = pregnancyFillDates(LocalDate.of(2026, 3, 7), due, today)

        assertEquals(
            listOf(
                LocalDate.of(2026, 3, 7),
                LocalDate.of(2026, 3, 8),
                LocalDate.of(2026, 3, 9),
                today,
            ),
            dates,
        )
    }

    @Test
    fun `setting a pregnancy day when the pregnancy is over stops at the due date`() {
        val today = LocalDate.of(2026, 10, 10)
        val due = LocalDate.of(2026, 10, 1)
        val dates = pregnancyFillDates(LocalDate.of(2026, 9, 29), due, today)

        assertEquals(
            listOf(
                LocalDate.of(2026, 9, 29),
                LocalDate.of(2026, 9, 30),
                due,
            ),
            dates,
        )
    }

    @Test
    fun `setting a pregnancy day after today marks only that day`() {
        val today = LocalDate.of(2026, 3, 10)
        val due = LocalDate.of(2026, 9, 1)
        val future = LocalDate.of(2026, 3, 12)

        assertEquals(listOf(future), pregnancyFillDates(future, due, today))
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
