package com.paper.thaleia.data.local

import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `symptoms are stored as sorted stable keys`() {
        val encoded = converters.toLogLabelKeys(
            setOf(LogLabel.MOOD_CHANGES, LogLabel.CRAMPS, LogLabel.BACK_PAIN),
        )

        assertEquals("back_pain,cramps,mood_changes", encoded)
        assertEquals(
            setOf(LogLabel.MOOD_CHANGES, LogLabel.CRAMPS, LogLabel.BACK_PAIN),
            converters.fromLogLabelKeys(encoded),
        )
    }

    @Test
    fun `unknown symptom keys are ignored`() {
        assertEquals(
            setOf(LogLabel.CRAMPS),
            converters.fromLogLabelKeys("cramps,old_unknown_key"),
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
    fun `empty symptom collection encodes as empty string and decodes to empty set`() {
        assertEquals("", converters.toLogLabelKeys(emptySet()))
        assertNull(converters.toLogLabelKeys(null))
        assertTrue(converters.fromLogLabelKeys("").orEmpty().isEmpty())
    }
}
