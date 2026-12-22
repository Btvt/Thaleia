package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodShortcutLogicTest {

    @Test
    fun `mark when not period day returns marked and should modify`() {
        val decision = PeriodShortcutDecision(PeriodShortcutAction.MARK_PERIOD_TODAY, false)
        assertEquals("shortcut_period_marked", decision.messageKey)
        assertTrue(decision.shouldModify)
    }

    @Test
    fun `mark when already period day returns already marked and no modify`() {
        val decision = PeriodShortcutDecision(PeriodShortcutAction.MARK_PERIOD_TODAY, true)
        assertEquals("shortcut_period_already_marked", decision.messageKey)
        assertFalse(decision.shouldModify)
    }

    @Test
    fun `unmark when period day returns unmarked and should modify`() {
        val decision = PeriodShortcutDecision(PeriodShortcutAction.UNMARK_PERIOD_TODAY, true)
        assertEquals("shortcut_period_unmarked", decision.messageKey)
        assertTrue(decision.shouldModify)
    }

    @Test
    fun `unmark when not period day returns not marked and no modify`() {
        val decision = PeriodShortcutDecision(PeriodShortcutAction.UNMARK_PERIOD_TODAY, false)
        assertEquals("shortcut_period_not_marked", decision.messageKey)
        assertFalse(decision.shouldModify)
    }

    @Test
    fun `parse mark action`() {
        assertEquals(
            PeriodShortcutAction.MARK_PERIOD_TODAY,
            parsePeriodShortcutAction("com.paper.thaleia.action.MARK_PERIOD_TODAY"),
        )
    }

    @Test
    fun `parse unmark action`() {
        assertEquals(
            PeriodShortcutAction.UNMARK_PERIOD_TODAY,
            parsePeriodShortcutAction("com.paper.thaleia.action.UNMARK_PERIOD_TODAY"),
        )
    }

    @Test
    fun `parse unknown action returns null`() {
        assertNull(parsePeriodShortcutAction("unknown.action"))
    }

    private fun assertNull(value: Any?) {
        org.junit.Assert.assertNull(value)
    }
}
