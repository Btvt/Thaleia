package com.paper.thaleia.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.domain.DailyReminder
import com.paper.thaleia.domain.LEGACY_DAILY_ENABLED_KEY
import com.paper.thaleia.domain.LEGACY_DAILY_TIME_KEY
import com.paper.thaleia.domain.LEGACY_PERIOD_ENABLED_KEY
import com.paper.thaleia.domain.LEGACY_PERIOD_OFFSET_DAYS_KEY
import com.paper.thaleia.domain.LEGACY_PERIOD_TIME_KEY
import com.paper.thaleia.domain.ReminderSettings
import com.paper.thaleia.domain.UpcomingReminder
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsStoreTest {
    private lateinit var context: Context
    private lateinit var store: SettingsStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        store = SettingsStore(context)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun persistsAndClearsReminderSettings() = runBlocking {
        val settings = ReminderSettings(
            daily = DailyReminder(enabled = true, hour = 8, minute = 15),
            upcoming = listOf(
                UpcomingReminder(
                    id = 5L,
                    offsetDays = -3,
                    hour = 7,
                    minute = 30,
                    enabled = true,
                    label = "Fake reminder",
                ),
            ),
            showDetailsOnLockScreen = true,
        )

        store.saveReminderSettings(settings)

        assertEquals(settings, SettingsStore(context).loadReminderSettings())
        assertEquals(6L, store.allocateUpcomingReminderId())

        store.clear()
        assertEquals(ReminderSettings(), SettingsStore(context).loadReminderSettings())
    }

    @Test
    fun migratesLegacyFixedRemindersOnlyOnce() = runBlocking {
        val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        preferences.edit()
            .putBoolean(LEGACY_DAILY_ENABLED_KEY, true)
            .putString(LEGACY_DAILY_TIME_KEY, "08:30")
            .putBoolean(LEGACY_PERIOD_ENABLED_KEY, true)
            .putInt(LEGACY_PERIOD_OFFSET_DAYS_KEY, -2)
            .putInt(LEGACY_PERIOD_TIME_KEY, 7 * 60 + 45)
            .commit()

        val migrated = SettingsStore(context).loadReminderSettings()

        assertTrue(migrated.daily.enabled)
        assertEquals(8, migrated.daily.hour)
        assertEquals(30, migrated.daily.minute)
        val upcoming = migrated.upcoming.single()
        assertEquals(-2, upcoming.offsetDays)
        assertEquals(7, upcoming.hour)
        assertEquals(45, upcoming.minute)
        assertFalse(preferences.contains(LEGACY_DAILY_ENABLED_KEY))
        assertFalse(preferences.contains(LEGACY_PERIOD_ENABLED_KEY))

        assertEquals(migrated, SettingsStore(context).loadReminderSettings())
    }

    private companion object {
        const val PREFERENCES_NAME = "thaleia_settings"
    }
}
