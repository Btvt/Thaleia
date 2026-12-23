package com.paper.thaleia.data

import android.content.Context
import android.content.SharedPreferences
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.DEFAULT_LOG_CATEGORY_ORDER
import com.paper.thaleia.domain.DailyReminder
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LEGACY_REMINDER_KEYS
import com.paper.thaleia.domain.ReminderSettings
import com.paper.thaleia.domain.UpcomingReminder
import com.paper.thaleia.domain.encodeCategoryOrder
import com.paper.thaleia.domain.encodeCustomLogCatalog
import com.paper.thaleia.domain.encodeHiddenCategories
import com.paper.thaleia.domain.migrateLegacyReminderSettings
import com.paper.thaleia.domain.parseCustomLogCatalog
import com.paper.thaleia.domain.normalizeCategoryOrder
import com.paper.thaleia.domain.parseCategoryOrder
import com.paper.thaleia.domain.parseHiddenCategories
import com.paper.thaleia.domain.visibleCategoryOrder
import com.paper.thaleia.domain.normalized
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

class SettingsStore(context: Context) {
    private val preferences = SecurePrefs.settings(context.applicationContext)

    private val _skin = MutableStateFlow(readSkin())
    val skin: StateFlow<AppSkin> = _skin.asStateFlow()

    private val _categoryOrder = MutableStateFlow(readCategoryOrder())
    val categoryOrder: StateFlow<List<LogCategory>> = _categoryOrder.asStateFlow()

    private val _hiddenCategories = MutableStateFlow(readHiddenCategories())
    val hiddenCategories: StateFlow<Set<LogCategory>> = _hiddenCategories.asStateFlow()

    private val _customLogCatalog = MutableStateFlow(readCustomLogCatalog())
    val customLogCatalog: StateFlow<CustomLogCatalog> = _customLogCatalog.asStateFlow()

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == KEY_SKIN) {
                _skin.value = readSkin()
            }
            if (key == null || key == KEY_CATEGORY_ORDER) {
                _categoryOrder.value = readCategoryOrder()
            }
            if (key == null || key == KEY_HIDDEN_CATEGORIES) {
                _hiddenCategories.value = readHiddenCategories()
            }
            if (key == null || key == KEY_CUSTOM_LOG_CATALOG) {
                _customLogCatalog.value = readCustomLogCatalog()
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

    fun loadCategoryOrder(): List<LogCategory> = readCategoryOrder()

    fun saveCategoryOrder(order: List<LogCategory>) {
        val normalized = normalizeCategoryOrder(order)
        preferences.edit().putString(KEY_CATEGORY_ORDER, encodeCategoryOrder(normalized)).apply()
        _categoryOrder.value = normalized
    }

    private fun readCategoryOrder(): List<LogCategory> =
        parseCategoryOrder(preferences.getString(KEY_CATEGORY_ORDER, null))

    fun loadHiddenCategories(): Set<LogCategory> = readHiddenCategories()

    fun saveHiddenCategories(categories: Set<LogCategory>) {
        val normalized = categories.filterTo(mutableSetOf()) { it in LogCategory.entries }
        preferences.edit()
            .putString(KEY_HIDDEN_CATEGORIES, encodeHiddenCategories(normalized))
            .apply()
        _hiddenCategories.value = normalized
    }

    fun loadVisibleCategoryOrder(): List<LogCategory> =
        visibleCategoryOrder(readCategoryOrder(), readHiddenCategories())

    private fun readHiddenCategories(): Set<LogCategory> =
        parseHiddenCategories(preferences.getString(KEY_HIDDEN_CATEGORIES, null))

    fun loadCustomLogCatalog(): CustomLogCatalog = readCustomLogCatalog()

    fun saveCustomLogCatalog(catalog: CustomLogCatalog) {
        preferences.edit()
            .putString(KEY_CUSTOM_LOG_CATALOG, encodeCustomLogCatalog(catalog))
            .apply()
        _customLogCatalog.value = catalog
    }

    private fun readCustomLogCatalog(): CustomLogCatalog =
        parseCustomLogCatalog(preferences.getString(KEY_CUSTOM_LOG_CATALOG, null))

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

    fun loadCycleDurationSettings(): CycleDurationSettings = CycleDurationSettings(
        cycleLengthDays = readOptionalInt(KEY_CYCLE_LENGTH_DAYS),
        periodDurationDays = readOptionalInt(KEY_PERIOD_DURATION_DAYS),
        follicularPhaseDays = readOptionalInt(KEY_FOLLICULAR_PHASE_DAYS),
        ovulatoryPhaseDays = readOptionalInt(KEY_OVULATORY_PHASE_DAYS),
        lutealPhaseDays = readOptionalInt(KEY_LUTEAL_PHASE_DAYS),
    ).sanitized()

    fun saveCycleDurationSettings(settings: CycleDurationSettings) {
        val sanitized = settings.sanitized()
        preferences.edit().apply {
            putOptionalInt(KEY_CYCLE_LENGTH_DAYS, sanitized.cycleLengthDays)
            putOptionalInt(KEY_PERIOD_DURATION_DAYS, sanitized.periodDurationDays)
            putOptionalInt(KEY_FOLLICULAR_PHASE_DAYS, sanitized.follicularPhaseDays)
            putOptionalInt(KEY_OVULATORY_PHASE_DAYS, sanitized.ovulatoryPhaseDays)
            putOptionalInt(KEY_LUTEAL_PHASE_DAYS, sanitized.lutealPhaseDays)
        }.apply()
    }

    fun loadShowCycleDayNumbers(): Boolean =
        preferences.getBoolean(KEY_SHOW_CYCLE_DAY_NUMBERS, false)

    fun saveShowCycleDayNumbers(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_SHOW_CYCLE_DAY_NUMBERS, enabled).apply()
    }

    private fun readOptionalInt(key: String): Int? =
        preferences.getInt(key, NOT_SET).takeIf { it != NOT_SET }

    private fun SharedPreferences.Editor.putOptionalInt(key: String, value: Int?): SharedPreferences.Editor {
        if (value == null) remove(key) else putInt(key, value)
        return this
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
        _skin.value = AppSkin.DEFAULT
        _categoryOrder.value = DEFAULT_LOG_CATEGORY_ORDER
        _hiddenCategories.value = emptySet()
        _customLogCatalog.value = CustomLogCatalog()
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
        const val KEY_SKIN = "app_skin"
        const val KEY_CATEGORY_ORDER = "category_order"
        const val KEY_HIDDEN_CATEGORIES = "hidden_categories"
        const val KEY_CUSTOM_LOG_CATALOG = "custom_log_catalog"
        const val KEY_UPDATE_CHECKS_ENABLED = "update_checks_enabled"
        const val KEY_LAST_UPDATE_CHECK_DAY = "last_update_check_day"
        const val NOT_CHECKED = -1L
        const val NOT_SET = -1
        const val KEY_CYCLE_LENGTH_DAYS = "cycle_length_days"
        const val KEY_PERIOD_DURATION_DAYS = "period_duration_days"
        const val KEY_FOLLICULAR_PHASE_DAYS = "follicular_phase_days"
        const val KEY_OVULATORY_PHASE_DAYS = "ovulatory_phase_days"
        const val KEY_LUTEAL_PHASE_DAYS = "luteal_phase_days"
        const val KEY_SHOW_CYCLE_DAY_NUMBERS = "show_cycle_day_numbers"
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
