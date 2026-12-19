package com.paper.thaleia.data.local

import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `symptoms are stored as sorted stable keys`() {
        val encoded = converters.toSymptomKeys(
            setOf(Symptom.MOOD_CHANGES, Symptom.CRAMPS, Symptom.BACK_PAIN),
        )

        assertEquals("back_pain,cramps,mood_changes", encoded)
        assertEquals(
            setOf(Symptom.MOOD_CHANGES, Symptom.CRAMPS, Symptom.BACK_PAIN),
            converters.fromSymptomKeys(encoded),
        )
    }

    @Test
    fun `unknown symptom keys are ignored`() {
        assertEquals(
            setOf(Symptom.CRAMPS),
            converters.fromSymptomKeys("cramps,old_unknown_key"),
        )
    }

    @Test
    fun `flow none is stored as null and other levels by key`() {
        assertNull(converters.toFlowLevel(FlowLevel.NONE))
        assertEquals("heavy", converters.toFlowLevel(FlowLevel.HEAVY))
        assertEquals(FlowLevel.HEAVY, converters.fromFlowLevel("heavy"))
        assertEquals(FlowLevel.NONE, converters.fromFlowLevel("none"))
        assertNull(converters.fromFlowLevel(null))
    }

    @Test
    fun `empty symptom collection encodes as null`() {
        assertNull(converters.toSymptomKeys(emptySet()))
        assertTrue(converters.fromSymptomKeys("").orEmpty().isEmpty())
    }
}
