package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayEditLogicTest {

    private val date = LocalDate.of(2025, 6, 1)

    @Test
    fun `new day defaults to period day with medium flow`() {
        val defaults = defaultDayEditValues(date, existing = null)

        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
                labels = emptySet(),
                note = null,
            ),
            defaults,
        )
    }

    @Test
    fun `existing day keeps period state and details in edit defaults`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = false,
            flowLevel = FlowLevel.HEAVY,
            labels = setOf(LogLabel.CRAMPS),
            note = "fake note",
        )

        val defaults = defaultDayEditValues(date, existing)

        assertEquals(existing, defaults)
        assertEquals(
            FlowLevel.MEDIUM,
            defaultDayEditValues(
                date,
                DayEntryValues(date = date, isPeriodDay = false),
            ).flowLevel,
        )
    }

    @Test
    fun `saving only defaults marks a period day with medium flow`() {
        val saved = saveDayEditValues(
            date = date,
            isPeriodDay = true,
            selectedFlow = FlowLevel.MEDIUM,
            labels = emptySet(),
            note = "",
            existing = null,
        )

        assertTrue(saved.isPeriodDay)
        assertEquals(FlowLevel.MEDIUM, saved.flowLevel)
        assertTrue(saved.labels.isEmpty())
        assertNull(saved.note)
    }

    @Test
    fun `saving with fields keeps normalized values`() {
        val saved = saveDayEntryValues(
            date = date,
            isPeriodDay = true,
            flow = FlowLevel.LIGHT,
            labels = setOf(LogLabel.HEADACHE, LogLabel.FATIGUE),
            note = "  fake note  ",
        )

        assertEquals(FlowLevel.LIGHT, saved.flowLevel)
        assertEquals(setOf(LogLabel.HEADACHE, LogLabel.FATIGUE), saved.labels)
        assertEquals("fake note", saved.note)
    }

    @Test
    fun `marking a day as period keeps existing details and flow`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = false,
            flowLevel = FlowLevel.LIGHT,
            labels = setOf(LogLabel.BLOATING),
            note = "fake note",
        )

        val marked = markPeriodDayValues(existing, date)

        assertEquals(
            existing.copy(isPeriodDay = true),
            marked,
        )
        assertEquals(
            FlowLevel.MEDIUM,
            markPeriodDayValues(null, date).flowLevel,
        )
        assertEquals(
            FlowLevel.HEAVY,
            markPeriodDayValues(existing, date, FlowLevel.HEAVY).flowLevel,
        )
    }

    @Test
    fun `unmarking a period day clears flow and keeps symptoms and note`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.HEAVY,
            labels = setOf(LogLabel.CRAMPS),
            note = "fake note",
        )

        val unmarked = unmarkPeriodDayValues(existing)

        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = false,
                flowLevel = null,
                labels = setOf(LogLabel.CRAMPS),
                note = "fake note",
            ),
            unmarked,
        )
        assertNull(unmarkPeriodDayValues(null))
    }

    @Test
    fun `unmarking a period day with flow only deletes the entry`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.MEDIUM,
        )

        assertNull(unmarkPeriodDayValues(existing))
    }

    @Test
    fun `unmarking a period day with symptoms only keeps them without flow`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.LIGHT,
            labels = setOf(LogLabel.FATIGUE),
        )

        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = false,
                flowLevel = null,
                labels = setOf(LogLabel.FATIGUE),
            ),
            unmarkPeriodDayValues(existing),
        )
    }

    @Test
    fun `unmarking a period day with note only keeps it without flow`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.HEAVY,
            note = "fake note",
        )

        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = false,
                flowLevel = null,
                note = "fake note",
            ),
            unmarkPeriodDayValues(existing),
        )
    }

    @Test
    fun `turning period day off saves details without period mark`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.HEAVY,
        )

        val saved = saveDayEditValues(
            date = date,
            isPeriodDay = false,
            selectedFlow = FlowLevel.MEDIUM,
            labels = setOf(LogLabel.NAUSEA),
            note = "fake note",
            existing = existing,
        )

        assertFalse(saved.isPeriodDay)
        assertEquals(FlowLevel.HEAVY, saved.flowLevel)
        assertEquals(setOf(LogLabel.NAUSEA), saved.labels)
        assertEquals("fake note", saved.note)
    }

    @Test
    fun `quick toggle marks a new day and clears flow when unmarking`() {
        val marked = togglePeriodDayValues(null, date, isPeriodDay = true)
        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
            marked,
        )

        val existing = DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.HEAVY,
            labels = setOf(LogLabel.CRAMPS),
            note = "fake note",
        )
        val unmarked = togglePeriodDayValues(existing, date, isPeriodDay = false)
        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = false,
                flowLevel = null,
                labels = setOf(LogLabel.CRAMPS),
                note = "fake note",
            ),
            unmarked,
        )
    }

    @Test
    fun `period and pregnancy marks disable each other`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.HEAVY,
            labels = setOf(LogLabel.CRAMPS),
        )
        val markedPregnancy = markPregnancyDayValues(existing, date)
        assertTrue(markedPregnancy.isPregnancyDay)
        assertFalse(markedPregnancy.isPeriodDay)
        assertNull(markedPregnancy.flowLevel)
        assertEquals(setOf(LogLabel.CRAMPS), markedPregnancy.labels)

        val markedPeriod = markPeriodDayValues(markedPregnancy, date)
        assertTrue(markedPeriod.isPeriodDay)
        assertFalse(markedPeriod.isPregnancyDay)

        val bothOff = saveDayEntryValues(
            date = date,
            isPeriodDay = false,
            isPregnancyDay = false,
        )
        assertFalse(bothOff.isPeriodDay)
        assertFalse(bothOff.isPregnancyDay)
    }

    @Test
    fun `delete all details clears the day`() {
        assertNull(deleteDayEntryValues())
    }
}
