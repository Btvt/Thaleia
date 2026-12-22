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
            labels = setOf(LogLabel.CRAMPS, LogLabel.FATIGUE),
            flow = FlowLevel.MEDIUM,
            note = "  fake note  ",
        )

        val write = dayLogWrite(input, existingLog = null)

        assertEquals(DayLogWriteAction.INSERT, write.action)
        assertEquals(
            DayLog(
                date = date,
                labels = setOf(LogLabel.CRAMPS, LogLabel.FATIGUE),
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
            labels = setOf(LogLabel.HEADACHE),
            flow = FlowLevel.LIGHT,
            note = "updated fake note",
        )

        val write = dayLogWrite(input, existing)

        assertEquals(DayLogWriteAction.UPDATE, write.action)
        assertEquals(
            DayLog(
                date = date,
                labels = setOf(LogLabel.HEADACHE),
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
            labels = setOf(LogLabel.NAUSEA),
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
            DayLogInput(date = date, labels = setOf(LogLabel.BLOATING)),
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
    fun `legacy symptom keys stay valid label keys`() {
        val expected = mapOf(
            LogLabel.CRAMPS to "cramps",
            LogLabel.HEADACHE to "headache",
            LogLabel.FATIGUE to "fatigue",
            LogLabel.MOOD_CHANGES to "mood_changes",
            LogLabel.BLOATING to "bloating",
            LogLabel.BACK_PAIN to "back_pain",
            LogLabel.NAUSEA to "nausea",
        )

        expected.forEach { (label, key) ->
            assertEquals(key, label.key)
            assertEquals(label, LogLabel.fromKey(key))
        }
        assertEquals(LogLabel.entries.size, LogLabel.entries.map { it.key }.distinct().size)
        assertNull(LogLabel.fromKey("unknown"))
    }

    @Test
    fun `single select categories keep one label and all good clears symptoms`() {
        val discharge = toggleLogLabel(setOf(LogLabel.DISCHARGE_CREAMY), LogLabel.DISCHARGE_WATERY)
        assertEquals(setOf(LogLabel.DISCHARGE_WATERY), discharge)

        val cleared = toggleLogLabel(discharge, LogLabel.DISCHARGE_WATERY)
        assertEquals(emptySet<LogLabel>(), cleared)

        val allGood = toggleLogLabel(setOf(LogLabel.CRAMPS, LogLabel.HEADACHE), LogLabel.ALL_GOOD)
        assertEquals(setOf(LogLabel.ALL_GOOD), allGood)

        val backToCramps = toggleLogLabel(allGood, LogLabel.CRAMPS)
        assertEquals(setOf(LogLabel.CRAMPS), backToCramps)

        val mood = toggleLogLabel(setOf(LogLabel.CALM), LogLabel.HAPPY)
        assertEquals(setOf(LogLabel.CALM, LogLabel.HAPPY), mood)
    }

    @Test
    fun `weight input is parsed with comma or dot and limited to one decimal`() {
        assertEquals(62.5f, parseWeightKg("62,5"))
        assertEquals(62.5f, parseWeightKg(" 62.5 "))
        assertEquals(63.4f, parseWeightKg("63.44"))
        assertNull(parseWeightKg(""))
        assertNull(parseWeightKg("abc"))
        assertNull(parseWeightKg("5"))
        assertNull(parseWeightKg("900"))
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
