package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyAndDefaultsTest {

    @Test
    fun `pin hash verifies only the matching pin`() {
        val hash = createPinHash("1234")

        assertTrue(verifyPin("1234", hash))
        assertFalse(verifyPin("4321", hash))
        assertFalse(verifyPin("1234", "broken"))
        assertNotEquals(hash, createPinHash("1234"))
    }

    @Test
    fun `pin must be four to six digits`() {
        assertTrue(isValidPin("1234"))
        assertTrue(isValidPin("123456"))
        assertFalse(isValidPin("123"))
        assertFalse(isValidPin("1234567"))
        assertFalse(isValidPin("12a4"))
    }

    @Test
    fun `new categories and labels follow the default visibility rules`() {
        assertTrue(LogCategory.PAIN !in DEFAULT_HIDDEN_CATEGORIES)
        assertTrue(LogCategory.SLEEP in DEFAULT_HIDDEN_CATEGORIES)
        assertTrue(LogCategory.LIBIDO in DEFAULT_HIDDEN_CATEGORIES)
        assertTrue(LogCategory.DISCHARGE in DEFAULT_HIDDEN_CATEGORIES)
        assertTrue(LogCategory.DIGESTION in DEFAULT_HIDDEN_CATEGORIES)
        assertTrue(LogCategory.CONTRACEPTION in DEFAULT_HIDDEN_CATEGORIES)
        assertTrue(LogLabel.BLOOD_CLOTS in DEFAULT_HIDDEN_BUILT_IN_LABELS)
        assertTrue(LogCategory.PAIN in NO_CUSTOM_LABEL_CATEGORIES)
    }

    @Test
    fun `scale labels are single select within a category while extras stay multi select`() {
        var selected = toggleLogLabel(emptySet(), LogLabel.PAIN_5)
        selected = toggleLogLabel(selected, LogLabel.PAIN_8)
        assertEquals(setOf(LogLabel.PAIN_8), selected)

        selected = toggleLogLabel(selected, LogLabel.SLEEP_3)
        selected = toggleLogLabel(selected, LogLabel.SLEEP_7)
        selected = toggleLogLabel(selected, LogLabel.NIGHT_SWEATS)
        assertEquals(setOf(LogLabel.PAIN_8, LogLabel.SLEEP_7, LogLabel.NIGHT_SWEATS), selected)

        selected = toggleLogLabel(selected, LogLabel.SLEEP_7)
        assertFalse(LogLabel.SLEEP_7 in selected)
        assertTrue(LogLabel.NIGHT_SWEATS in selected)
    }

    @Test
    fun `pain category does not accept custom labels`() {
        val base = CustomLogCatalog()
        val withPain = base.withLabelAdded(LogCategory.PAIN.key, "Custom pain")
        assertEquals(base.labels, withPain.labels)
        val withSleep = base.withLabelAdded(LogCategory.SLEEP.key, "Snoring")
        assertEquals(1, withSleep.labels.size)
    }
}
