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
                symptoms = emptySet(),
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
            symptoms = setOf(Symptom.CRAMPS),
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
            symptoms = emptySet(),
            note = "",
            existing = null,
        )

        assertTrue(saved.isPeriodDay)
        assertEquals(FlowLevel.MEDIUM, saved.flowLevel)
        assertTrue(saved.symptoms.isEmpty())
        assertNull(saved.note)
    }

    @Test
    fun `saving with fields keeps normalized values`() {
        val saved = saveDayEntryValues(
            date = date,
            isPeriodDay = true,
            flow = FlowLevel.LIGHT,
            symptoms = setOf(Symptom.HEADACHE, Symptom.FATIGUE),
            note = "  fake note  ",
        )

        assertEquals(FlowLevel.LIGHT, saved.flowLevel)
        assertEquals(setOf(Symptom.HEADACHE, Symptom.FATIGUE), saved.symptoms)
        assertEquals("fake note", saved.note)
    }

    @Test
    fun `marking a day as period keeps existing details and flow`() {
        val existing = DayEntryValues(
            date = date,
            isPeriodDay = false,
            flowLevel = FlowLevel.LIGHT,
            symptoms = setOf(Symptom.BLOATING),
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
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )

        val unmarked = unmarkPeriodDayValues(existing)

        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = false,
                flowLevel = null,
                symptoms = setOf(Symptom.CRAMPS),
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
            symptoms = setOf(Symptom.FATIGUE),
        )

        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = false,
                flowLevel = null,
                symptoms = setOf(Symptom.FATIGUE),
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
            symptoms = setOf(Symptom.NAUSEA),
            note = "fake note",
            existing = existing,
        )

        assertFalse(saved.isPeriodDay)
        assertEquals(FlowLevel.HEAVY, saved.flowLevel)
        assertEquals(setOf(Symptom.NAUSEA), saved.symptoms)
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
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )
        val unmarked = togglePeriodDayValues(existing, date, isPeriodDay = false)
        assertEquals(
            DayEntryValues(
                date = date,
                isPeriodDay = false,
                flowLevel = null,
                symptoms = setOf(Symptom.CRAMPS),
                note = "fake note",
            ),
            unmarked,
        )
    }

    @Test
    fun `delete all details clears the day`() {
        assertNull(deleteDayEntryValues())
    }
}
