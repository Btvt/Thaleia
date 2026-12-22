package com.paper.thaleia.data

import android.content.Context
import android.content.SharedPreferences
import com.paper.thaleia.domain.DailyReminder
import com.paper.thaleia.domain.LEGACY_REMINDER_KEYS
import com.paper.thaleia.domain.ReminderSettings
import com.paper.thaleia.domain.UpcomingReminder
import com.paper.thaleia.domain.migrateLegacyReminderSettings
import com.paper.thaleia.domain.normalized
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

class SettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    private val _skin = MutableStateFlow(readSkin())
    val skin: StateFlow<AppSkin> = _skin.asStateFlow()

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == KEY_SKIN) {
                _skin.value = readSkin()
            }
        }

    init {
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

    fun loadSkin(): AppSkin = readSkin()

    fun saveSkin(skin: AppSkin) {
        preferences.edit().putString(KEY_SKIN, skin.storageKey).apply()
        _skin.value = skin
    }

    private fun readSkin(): AppSkin =
        AppSkin.fromKey(preferences.getString(KEY_SKIN, null))

    fun hasUpdateCheckConsent(): Boolean = preferences.contains(KEY_UPDATE_CHECKS_ENABLED)

    fun loadUpdateChecksEnabled(): Boolean =
        preferences.getBoolean(KEY_UPDATE_CHECKS_ENABLED, false)

    fun saveUpdateChecksEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_UPDATE_CHECKS_ENABLED, enabled).apply()
    }

    fun lastUpdateCheckDay(): Long? {
        val day = preferences.getLong(KEY_LAST_UPDATE_CHECK_DAY, NOT_CHECKED)
        return day.takeIf { it != NOT_CHECKED }
    }

    fun setLastUpdateCheckDay(day: Long) {
        preferences.edit().putLong(KEY_LAST_UPDATE_CHECK_DAY, day).apply()
    }

    fun loadReminderSettings(): ReminderSettings {
        val version = preferences.getInt(KEY_REMINDER_VERSION, 0)
        if (version < REMINDER_VERSION) {
            val migrated = migrateLegacyReminderSettings(preferences.all)
            if (migrated != null) {
                if (writeReminderSettings(migrated)) {
                    preferences.edit().apply {
                        LEGACY_REMINDER_KEYS.forEach(::remove)
                    }.apply()
                }
                return migrated
            }
            preferences.edit().putInt(KEY_REMINDER_VERSION, REMINDER_VERSION).apply()
        }
        return readReminderSettings()
    }

    suspend fun saveReminderSettings(settings: ReminderSettings) {
        withContext(Dispatchers.IO) {
            if (!writeReminderSettings(settings)) {
                throw IOException("Could not save reminders")
            }
        }
    }

    @Synchronized
    fun allocateUpcomingReminderId(): Long {
        val nextId = preferences.getLong(KEY_NEXT_UPCOMING_ID, 1L)
        preferences.edit().putLong(KEY_NEXT_UPCOMING_ID, nextId + 1L).apply()
        return nextId
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) {
            if (!preferences.edit().clear().commit()) {
                throw IOException("Could not clear settings")
            }
        }
        _skin.value = AppSkin.WARM
    }

    private fun readReminderSettings(): ReminderSettings {
        val daily = DailyReminder(
            enabled = preferences.getBoolean(KEY_DAILY_ENABLED, false),
            hour = preferences.getInt(KEY_DAILY_HOUR, DEFAULT_HOUR),
            minute = preferences.getInt(KEY_DAILY_MINUTE, DEFAULT_MINUTE),
        )
        val ids = parseIds(preferences.getString(KEY_UPCOMING_IDS, null))
        val upcoming = ids.mapNotNull { id ->
            if (!preferences.contains(reminderKey(id, FIELD_OFFSET))) return@mapNotNull null
            UpcomingReminder(
                id = id,
                offsetDays = preferences.getInt(
                    reminderKey(id, FIELD_OFFSET),
                    DEFAULT_UPCOMING_OFFSET,
                ),
                hour = preferences.getInt(reminderKey(id, FIELD_HOUR), DEFAULT_HOUR),
                minute = preferences.getInt(reminderKey(id, FIELD_MINUTE), DEFAULT_MINUTE),
                enabled = preferences.getBoolean(reminderKey(id, FIELD_ENABLED), true),
                label = preferences.getString(reminderKey(id, FIELD_LABEL), "").orEmpty(),
            )
        }
        return ReminderSettings(
            daily = daily,
            upcoming = upcoming,
            showDetailsOnLockScreen = preferences.getBoolean(KEY_SHOW_DETAILS, false),
            pauseTracking = preferences.getBoolean(KEY_PAUSE_TRACKING, false),
        ).normalized()
    }

    private fun writeReminderSettings(settings: ReminderSettings): Boolean {
        val normalized = settings.normalized()
        val editor = preferences.edit()
        val oldIds = parseIds(preferences.getString(KEY_UPCOMING_IDS, null))
        oldIds.forEach { id ->
            REMINDER_FIELDS.forEach { field ->
                editor.remove(reminderKey(id, field))
            }
        }

        editor
            .putInt(KEY_REMINDER_VERSION, REMINDER_VERSION)
            .putBoolean(KEY_DAILY_ENABLED, normalized.daily.enabled)
            .putInt(KEY_DAILY_HOUR, normalized.daily.hour)
            .putInt(KEY_DAILY_MINUTE, normalized.daily.minute)
            .putBoolean(KEY_SHOW_DETAILS, normalized.showDetailsOnLockScreen)
            .putBoolean(KEY_PAUSE_TRACKING, normalized.pauseTracking)

        val ids = normalized.upcoming.map { it.id }
        if (ids.isEmpty()) {
            editor.remove(KEY_UPCOMING_IDS)
        } else {
            editor.putString(KEY_UPCOMING_IDS, ids.joinToString(","))
        }
        normalized.upcoming.forEach { reminder ->
            editor
                .putInt(reminderKey(reminder.id, FIELD_OFFSET), reminder.offsetDays)
                .putInt(reminderKey(reminder.id, FIELD_HOUR), reminder.hour)
                .putInt(reminderKey(reminder.id, FIELD_MINUTE), reminder.minute)
                .putBoolean(reminderKey(reminder.id, FIELD_ENABLED), reminder.enabled)
                .putString(reminderKey(reminder.id, FIELD_LABEL), reminder.label)
        }

        val maxId = normalized.upcoming.maxOfOrNull { it.id } ?: 0L
        val nextId = maxOf(preferences.getLong(KEY_NEXT_UPCOMING_ID, 1L), maxId + 1L)
        editor.putLong(KEY_NEXT_UPCOMING_ID, nextId)

        return editor.commit()
    }

    private fun parseIds(value: String?): List<Long> =
        value.orEmpty()
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .distinct()

    private fun reminderKey(id: Long, field: String): String =
        "reminder_upcoming_${id}_$field"

    private companion object {
        const val PREFERENCES_NAME = "thaleia_settings"
        const val KEY_SKIN = "app_skin"
        const val KEY_UPDATE_CHECKS_ENABLED = "update_checks_enabled"
        const val KEY_LAST_UPDATE_CHECK_DAY = "last_update_check_day"
        const val NOT_CHECKED = -1L
        const val REMINDER_VERSION = 2
        const val KEY_REMINDER_VERSION = "reminder_settings_version"
        const val KEY_DAILY_ENABLED = "reminder_daily_enabled_v2"
        const val KEY_DAILY_HOUR = "reminder_daily_hour"
        const val KEY_DAILY_MINUTE = "reminder_daily_minute"
        const val KEY_SHOW_DETAILS = "reminder_show_details_on_lock_screen"
        const val KEY_PAUSE_TRACKING = "reminder_pause_tracking"
        const val KEY_UPCOMING_IDS = "reminder_upcoming_ids"
        const val KEY_NEXT_UPCOMING_ID = "reminder_next_upcoming_id"
        const val DEFAULT_HOUR = 9
        const val DEFAULT_MINUTE = 0
        const val DEFAULT_UPCOMING_OFFSET = -1
        const val FIELD_OFFSET = "offset"
        const val FIELD_HOUR = "hour"
        const val FIELD_MINUTE = "minute"
        const val FIELD_ENABLED = "enabled"
        const val FIELD_LABEL = "label"
        val REMINDER_FIELDS = listOf(
            FIELD_OFFSET,
            FIELD_HOUR,
            FIELD_MINUTE,
            FIELD_ENABLED,
            FIELD_LABEL,
        )
    }
}

interface ReminderScheduler {
    suspend fun reschedule(settings: ReminderSettings, estimateDate: LocalDate?)

    suspend fun cancelAll()
}

object NoOpReminderScheduler : ReminderScheduler {
    override suspend fun reschedule(settings: ReminderSettings, estimateDate: LocalDate?) = Unit

    override suspend fun cancelAll() = Unit
}
