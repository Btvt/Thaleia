package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarDayDisplayTest {

    private val date = LocalDate.of(2025, 1, 15)

    @Test
    fun `no data produces an empty display`() {
        val display = calendarDayDisplay(null)

        assertEquals(FlowLevel.NONE, display.flow)
        assertTrue(display.visibleLabels.isEmpty())
        assertEquals(0, display.hiddenLabelCount)
        assertFalse(display.hasNote)
    }

    @Test
    fun `flow only is shown without symptoms or note`() {
        val display = calendarDayDisplay(
            DayLog(date = date, flow = FlowLevel.HEAVY),
        )

        assertEquals(FlowLevel.HEAVY, display.flow)
        assertTrue(display.visibleLabels.isEmpty())
        assertEquals(0, display.hiddenLabelCount)
        assertFalse(display.hasNote)
    }

    @Test
    fun `many symptoms show the first two and count the rest`() {
        val display = calendarDayDisplay(
            DayLog(
                date = date,
                labels = setOf(
                    LogLabel.NAUSEA,
                    LogLabel.CRAMPS,
                    LogLabel.HEADACHE,
                    LogLabel.FATIGUE,
                ),
            ),
        )

        assertEquals(listOf(LogLabel.CRAMPS, LogLabel.HEADACHE), display.visibleLabels)
        assertEquals(2, display.hiddenLabelCount)
        assertFalse(display.hasNote)
    }

    @Test
    fun `one symptom is shown before other labels`() {
        val display = calendarDayDisplay(
            DayLog(
                date = date,
                labels = setOf(LogLabel.CALM, LogLabel.HAPPY, LogLabel.CRAMPS),
            ),
        )

        assertEquals(listOf(LogLabel.CRAMPS, LogLabel.CALM), display.visibleLabels)
        assertEquals(1, display.hiddenLabelCount)
    }

    @Test
    fun `note only is shown without flow or symptoms`() {
        val display = calendarDayDisplay(
            DayLog(date = date, note = "Fake note"),
        )

        assertEquals(FlowLevel.NONE, display.flow)
        assertTrue(display.visibleLabels.isEmpty())
        assertEquals(0, display.hiddenLabelCount)
        assertTrue(display.hasNote)
    }

    @Test
    fun `all data is mapped together`() {
        val display = calendarDayDisplay(
            DayLog(
                date = date,
                labels = setOf(LogLabel.BLOATING, LogLabel.CRAMPS, LogLabel.NAUSEA),
                flow = FlowLevel.MEDIUM,
                note = "Fake note",
            ),
        )

        assertEquals(FlowLevel.MEDIUM, display.flow)
        assertEquals(listOf(LogLabel.CRAMPS, LogLabel.NAUSEA), display.visibleLabels)
        assertEquals(1, display.hiddenLabelCount)
        assertTrue(display.hasNote)
    }

    @Test
    fun `fertile window flag is false by default and can be set`() {
        assertFalse(calendarDayDisplay(null).inFertileWindow)
        assertFalse(calendarDayDisplay(DayLog(date = date)).inFertileWindow)
        assertTrue(calendarDayDisplay(null, inFertileWindow = true).inFertileWindow)
        assertTrue(calendarDayDisplay(DayLog(date = date), inFertileWindow = true).inFertileWindow)
    }
}
