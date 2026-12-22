package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarPeriodDaysTest {

    private val march2025 = YearMonth.of(2025, 3)
    private val february2025 = YearMonth.of(2025, 2)

    @Test
    fun `month grid starts on Monday and pads to full weeks`() {
        val grid = monthGridDates(march2025)

        assertEquals(42, grid.size)
        grid.forEachIndexed { index, date ->
            if (date != null) {
                val mondayBasedColumn = (date.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
                assertEquals(mondayBasedColumn, index % 7)
            }
        }
        assertNull(grid[0])
        assertEquals(LocalDate.of(2025, 3, 1), grid[5])
        assertEquals(LocalDate.of(2025, 3, 31), grid[35])
        assertTrue(grid.drop(36).all { it == null })
    }

    @Test
    fun `month grid maps dates correctly for a month starting on Monday`() {
        val september2025 = YearMonth.of(2025, 9)
        val grid = monthGridDates(september2025)

        assertEquals(35, grid.size)
        assertEquals(LocalDate.of(2025, 9, 1), grid[0])
        assertEquals(LocalDate.of(2025, 9, 30), grid[29])
        assertTrue(grid.drop(30).all { it == null })
    }

    @Test
    fun `month grid handles leap February`() {
        val grid = monthGridDates(YearMonth.of(2024, 2))
        val days = grid.filterNotNull()

        assertEquals(29, days.size)
        assertEquals(LocalDate.of(2024, 2, 29), days.last())
        assertEquals(0, grid.size % 7)
    }

    @Test
    fun `logged period marks only days inside the requested month`() {
        val cycles = listOf(
            Cycle(
                startDate = LocalDate.of(2025, 2, 25),
                endDate = LocalDate.of(2025, 3, 3),
            ),
        )

        val march = monthDayMarks(cycles, null, null, march2025)
        assertEquals(
            setOf(
                LocalDate.of(2025, 3, 1),
                LocalDate.of(2025, 3, 2),
                LocalDate.of(2025, 3, 3),
            ),
            march.loggedDays,
        )

        val february = monthDayMarks(cycles, null, null, february2025)
        assertEquals(
            setOf(
                LocalDate.of(2025, 2, 25),
                LocalDate.of(2025, 2, 26),
                LocalDate.of(2025, 2, 27),
                LocalDate.of(2025, 2, 28),
            ),
            february.loggedDays,
        )
    }

    @Test
    fun `period spanning two months is split at the month boundaries`() {
        val cycle = Cycle(
            startDate = LocalDate.of(2025, 2, 27),
            endDate = LocalDate.of(2025, 3, 2),
        )

        assertEquals(
            setOf(LocalDate.of(2025, 2, 27), LocalDate.of(2025, 2, 28)),
            monthDayMarks(listOf(cycle), null, null, february2025).loggedDays,
        )
        assertEquals(
            setOf(
                LocalDate.of(2025, 3, 1),
                LocalDate.of(2025, 3, 2),
            ),
            monthDayMarks(listOf(cycle), null, null, march2025).loggedDays,
        )
    }

    @Test
    fun `no data produces empty marks`() {
        val marks = monthDayMarks(
            cycles = emptyList(),
            estimatedNextStart = null,
            averagePeriodDurationDays = null,
            month = march2025,
        )

        assertTrue(marks.loggedDays.isEmpty())
        assertTrue(marks.predictedDays.isEmpty())
    }

    @Test
    fun `open period marks the start day only`() {
        val cycles = listOf(Cycle(startDate = LocalDate.of(2025, 3, 10)))

        val marks = monthDayMarks(cycles, null, null, march2025)

        assertEquals(setOf(LocalDate.of(2025, 3, 10)), marks.loggedDays)
    }

    @Test
    fun `predicted period uses average duration and lighter separate days`() {
        val marks = monthDayMarks(
            cycles = emptyList(),
            estimatedNextStart = LocalDate.of(2025, 3, 29),
            averagePeriodDurationDays = 5,
            month = march2025,
        )

        assertEquals(
            setOf(
                LocalDate.of(2025, 3, 29),
                LocalDate.of(2025, 3, 30),
                LocalDate.of(2025, 3, 31),
            ),
            marks.predictedDays,
        )
        assertTrue(marks.loggedDays.isEmpty())
    }

    @Test
    fun `predicted period spans month boundary`() {
        val marks = monthDayMarks(
            cycles = emptyList(),
            estimatedNextStart = LocalDate.of(2025, 2, 27),
            averagePeriodDurationDays = 5,
            month = march2025,
        )

        assertEquals(
            setOf(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 2), LocalDate.of(2025, 3, 3)),
            marks.predictedDays,
        )
    }

    @Test
    fun `phase days use estimate averages and mark logged period days as menstrual`() {
        val cycles = listOf(
            Cycle(
                startDate = LocalDate.of(2025, 3, 10),
                endDate = LocalDate.of(2025, 3, 13),
            ),
        )

        val marks = monthDayMarks(
            cycles = cycles,
            estimatedNextStart = null,
            averagePeriodDurationDays = 3,
            month = march2025,
            averageCycleLengthDays = 28,
        )

        assertEquals(CyclePhase.MENSTRUAL, marks.phaseDays[LocalDate.of(2025, 3, 13)])
        assertEquals(CyclePhase.FOLLICULAR, marks.phaseDays[LocalDate.of(2025, 3, 16)])
        assertEquals(CyclePhase.OVULATORY, marks.phaseDays[LocalDate.of(2025, 3, 24)])
        assertEquals(CyclePhase.LUTEAL, marks.phaseDays[LocalDate.of(2025, 3, 31)])
    }

    @Test
    fun `predicted period days are menstrual phase`() {
        val marks = monthDayMarks(
            cycles = emptyList(),
            estimatedNextStart = LocalDate.of(2025, 3, 29),
            averagePeriodDurationDays = 5,
            month = march2025,
            averageCycleLengthDays = 28,
        )

        assertEquals(CyclePhase.MENSTRUAL, marks.phaseDays[LocalDate.of(2025, 3, 29)])
        assertEquals(CyclePhase.MENSTRUAL, marks.phaseDays[LocalDate.of(2025, 3, 31)])
    }

    @Test
    fun `no averages produce no phase days`() {
        val marks = monthDayMarks(
            cycles = listOf(Cycle(LocalDate.of(2025, 3, 10))),
            estimatedNextStart = null,
            averagePeriodDurationDays = null,
            month = march2025,
        )

        assertTrue(marks.phaseDays.isEmpty())
    }

    @Test
    fun `fertile window days are marked when three regular cycles exist`() {
        val cycles = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
            Cycle(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2)),
        )

        val marks = monthDayMarks(
            cycles = cycles,
            estimatedNextStart = LocalDate.of(2025, 3, 26),
            averagePeriodDurationDays = 5,
            month = march2025,
            averageCycleLengthDays = 28,
        )

        assertEquals(
            (7..12).map { LocalDate.of(2025, 3, it) }.toSet(),
            marks.fertileDays,
        )
    }

    @Test
    fun `fertile window is absent with fewer than three cycles or irregular cycles`() {
        val twoCycles = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
        )
        assertTrue(
            monthDayMarks(twoCycles, null, 5, march2025, 28).fertileDays.isEmpty(),
        )

        val irregular = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 20), LocalDate.of(2025, 1, 24)),
            Cycle(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2)),
        )
        assertTrue(
            monthDayMarks(irregular, null, 5, march2025, 28).fertileDays.isEmpty(),
        )
    }

    @Test
    fun `fertile window is absent when tracking is paused`() {
        val cycles = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
            Cycle(LocalDate.of(2025, 2, 26), LocalDate.of(2025, 3, 2)),
        )

        val marks = monthDayMarks(
            cycles = cycles,
            estimatedNextStart = LocalDate.of(2025, 3, 26),
            averagePeriodDurationDays = 5,
            month = march2025,
            averageCycleLengthDays = 28,
            paused = true,
        )

        assertTrue(marks.fertileDays.isEmpty())
    }

    @Test
    fun `cycle day numbers stop after the last estimated period`() {
        val april = YearMonth.of(2025, 4)
        val marks = monthDayMarks(
            cycles = listOf(Cycle(LocalDate.of(2025, 3, 10))),
            estimatedNextStart = LocalDate.of(2025, 4, 7),
            averagePeriodDurationDays = 5,
            month = april,
        )

        assertTrue(marks.cycleDayNumbers.containsKey(LocalDate.of(2025, 4, 11)))
        assertTrue(!marks.cycleDayNumbers.containsKey(LocalDate.of(2025, 4, 12)))
        assertTrue(!marks.cycleDayNumbers.containsKey(LocalDate.of(2025, 4, 30)))
    }

    @Test
    fun `predicted days do not override logged period days`() {
        val cycles = listOf(
            Cycle(
                startDate = LocalDate.of(2025, 3, 10),
                endDate = LocalDate.of(2025, 3, 12),
            ),
        )
        val marks = monthDayMarks(
            cycles = cycles,
            estimatedNextStart = LocalDate.of(2025, 3, 10),
            averagePeriodDurationDays = 3,
            month = march2025,
        )

        assertEquals(
            setOf(
                LocalDate.of(2025, 3, 10),
                LocalDate.of(2025, 3, 11),
                LocalDate.of(2025, 3, 12),
            ),
            marks.loggedDays,
        )
        assertTrue(marks.predictedDays.isEmpty())
    }
}
