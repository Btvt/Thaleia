package com.paper.thaleia.data

import android.content.Context
import android.content.SharedPreferences
import com.paper.thaleia.R
import com.paper.thaleia.domain.AutoLockTimeout
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.DEFAULT_PROFILE_ID
import com.paper.thaleia.domain.Profile
import com.paper.thaleia.domain.MAX_PROFILE_NAME_LENGTH
import com.paper.thaleia.domain.randomAvatarSeed
import com.paper.thaleia.domain.DEFAULT_PREGNANCY_PHASE_END_WEEKS
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.DEFAULT_HIDDEN_CATEGORIES
import com.paper.thaleia.domain.DEFAULT_HIDDEN_BUILT_IN_LABELS
import com.paper.thaleia.domain.DEFAULT_LOG_CATEGORY_ORDER
import com.paper.thaleia.domain.DailyReminder
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LEGACY_REMINDER_KEYS
import com.paper.thaleia.domain.ReminderSettings
import com.paper.thaleia.domain.UpcomingReminder
import com.paper.thaleia.domain.PregnancyAppointment
import com.paper.thaleia.domain.PregnancyLogEntry
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.PrivacySettings
import com.paper.thaleia.domain.ReproductiveEvent
import com.paper.thaleia.domain.ReproductiveEventType
import com.paper.thaleia.domain.StoredDocument
import com.paper.thaleia.domain.normalizeReproductiveEvents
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime

class SettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = SecurePrefs.settings(appContext)

    private val initialProfileState = loadOrCreateProfiles()

    private val _profiles = MutableStateFlow(initialProfileState.first)
    val profiles: StateFlow<List<Profile>> = _profiles.asStateFlow()

    private val _activeProfileId = MutableStateFlow(initialProfileState.second)
    val activeProfileId: StateFlow<String> = _activeProfileId.asStateFlow()

    private val _profileSetupDone = MutableStateFlow(readProfileSetupDone())
    val profileSetupDone: StateFlow<Boolean> = _profileSetupDone.asStateFlow()

    private val _profileChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val profileChanges: SharedFlow<Unit> = _profileChanges.asSharedFlow()

    private fun profileKeyPrefix(profileId: String): String = "p_${profileId}_"

    private fun prefKey(key: String, profileId: String? = null): String =
        profileKeyPrefix(profileId ?: _activeProfileId.value) + key

    private val _skin = MutableStateFlow(readSkin())
    val skin: StateFlow<AppSkin> = _skin.asStateFlow()

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _textSize = MutableStateFlow(readTextSize())
    val textSize: StateFlow<AppTextSize> = _textSize.asStateFlow()

    private val _autoBackupFrequency = MutableStateFlow(readAutoBackupFrequency())
    val autoBackupFrequency: StateFlow<AutoBackupFrequency> = _autoBackupFrequency.asStateFlow()

    private val _categoryOrder = MutableStateFlow(readCategoryOrder())
    val categoryOrder: StateFlow<List<LogCategory>> = _categoryOrder.asStateFlow()

    private val _hiddenCategories = MutableStateFlow(readHiddenCategories())
    val hiddenCategories: StateFlow<Set<LogCategory>> = _hiddenCategories.asStateFlow()

    private val _customLogCatalog = MutableStateFlow(readCustomLogCatalog())
    val customLogCatalog: StateFlow<CustomLogCatalog> = _customLogCatalog.asStateFlow()

    private val _privacy = MutableStateFlow(readPrivacySettings())
    val privacy: StateFlow<PrivacySettings> = _privacy.asStateFlow()

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == KEY_SKIN) {
                _skin.value = readSkin()
            }
            if (key == null || key == KEY_THEME_MODE) {
                _themeMode.value = readThemeMode()
            }
            if (key == null || key == KEY_TEXT_SIZE) {
                _textSize.value = readTextSize()
            }
            if (key == null || key == KEY_AUTO_BACKUP_FREQUENCY) {
                _autoBackupFrequency.value = readAutoBackupFrequency()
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
            if (key == null || key == KEY_PRIVACY_SETTINGS) {
                _privacy.value = readPrivacySettings()
            }
            if (key == null || key == KEY_PROFILES) {
                val stored = readProfiles()
                if (stored.isNotEmpty()) _profiles.value = stored
            }
            if (key == null || key == KEY_ACTIVE_PROFILE) {
                val stored = preferences.getString(KEY_ACTIVE_PROFILE, null)
                if (stored != null && _profiles.value.any { it.id == stored }) {
                    _activeProfileId.value = stored
                }
            }
            if (key == null || key == KEY_PROFILE_SETUP_DONE) {
                _profileSetupDone.value = readProfileSetupDone()
            }
        }

    init {
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

    fun activeProfile(): Profile =
        _profiles.value.firstOrNull { it.id == _activeProfileId.value } ?: _profiles.value.first()

    private fun readProfileSetupDone(): Boolean =
        preferences.getBoolean(KEY_PROFILE_SETUP_DONE, false)

    /** Marks that the user registered a profile on first start or after an update. */
    fun completeProfileSetup() {
        preferences.edit().putBoolean(KEY_PROFILE_SETUP_DONE, true).apply()
        _profileSetupDone.value = true
    }

    private fun defaultProfileName(): String = appContext.getString(R.string.profile_default_name)

    private fun loadOrCreateProfiles(): Pair<List<Profile>, String> {
        val stored = readProfiles()
        if (stored.isNotEmpty()) {
            val storedActive = preferences.getString(KEY_ACTIVE_PROFILE, null)
            val active = storedActive?.takeIf { id -> stored.any { it.id == id } } ?: stored.first().id
            return stored to active
        }
        val defaultProfile = Profile(
            id = DEFAULT_PROFILE_ID,
            name = defaultProfileName(),
            avatarSeed = randomAvatarSeed(),
        )
        migrateUnscopedKeysTo(DEFAULT_PROFILE_ID)
        preferences.edit()
            .putString(KEY_PROFILES, encodeProfiles(listOf(defaultProfile)))
            .putString(KEY_ACTIVE_PROFILE, defaultProfile.id)
            .commit()
        return listOf(defaultProfile) to defaultProfile.id
    }

    /** Moves settings saved before profiles existed into the default profile. */
    private fun migrateUnscopedKeysTo(profileId: String) {
        val editor = preferences.edit()
        val prefix = profileKeyPrefix(profileId)
        preferences.all.forEach { (key, value) ->
            if (key in GLOBAL_KEYS || key.startsWith(prefix)) return@forEach
            if (key.startsWith("p_") && key.substringAfter("p_").substringBefore('_').toIntOrNull() != null) {
                return@forEach
            }
            val target = prefix + key
            when (value) {
                is String -> editor.putString(target, value)
                is Int -> editor.putInt(target, value)
                is Long -> editor.putLong(target, value)
                is Float -> editor.putFloat(target, value)
                is Boolean -> editor.putBoolean(target, value)
                is Set<*> -> editor.putStringSet(target, value.filterIsInstance<String>().toSet())
                else -> return@forEach
            }
            editor.remove(key)
        }
        editor.commit()
    }

    private fun readProfiles(): List<Profile> {
        val raw = preferences.getString(KEY_PROFILES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val id = json.optString("id")
                if (id.isBlank()) return@mapNotNull null
                Profile(
                    id = id,
                    name = json.optString("name").ifBlank { defaultProfileName() },
                    avatarSeed = json.optInt("avatarSeed", 0),
                    photoFileName = json.optString("photoFileName").takeIf {
                        it.isNotBlank() && it != "null"
                    },
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeProfiles(profiles: List<Profile>): String {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(
                JSONObject()
                    .put("id", profile.id)
                    .put("name", profile.name)
                    .put("avatarSeed", profile.avatarSeed)
                    .put("photoFileName", profile.photoFileName ?: JSONObject.NULL),
            )
        }
        return array.toString()
    }

    private fun saveProfiles(profiles: List<Profile>) {
        _profiles.value = profiles
        preferences.edit().putString(KEY_PROFILES, encodeProfiles(profiles)).apply()
    }

    fun createProfile(
        name: String,
        avatarSeed: Int = randomAvatarSeed(),
        photoFileName: String? = null,
    ): Profile {
        val profiles = _profiles.value
        val nextNumber = (profiles.mapNotNull { it.id.removePrefix("p").toIntOrNull() }.maxOrNull() ?: 0) + 1
        val profile = Profile(
            id = "p$nextNumber",
            name = name.trim().take(MAX_PROFILE_NAME_LENGTH).ifBlank { defaultProfileName() },
            avatarSeed = avatarSeed,
            photoFileName = photoFileName,
        )
        saveProfiles(profiles + profile)
        return profile
    }

    fun updateProfile(profile: Profile) {
        saveProfiles(_profiles.value.map { if (it.id == profile.id) profile else it })
    }

    fun activateProfile(id: String) {
        if (id == _activeProfileId.value) return
        if (_profiles.value.none { it.id == id }) return
        _activeProfileId.value = id
        preferences.edit().putString(KEY_ACTIVE_PROFILE, id).apply()
        reloadProfileFlows()
        notifyProfileChanged()
    }

    /** Deletes the profile settings and its photo. Day entries are removed by the repository. */
    fun deleteProfile(id: String) {
        val deleted = _profiles.value.firstOrNull { it.id == id } ?: return
        deleted.photoFileName?.let { ProfileAvatarStore(appContext).delete(it) }
        val editor = preferences.edit()
        preferences.all.keys
            .filter { it.startsWith(profileKeyPrefix(id)) }
            .forEach(editor::remove)
        val remaining = _profiles.value.filterNot { it.id == id }
        if (remaining.isEmpty()) {
            val fresh = Profile(
                id = DEFAULT_PROFILE_ID,
                name = defaultProfileName(),
                avatarSeed = randomAvatarSeed(),
            )
            _profiles.value = listOf(fresh)
            _activeProfileId.value = fresh.id
            editor.putString(KEY_PROFILES, encodeProfiles(listOf(fresh)))
            editor.putString(KEY_ACTIVE_PROFILE, fresh.id)
            editor.remove(KEY_PROFILE_SETUP_DONE)
            _profileSetupDone.value = false
        } else {
            _profiles.value = remaining
            if (_activeProfileId.value == id) {
                _activeProfileId.value = remaining.first().id
            }
            editor.putString(KEY_PROFILES, encodeProfiles(remaining))
            editor.putString(KEY_ACTIVE_PROFILE, _activeProfileId.value)
        }
        editor.apply()
        reloadProfileFlows()
        notifyProfileChanged()
    }

    private fun reloadProfileFlows() {
        _categoryOrder.value = readCategoryOrder()
        _hiddenCategories.value = readHiddenCategories()
        _customLogCatalog.value = readCustomLogCatalog()
    }

    private fun notifyProfileChanged() {
        _profileChanges.tryEmit(Unit)
    }

    fun loadSkin(): AppSkin = readSkin()

    fun saveSkin(skin: AppSkin) {
        preferences.edit().putString(KEY_SKIN, skin.storageKey).apply()
        _skin.value = skin
    }

    private fun readSkin(): AppSkin =
        AppSkin.fromKey(preferences.getString(KEY_SKIN, null))

    fun loadThemeMode(): AppThemeMode = readThemeMode()

    fun saveThemeMode(mode: AppThemeMode) {
        preferences.edit().putString(KEY_THEME_MODE, mode.storageKey).apply()
        _themeMode.value = mode
    }

    private fun readThemeMode(): AppThemeMode =
        AppThemeMode.fromKey(preferences.getString(KEY_THEME_MODE, null))

    fun loadTextSize(): AppTextSize = readTextSize()

    fun saveTextSize(size: AppTextSize) {
        preferences.edit().putString(KEY_TEXT_SIZE, size.storageKey).apply()
        _textSize.value = size
    }

    private fun readTextSize(): AppTextSize =
        AppTextSize.fromKey(preferences.getString(KEY_TEXT_SIZE, null))

    fun loadAutoBackupFrequency(): AutoBackupFrequency = readAutoBackupFrequency()

    fun saveAutoBackupFrequency(frequency: AutoBackupFrequency) {
        preferences.edit().putString(KEY_AUTO_BACKUP_FREQUENCY, frequency.storageKey).apply()
        _autoBackupFrequency.value = frequency
    }

    private fun readAutoBackupFrequency(): AutoBackupFrequency =
        AutoBackupFrequency.fromKey(preferences.getString(KEY_AUTO_BACKUP_FREQUENCY, null))

    fun loadCategoryOrder(profileId: String? = null): List<LogCategory> = readCategoryOrder(profileId)

    fun saveCategoryOrder(order: List<LogCategory>) {
        val normalized = normalizeCategoryOrder(order)
        preferences.edit().putString(prefKey(KEY_CATEGORY_ORDER), encodeCategoryOrder(normalized)).apply()
        _categoryOrder.value = normalized
    }

    private fun readCategoryOrder(profileId: String? = null): List<LogCategory> =
        parseCategoryOrder(preferences.getString(prefKey(KEY_CATEGORY_ORDER, profileId), null))

    fun loadHiddenCategories(profileId: String? = null): Set<LogCategory> = readHiddenCategories(profileId)

    fun saveHiddenCategories(categories: Set<LogCategory>) {
        val normalized = categories.filterTo(mutableSetOf()) { it in LogCategory.entries }
        preferences.edit()
            .putString(prefKey(KEY_HIDDEN_CATEGORIES), encodeHiddenCategories(normalized))
            .apply()
        _hiddenCategories.value = normalized
    }

    fun loadVisibleCategoryOrder(): List<LogCategory> =
        visibleCategoryOrder(readCategoryOrder(), readHiddenCategories())

    private fun readHiddenCategories(profileId: String? = null): Set<LogCategory> {
        val key = prefKey(KEY_HIDDEN_CATEGORIES, profileId)
        return if (preferences.contains(key)) {
            parseHiddenCategories(preferences.getString(key, null))
        } else {
            DEFAULT_HIDDEN_CATEGORIES
        }
    }

    fun loadCustomLogCatalog(profileId: String? = null): CustomLogCatalog = readCustomLogCatalog(profileId)

    fun saveCustomLogCatalog(catalog: CustomLogCatalog) {
        preferences.edit()
            .putString(prefKey(KEY_CUSTOM_LOG_CATALOG), encodeCustomLogCatalog(catalog))
            .apply()
        _customLogCatalog.value = catalog
    }

    private fun readCustomLogCatalog(profileId: String? = null): CustomLogCatalog {
        val key = prefKey(KEY_CUSTOM_LOG_CATALOG, profileId)
        return if (preferences.contains(key)) {
            parseCustomLogCatalog(preferences.getString(key, null))
        } else {
            CustomLogCatalog(hiddenBuiltInLabels = DEFAULT_HIDDEN_BUILT_IN_LABELS)
        }
    }

    fun loadPrivacySettings(): PrivacySettings = readPrivacySettings()

    fun savePrivacySettings(settings: PrivacySettings) {
        val json = JSONObject()
            .put("appLockEnabled", settings.appLockEnabled)
            .put("biometricEnabled", settings.biometricEnabled)
            .put("pinHash", settings.pinHash ?: JSONObject.NULL)
            .put("autoLockTimeout", settings.autoLockTimeout.key)
            .put("disableScreenshots", settings.disableScreenshots)
        preferences.edit().putString(KEY_PRIVACY_SETTINGS, json.toString()).apply()
        _privacy.value = settings
    }

    private fun readPrivacySettings(): PrivacySettings {
        val raw = preferences.getString(KEY_PRIVACY_SETTINGS, null) ?: return PrivacySettings()
        return try {
            val json = JSONObject(raw)
            PrivacySettings(
                appLockEnabled = json.optBoolean("appLockEnabled", false),
                biometricEnabled = json.optBoolean("biometricEnabled", false),
                pinHash = json.optString("pinHash").takeIf { it.isNotBlank() && it != "null" },
                autoLockTimeout = AutoLockTimeout.fromKey(json.optString("autoLockTimeout")),
                disableScreenshots = json.optBoolean("disableScreenshots", false),
            )
        } catch (_: Exception) {
            PrivacySettings()
        }
    }

    fun hasUpdateCheckConsent(): Boolean = preferences.contains(KEY_UPDATE_CHECKS_ENABLED)

    fun loadUpdateChecksEnabled(): Boolean =
        preferences.getBoolean(KEY_UPDATE_CHECKS_ENABLED, false)

    fun saveUpdateChecksEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_UPDATE_CHECKS_ENABLED, enabled).apply()
    }

    fun hasExistingInstallSettings(): Boolean = preferences.all.isNotEmpty()

    fun lastSeenWhatsNewVersion(): String? =
        preferences.getString(KEY_WHATS_NEW_SEEN_VERSION, null)

    fun saveLastSeenWhatsNewVersion(version: String) {
        preferences.edit().putString(KEY_WHATS_NEW_SEEN_VERSION, version).apply()
    }

    fun lastUpdateCheckDay(): Long? {
        val day = preferences.getLong(KEY_LAST_UPDATE_CHECK_DAY, NOT_CHECKED)
        return day.takeIf { it != NOT_CHECKED }
    }

    fun setLastUpdateCheckDay(day: Long) {
        preferences.edit().putLong(KEY_LAST_UPDATE_CHECK_DAY, day).apply()
    }

    fun loadCycleDurationSettings(profileId: String? = null): CycleDurationSettings = CycleDurationSettings(
        cycleLengthDays = readOptionalInt(KEY_CYCLE_LENGTH_DAYS, profileId),
        periodDurationDays = readOptionalInt(KEY_PERIOD_DURATION_DAYS, profileId),
        follicularPhaseDays = readOptionalInt(KEY_FOLLICULAR_PHASE_DAYS, profileId),
        ovulatoryPhaseDays = readOptionalInt(KEY_OVULATORY_PHASE_DAYS, profileId),
        lutealPhaseDays = readOptionalInt(KEY_LUTEAL_PHASE_DAYS, profileId),
    ).sanitized()

    fun saveCycleDurationSettings(settings: CycleDurationSettings) {
        val sanitized = settings.sanitized()
        preferences.edit().apply {
            putOptionalInt(prefKey(KEY_CYCLE_LENGTH_DAYS), sanitized.cycleLengthDays)
            putOptionalInt(prefKey(KEY_PERIOD_DURATION_DAYS), sanitized.periodDurationDays)
            putOptionalInt(prefKey(KEY_FOLLICULAR_PHASE_DAYS), sanitized.follicularPhaseDays)
            putOptionalInt(prefKey(KEY_OVULATORY_PHASE_DAYS), sanitized.ovulatoryPhaseDays)
            putOptionalInt(prefKey(KEY_LUTEAL_PHASE_DAYS), sanitized.lutealPhaseDays)
        }.apply()
    }

    fun loadManualCyclePhase(profileId: String? = null): com.paper.thaleia.domain.CyclePhase? {
        val raw = preferences.getString(prefKey(KEY_MANUAL_CYCLE_PHASE, profileId), null) ?: return null
        return runCatching { com.paper.thaleia.domain.CyclePhase.valueOf(raw) }.getOrNull()
    }

    fun saveManualCyclePhase(phase: com.paper.thaleia.domain.CyclePhase?) {
        if (phase == null) {
            preferences.edit().remove(prefKey(KEY_MANUAL_CYCLE_PHASE)).apply()
        } else {
            preferences.edit().putString(prefKey(KEY_MANUAL_CYCLE_PHASE), phase.name).apply()
        }
    }

    fun loadPartnerExpectedPeriod(profileId: String? = null): LocalDate? =
        preferences.getString(prefKey(KEY_PARTNER_EXPECTED_PERIOD, profileId), null)?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }

    fun savePartnerExpectedPeriod(date: LocalDate?) {
        if (date == null) {
            preferences.edit().remove(prefKey(KEY_PARTNER_EXPECTED_PERIOD)).apply()
        } else {
            preferences.edit().putString(prefKey(KEY_PARTNER_EXPECTED_PERIOD), date.toString()).apply()
        }
    }

    fun loadShowCycleDayNumbers(profileId: String? = null): Boolean =
        preferences.getBoolean(prefKey(KEY_SHOW_CYCLE_DAY_NUMBERS, profileId), false)

    fun saveShowCycleDayNumbers(enabled: Boolean) {
        preferences.edit().putBoolean(prefKey(KEY_SHOW_CYCLE_DAY_NUMBERS), enabled).apply()
    }

    fun loadShowFertileWindow(profileId: String? = null): Boolean =
        preferences.getBoolean(prefKey(KEY_SHOW_FERTILE_WINDOW, profileId), true)

    fun saveShowFertileWindow(enabled: Boolean) {
        preferences.edit().putBoolean(prefKey(KEY_SHOW_FERTILE_WINDOW), enabled).apply()
    }

    fun loadPredictionsEnabled(profileId: String? = null): Boolean =
        preferences.getBoolean(prefKey(KEY_PREDICTIONS_ENABLED, profileId), true)

    fun savePredictionsEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(prefKey(KEY_PREDICTIONS_ENABLED), enabled).apply()
    }

    fun loadReproductiveEvents(profileId: String? = null): List<ReproductiveEvent> {
        val raw = preferences.getString(prefKey(KEY_REPRODUCTIVE_EVENTS, profileId), null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val type = ReproductiveEventType.fromKey(json.optString("type"))
                    ?: return@mapNotNull null
                val start = json.optString("startDate").takeIf { it.isNotBlank() }?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                } ?: return@mapNotNull null
                val end = json.optString("endDate").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ReproductiveEvent(
                    id = json.optLong("id"),
                    type = type,
                    startDate = start,
                    endDate = end,
                    note = json.optString("note"),
                )
            }.let(::normalizeReproductiveEvents)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveReproductiveEvents(events: List<ReproductiveEvent>) {
        val array = JSONArray()
        events.forEach { event ->
            val json = JSONObject()
                .put("id", event.id)
                .put("type", event.type.key)
                .put("startDate", event.startDate.toString())
                .put("endDate", event.endDate?.toString() ?: JSONObject.NULL)
                .put("note", event.note)
            array.put(json)
        }
        preferences.edit().putString(prefKey(KEY_REPRODUCTIVE_EVENTS), array.toString()).apply()
    }

    fun allocateReproductiveEventId(): Long {
        val nextId = preferences.getLong(KEY_NEXT_REPRODUCTIVE_EVENT_ID, 1L)
        preferences.edit().putLong(KEY_NEXT_REPRODUCTIVE_EVENT_ID, nextId + 1L).apply()
        return nextId
    }

    fun loadDocuments(profileId: String? = null): List<StoredDocument> {
        val raw = preferences.getString(prefKey(KEY_DOCUMENTS, profileId), null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val id = json.optLong("id")
                val name = json.optString("name")
                val storedPath = json.optString("storedPath")
                if (id <= 0L || name.isBlank() || storedPath.isBlank()) return@mapNotNull null
                StoredDocument(
                    id = id,
                    name = name,
                    mimeType = json.optString("mimeType", "application/octet-stream"),
                    storedPath = storedPath,
                    date = json.optString("date").takeIf { it.isNotBlank() && it != "null" }
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    description = json.optString("description"),
                )
            }.sortedWith(compareByDescending<StoredDocument> { it.date }.thenByDescending { it.id })
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDocuments(documents: List<StoredDocument>) {
        val array = JSONArray()
        documents.forEach { document ->
            val json = JSONObject()
                .put("id", document.id)
                .put("name", document.name)
                .put("mimeType", document.mimeType)
                .put("storedPath", document.storedPath)
                .put("date", document.date?.toString() ?: JSONObject.NULL)
                .put("description", document.description)
            array.put(json)
        }
        preferences.edit().putString(prefKey(KEY_DOCUMENTS), array.toString()).apply()
    }

    fun allocateDocumentId(): Long {
        val nextId = preferences.getLong(KEY_NEXT_DOCUMENT_ID, 1L)
        preferences.edit().putLong(KEY_NEXT_DOCUMENT_ID, nextId + 1L).apply()
        return nextId
    }

    fun encodePregnancyState(state: PregnancyState): String = JSONObject()
        .put("active", state.active)
        .put("dueDate", state.dueDate?.toString() ?: JSONObject.NULL)
        .put("startDate", state.startDate?.toString() ?: JSONObject.NULL)
        .put("termWeeks", state.termWeeks)
        .put("startedOn", state.startedOn?.toString() ?: JSONObject.NULL)
        .put("endedOn", state.endedOn?.toString() ?: JSONObject.NULL)
        .put("previousPauseTracking", state.previousPauseTracking)
        .put("babyName", state.babyName)
        .put("autoAdvancePhase", state.autoAdvancePhase)
        .put("manualPhaseIndex", state.manualPhaseIndex)
        .put("phaseEndWeeks", JSONArray(state.phaseEndWeeks))
        .toString()

    fun decodePregnancyState(raw: String?): PregnancyState {
        if (raw.isNullOrBlank()) return PregnancyState()
        return try {
            val json = JSONObject(raw)
            PregnancyState(
                active = json.optBoolean("active", false),
                dueDate = json.optString("dueDate").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                startDate = json.optString("startDate").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                termWeeks = json.optInt("termWeeks", 41),
                startedOn = json.optString("startedOn").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                endedOn = json.optString("endedOn").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                previousPauseTracking = json.optBoolean("previousPauseTracking", false),
                babyName = json.optString("babyName"),
                autoAdvancePhase = json.optBoolean("autoAdvancePhase", true),
                manualPhaseIndex = json.optInt("manualPhaseIndex", 0),
                phaseEndWeeks = json.optJSONArray("phaseEndWeeks")?.let { array ->
                    (0 until array.length()).map { array.optInt(it) }
                } ?: DEFAULT_PREGNANCY_PHASE_END_WEEKS,
            )
        } catch (_: Exception) {
            PregnancyState()
        }
    }

    fun loadPregnancyState(profileId: String? = null): PregnancyState =
        decodePregnancyState(preferences.getString(prefKey(KEY_PREGNANCY_STATE, profileId), null))

    fun savePregnancyState(state: PregnancyState) {
        preferences.edit().putString(prefKey(KEY_PREGNANCY_STATE), encodePregnancyState(state)).commit()
    }

    fun encodePregnancyLogs(logs: List<PregnancyLogEntry>): String {
        val array = JSONArray()
        logs.forEach { entry ->
            val json = JSONObject()
                .put("date", entry.date.toString())
                .put("symptoms", entry.symptoms)
                .put("weightKg", entry.weightKg?.toDouble() ?: JSONObject.NULL)
                .put("note", entry.note)
            array.put(json)
        }
        return array.toString()
    }

    fun decodePregnancyLogs(raw: String?): List<PregnancyLogEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val date = json.optString("date").takeIf { it.isNotBlank() }?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                } ?: return@mapNotNull null
                PregnancyLogEntry(
                    date = date,
                    symptoms = json.optString("symptoms"),
                    weightKg = if (json.has("weightKg") && !json.isNull("weightKg")) {
                        json.optDouble("weightKg").toFloat()
                    } else {
                        null
                    },
                    note = json.optString("note"),
                )
            }.sortedBy { it.date }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadPregnancyLogs(profileId: String? = null): List<PregnancyLogEntry> =
        decodePregnancyLogs(preferences.getString(prefKey(KEY_PREGNANCY_LOGS, profileId), null))

    fun savePregnancyLogs(logs: List<PregnancyLogEntry>) {
        preferences.edit().putString(prefKey(KEY_PREGNANCY_LOGS), encodePregnancyLogs(logs)).apply()
    }

    fun encodePregnancyAppointments(appointments: List<PregnancyAppointment>): String {
        val array = JSONArray()
        appointments.forEach { appointment ->
            val json = JSONObject()
                .put("id", appointment.id)
                .put("title", appointment.title)
                .put("date", appointment.date.toString())
                .put("time", appointment.time.toString())
                .put("reminder", appointment.reminder)
            array.put(json)
        }
        return array.toString()
    }

    fun decodePregnancyAppointments(raw: String?): List<PregnancyAppointment> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val date = json.optString("date").takeIf { it.isNotBlank() }?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                } ?: return@mapNotNull null
                val time = runCatching { LocalTime.parse(json.optString("time", "09:00")) }
                    .getOrDefault(LocalTime.of(9, 0))
                PregnancyAppointment(
                    id = json.optLong("id"),
                    title = json.optString("title"),
                    date = date,
                    time = time,
                    reminder = json.optBoolean("reminder", true),
                )
            }.sortedWith(compareBy({ it.date }, { it.time }))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadPregnancyAppointments(profileId: String? = null): List<PregnancyAppointment> =
        decodePregnancyAppointments(preferences.getString(prefKey(KEY_PREGNANCY_APPOINTMENTS, profileId), null))

    fun savePregnancyAppointments(appointments: List<PregnancyAppointment>) {
        preferences.edit()
            .putString(prefKey(KEY_PREGNANCY_APPOINTMENTS), encodePregnancyAppointments(appointments))
            .apply()
    }

    fun allocatePregnancyAppointmentId(): Long {
        val nextId = preferences.getLong(KEY_NEXT_PREGNANCY_APPOINTMENT_ID, 1L)
        preferences.edit().putLong(KEY_NEXT_PREGNANCY_APPOINTMENT_ID, nextId + 1L).apply()
        return nextId
    }

    private fun readOptionalInt(key: String, profileId: String? = null): Int? =
        preferences.getInt(prefKey(key, profileId), NOT_SET).takeIf { it != NOT_SET }

    private fun SharedPreferences.Editor.putOptionalInt(key: String, value: Int?): SharedPreferences.Editor {
        if (value == null) remove(key) else putInt(key, value)
        return this
    }

    fun loadReminderSettings(profileId: String? = null): ReminderSettings {
        if (profileId != null) return readReminderSettings(profileId)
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
        val freshProfile = Profile(
            id = DEFAULT_PROFILE_ID,
            name = defaultProfileName(),
            avatarSeed = randomAvatarSeed(),
        )
        withContext(Dispatchers.IO) {
            val editor = preferences.edit().clear()
            editor
                .putString(KEY_PROFILES, encodeProfiles(listOf(freshProfile)))
                .putString(KEY_ACTIVE_PROFILE, freshProfile.id)
            if (!editor.commit()) {
                throw IOException("Could not clear settings")
            }
        }
        _profiles.value = listOf(freshProfile)
        _activeProfileId.value = freshProfile.id
        _skin.value = AppSkin.DEFAULT
        _themeMode.value = AppThemeMode.DEFAULT
        _textSize.value = AppTextSize.DEFAULT
        _autoBackupFrequency.value = AutoBackupFrequency.DEFAULT
        _categoryOrder.value = DEFAULT_LOG_CATEGORY_ORDER
        _hiddenCategories.value = DEFAULT_HIDDEN_CATEGORIES
        _customLogCatalog.value = CustomLogCatalog(hiddenBuiltInLabels = DEFAULT_HIDDEN_BUILT_IN_LABELS)
        _privacy.value = PrivacySettings()
        _profileSetupDone.value = false
    }

    private fun readReminderSettings(profileId: String? = null): ReminderSettings {
        val daily = DailyReminder(
            enabled = preferences.getBoolean(prefKey(KEY_DAILY_ENABLED, profileId), false),
            hour = preferences.getInt(prefKey(KEY_DAILY_HOUR, profileId), DEFAULT_HOUR),
            minute = preferences.getInt(prefKey(KEY_DAILY_MINUTE, profileId), DEFAULT_MINUTE),
        )
        val ids = parseIds(preferences.getString(prefKey(KEY_UPCOMING_IDS, profileId), null))
        val upcoming = ids.mapNotNull { id ->
            if (!preferences.contains(prefKey(reminderKey(id, FIELD_OFFSET), profileId))) {
                return@mapNotNull null
            }
            UpcomingReminder(
                id = id,
                offsetDays = preferences.getInt(
                    prefKey(reminderKey(id, FIELD_OFFSET), profileId),
                    DEFAULT_UPCOMING_OFFSET,
                ),
                hour = preferences.getInt(prefKey(reminderKey(id, FIELD_HOUR), profileId), DEFAULT_HOUR),
                minute = preferences.getInt(prefKey(reminderKey(id, FIELD_MINUTE), profileId), DEFAULT_MINUTE),
                enabled = preferences.getBoolean(prefKey(reminderKey(id, FIELD_ENABLED), profileId), true),
                label = preferences.getString(prefKey(reminderKey(id, FIELD_LABEL), profileId), "").orEmpty(),
            )
        }
        return ReminderSettings(
            daily = daily,
            upcoming = upcoming,
            showDetailsOnLockScreen = preferences.getBoolean(prefKey(KEY_SHOW_DETAILS, profileId), false),
            pauseTracking = preferences.getBoolean(prefKey(KEY_PAUSE_TRACKING, profileId), false),
        ).normalized()
    }

    private fun writeReminderSettings(settings: ReminderSettings): Boolean {
        val normalized = settings.normalized()
        val editor = preferences.edit()
        val oldIds = parseIds(preferences.getString(prefKey(KEY_UPCOMING_IDS), null))
        oldIds.forEach { id ->
            REMINDER_FIELDS.forEach { field ->
                editor.remove(prefKey(reminderKey(id, field)))
            }
        }

        editor
            .putInt(KEY_REMINDER_VERSION, REMINDER_VERSION)
            .putBoolean(prefKey(KEY_DAILY_ENABLED), normalized.daily.enabled)
            .putInt(prefKey(KEY_DAILY_HOUR), normalized.daily.hour)
            .putInt(prefKey(KEY_DAILY_MINUTE), normalized.daily.minute)
            .putBoolean(prefKey(KEY_SHOW_DETAILS), normalized.showDetailsOnLockScreen)
            .putBoolean(prefKey(KEY_PAUSE_TRACKING), normalized.pauseTracking)

        val ids = normalized.upcoming.map { it.id }
        if (ids.isEmpty()) {
            editor.remove(prefKey(KEY_UPCOMING_IDS))
        } else {
            editor.putString(prefKey(KEY_UPCOMING_IDS), ids.joinToString(","))
        }
        normalized.upcoming.forEach { reminder ->
            editor
                .putInt(prefKey(reminderKey(reminder.id, FIELD_OFFSET)), reminder.offsetDays)
                .putInt(prefKey(reminderKey(reminder.id, FIELD_HOUR)), reminder.hour)
                .putInt(prefKey(reminderKey(reminder.id, FIELD_MINUTE)), reminder.minute)
                .putBoolean(prefKey(reminderKey(reminder.id, FIELD_ENABLED)), reminder.enabled)
                .putString(prefKey(reminderKey(reminder.id, FIELD_LABEL)), reminder.label)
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
        const val KEY_PROFILES = "profiles"
        const val KEY_ACTIVE_PROFILE = "active_profile_id"
        const val KEY_PROFILE_SETUP_DONE = "profile_setup_done"
        val GLOBAL_KEYS = setOf(
            KEY_PROFILES,
            KEY_ACTIVE_PROFILE,
            "app_skin",
            "app_theme_mode",
            "app_text_size",
            "auto_backup_frequency",
            "privacy_settings",
            "update_checks_enabled",
            "whats_new_seen_version",
            "last_update_check_day",
            "reminder_settings_version",
            "db_passphrase",
            KEY_PROFILE_SETUP_DONE,
        )
        const val KEY_SKIN = "app_skin"
        const val KEY_THEME_MODE = "app_theme_mode"
        const val KEY_TEXT_SIZE = "app_text_size"
        const val KEY_AUTO_BACKUP_FREQUENCY = "auto_backup_frequency"
        const val KEY_CATEGORY_ORDER = "category_order"
        const val KEY_HIDDEN_CATEGORIES = "hidden_categories"
        const val KEY_CUSTOM_LOG_CATALOG = "custom_log_catalog"
        const val KEY_PRIVACY_SETTINGS = "privacy_settings"
        const val KEY_UPDATE_CHECKS_ENABLED = "update_checks_enabled"
        const val KEY_WHATS_NEW_SEEN_VERSION = "whats_new_seen_version"
        const val KEY_LAST_UPDATE_CHECK_DAY = "last_update_check_day"
        const val NOT_CHECKED = -1L
        const val NOT_SET = -1
        const val KEY_CYCLE_LENGTH_DAYS = "cycle_length_days"
        const val KEY_PERIOD_DURATION_DAYS = "period_duration_days"
        const val KEY_FOLLICULAR_PHASE_DAYS = "follicular_phase_days"
        const val KEY_OVULATORY_PHASE_DAYS = "ovulatory_phase_days"
        const val KEY_LUTEAL_PHASE_DAYS = "luteal_phase_days"
        const val KEY_SHOW_CYCLE_DAY_NUMBERS = "show_cycle_day_numbers"
        const val KEY_PARTNER_EXPECTED_PERIOD = "partner_expected_period"
        const val KEY_SHOW_FERTILE_WINDOW = "show_fertile_window"
        const val KEY_PREDICTIONS_ENABLED = "predictions_enabled"
        const val KEY_REPRODUCTIVE_EVENTS = "reproductive_events"
        const val KEY_NEXT_REPRODUCTIVE_EVENT_ID = "reproductive_next_event_id"
        const val KEY_DOCUMENTS = "stored_documents"
        const val KEY_NEXT_DOCUMENT_ID = "documents_next_id"
        const val KEY_MANUAL_CYCLE_PHASE = "manual_cycle_phase"
        const val KEY_PREGNANCY_STATE = "pregnancy_state"
        const val KEY_PREGNANCY_LOGS = "pregnancy_logs"
        const val KEY_PREGNANCY_APPOINTMENTS = "pregnancy_appointments"
        const val KEY_NEXT_PREGNANCY_APPOINTMENT_ID = "pregnancy_next_appointment_id"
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
