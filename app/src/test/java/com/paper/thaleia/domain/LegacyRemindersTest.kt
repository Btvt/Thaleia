package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyRemindersTest {
    @Test
    fun `no legacy keys returns null`() {
        assertNull(migrateLegacyReminderSettings(mapOf("other_key" to true)))
    }

    @Test
    fun `migrates daily and fixed before-period reminders`() {
        val migrated = migrateLegacyReminderSettings(
            mapOf(
                LEGACY_DAILY_ENABLED_KEY to true,
                LEGACY_DAILY_TIME_KEY to "08:30",
                LEGACY_PERIOD_ENABLED_KEY to true,
                LEGACY_PERIOD_DAYS_BEFORE_KEY to 2,
                LEGACY_PERIOD_TIME_KEY to 7 * 60 + 45,
            ),
        ) ?: error("Expected migrated settings")

        assertTrue(migrated.daily.enabled)
        assertEquals(8, migrated.daily.hour)
        assertEquals(30, migrated.daily.minute)

        val upcoming = migrated.upcoming.single()
        assertEquals(1L, upcoming.id)
        assertTrue(upcoming.enabled)
        assertEquals(-2, upcoming.offsetDays)
        assertEquals(7, upcoming.hour)
        assertEquals(45, upcoming.minute)
        assertEquals("", upcoming.label)
    }

    @Test
    fun `explicit legacy offset takes precedence over days before`() {
        val migrated = migrateLegacyReminderSettings(
            mapOf(
                LEGACY_PERIOD_ENABLED_KEY to true,
                LEGACY_PERIOD_DAYS_BEFORE_KEY to 2,
                LEGACY_PERIOD_OFFSET_DAYS_KEY to 3,
            ),
        ) ?: error("Expected migrated settings")

        assertEquals(3, migrated.upcoming.single().offsetDays)
        assertFalse(migrated.daily.enabled)
    }

    @Test
    fun `legacy period reminder is preserved disabled when it was disabled`() {
        val migrated = migrateLegacyReminderSettings(
            mapOf(
                LEGACY_PERIOD_ENABLED_KEY to false,
                LEGACY_PERIOD_TIME_KEY to "09:15",
            ),
        ) ?: error("Expected migrated settings")

        val upcoming = migrated.upcoming.single()
        assertFalse(upcoming.enabled)
        assertEquals(9, upcoming.hour)
        assertEquals(15, upcoming.minute)
    }

    @Test
    fun `invalid legacy times fall back to defaults and offsets are normalized`() {
        val migrated = migrateLegacyReminderSettings(
            mapOf(
                LEGACY_DAILY_ENABLED_KEY to true,
                LEGACY_DAILY_TIME_KEY to "25:99",
                LEGACY_PERIOD_ENABLED_KEY to true,
                LEGACY_PERIOD_OFFSET_DAYS_KEY to 999,
                LEGACY_PERIOD_TIME_KEY to 2000,
            ),
        ) ?: error("Expected migrated settings")

        assertEquals(DEFAULT_REMINDER_HOUR, migrated.daily.hour)
        assertEquals(DEFAULT_REMINDER_MINUTE, migrated.daily.minute)
        assertEquals(MAX_REMINDER_OFFSET_DAYS, migrated.upcoming.single().offsetDays)
        assertEquals(DEFAULT_REMINDER_HOUR, migrated.upcoming.single().hour)
        assertEquals(DEFAULT_REMINDER_MINUTE, migrated.upcoming.single().minute)
    }
}
