package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DayLogLogicTest {

    private val date = LocalDate.of(2025, 3, 14)

    @Test
    fun `non-empty day log without existing log is inserted`() {
        val input = DayLogInput(
            date = date,
            symptoms = setOf(Symptom.CRAMPS, Symptom.FATIGUE),
            flow = FlowLevel.MEDIUM,
            note = "  fake note  ",
        )

        val write = dayLogWrite(input, existingLog = null)

        assertEquals(DayLogWriteAction.INSERT, write.action)
        assertEquals(
            DayLog(
                date = date,
                symptoms = setOf(Symptom.CRAMPS, Symptom.FATIGUE),
                flow = FlowLevel.MEDIUM,
                note = "fake note",
            ),
            write.dayLog,
        )
    }

    @Test
    fun `existing day log is updated`() {
        val existing = DayLog(date = date, note = "old fake note")
        val input = DayLogInput(
            date = date,
            symptoms = setOf(Symptom.HEADACHE),
            flow = FlowLevel.LIGHT,
            note = "updated fake note",
        )

        val write = dayLogWrite(input, existing)

        assertEquals(DayLogWriteAction.UPDATE, write.action)
        assertEquals(
            DayLog(
                date = date,
                symptoms = setOf(Symptom.HEADACHE),
                flow = FlowLevel.LIGHT,
                note = "updated fake note",
            ),
            write.dayLog,
        )
    }

    @Test
    fun `empty new day log is deleted`() {
        val write = dayLogWrite(DayLogInput(date = date), existingLog = null)

        assertEquals(DayLogWriteAction.DELETE, write.action)
        assertNull(write.dayLog)
    }

    @Test
    fun `clearing an existing day log deletes it`() {
        val existing = DayLog(
            date = date,
            symptoms = setOf(Symptom.NAUSEA),
            flow = FlowLevel.HEAVY,
            note = "fake note",
        )

        val write = dayLogWrite(
            DayLogInput(date = date, note = "   "),
            existingLog = existing,
        )

        assertEquals(DayLogWriteAction.DELETE, write.action)
        assertNull(write.dayLog)
    }

    @Test
    fun `symptoms flow or note alone keep a day log`() {
        val symptomOnly = dayLogWrite(
            DayLogInput(date = date, symptoms = setOf(Symptom.BLOATING)),
            existingLog = null,
        )
        val flowOnly = dayLogWrite(
            DayLogInput(date = date, flow = FlowLevel.LIGHT),
            existingLog = null,
        )
        val noteOnly = dayLogWrite(
            DayLogInput(date = date, note = "fake note"),
            existingLog = null,
        )

        assertEquals(DayLogWriteAction.INSERT, symptomOnly.action)
        assertEquals(DayLogWriteAction.INSERT, flowOnly.action)
        assertEquals(DayLogWriteAction.INSERT, noteOnly.action)
    }

    @Test
    fun `note is trimmed and limited to 500 characters`() {
        val input = DayLogInput(date = date, note = "  " + "a".repeat(600) + "  ")

        val dayLog = input.toDayLog()

        assertEquals("a".repeat(MAX_DAY_LOG_NOTE_LENGTH), dayLog.note)
        assertEquals(500, dayLog.note?.length)
    }

    @Test
    fun `symptom enum keys map both ways`() {
        val expected = mapOf(
            Symptom.CRAMPS to "cramps",
            Symptom.HEADACHE to "headache",
            Symptom.FATIGUE to "fatigue",
            Symptom.MOOD_CHANGES to "mood_changes",
            Symptom.BLOATING to "bloating",
            Symptom.BACK_PAIN to "back_pain",
            Symptom.NAUSEA to "nausea",
        )

        assertEquals(Symptom.entries.toSet(), expected.keys)
        expected.forEach { (symptom, key) ->
            assertEquals(key, symptom.key)
            assertEquals(symptom, Symptom.fromKey(key))
        }
        assertNull(Symptom.fromKey("unknown"))
    }

    @Test
    fun `flow enum keys map both ways`() {
        val expected = mapOf(
            FlowLevel.NONE to "none",
            FlowLevel.LIGHT to "light",
            FlowLevel.MEDIUM to "medium",
            FlowLevel.HEAVY to "heavy",
        )

        assertEquals(FlowLevel.entries.toSet(), expected.keys)
        expected.forEach { (flow, key) ->
            assertEquals(key, flow.key)
            assertEquals(flow, FlowLevel.fromKey(key))
        }
        assertNull(FlowLevel.fromKey("unknown"))
    }
}
