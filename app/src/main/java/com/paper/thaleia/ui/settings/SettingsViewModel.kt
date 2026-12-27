package com.paper.thaleia.ui.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.data.AndroidNotificationPermissionChecker
import com.paper.thaleia.data.BackupCrypto
import com.paper.thaleia.data.AppCompatLanguagePreference
import com.paper.thaleia.data.AppLanguage
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.data.AppTextSize
import com.paper.thaleia.data.AppThemeMode
import com.paper.thaleia.data.AutoBackupFrequency
import com.paper.thaleia.data.AutoBackupReadResult
import com.paper.thaleia.data.AutoBackupScheduler
import com.paper.thaleia.data.AutoBackupStore
import com.paper.thaleia.data.SecurePrefs
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.LanguagePreference
import com.paper.thaleia.data.NotificationPermissionChecker
import com.paper.thaleia.data.ProfileAvatarStore
import com.paper.thaleia.data.ReminderScheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.UpdateChecker
import com.paper.thaleia.data.UpdateCheckerProvider
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.AutoLockTimeout
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.DEFAULT_LOG_CATEGORY_ORDER
import com.paper.thaleia.domain.ExportDecodeResult
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.PregnancyAppointment
import com.paper.thaleia.domain.PregnancyLogEntry
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.PrivacySettings
import com.paper.thaleia.domain.ReleaseInfo
import com.paper.thaleia.domain.ReproductiveEvent
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.decodeDataExport
import com.paper.thaleia.domain.decodeImportedData
import com.paper.thaleia.domain.encodeCustomLogCatalog
import com.paper.thaleia.domain.encodeDataCsv
import com.paper.thaleia.domain.encodeDataExport
import com.paper.thaleia.domain.parseCustomLogCatalog
import com.paper.thaleia.domain.isNewerVersion
import com.paper.thaleia.domain.normalizeCategoryOrder
import com.paper.thaleia.domain.createPinHash
import com.paper.thaleia.domain.isValidPin
import com.paper.thaleia.domain.resolvedDayEntries
import com.paper.thaleia.ui.profile.ProfileDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.time.Instant

enum class ExportFormat(val extension: String, val mimeType: String) {
    JSON("json", "application/json"),
    CSV("csv", "text/csv"),
    PDF("pdf", "application/pdf"),
}

data class PendingImport(
    val periodCount: Int,
    val dayLogCount: Int,
    val eventCount: Int = 0,
)

private data class SampleBackupData(
    val entries: List<DayEntry>,
    val reproductiveEvents: List<ReproductiveEvent>,
    val pauseTracking: Boolean,
    val customLogCatalog: CustomLogCatalog,
    val pregnancyState: PregnancyState,
    val pregnancyLogs: List<PregnancyLogEntry>,
    val pregnancyAppointments: List<PregnancyAppointment>,
)

enum class SettingsError {
    EXPORT_FAILED,
    IMPORT_READ_FAILED,
    IMPORT_INVALID_FILE,
    IMPORT_UNSUPPORTED_VERSION,
    IMPORT_FAILED,
    DELETE_FAILED,
    UPDATE_CHECK_FAILED,
    SAMPLE_LOAD_FAILED,
    SAMPLE_RESTORE_FAILED,
    AUTO_BACKUP_UNREADABLE,
}

enum class SettingsMessage {
    EXPORTED,
    IMPORTED,
    DELETED,
    UPDATE_UP_TO_DATE,
    SAMPLE_LOADED,
    ORIGINAL_RESTORED,
}

data class SettingsUiState(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val skin: AppSkin = AppSkin.DEFAULT,
    val themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    val textSize: AppTextSize = AppTextSize.DEFAULT,
    val autoBackupFrequency: AutoBackupFrequency = AutoBackupFrequency.DEFAULT,
    val hasAutoBackup: Boolean = false,
    val autoBackupSavedAt: Long? = null,
    val categoryOrder: List<LogCategory> = DEFAULT_LOG_CATEGORY_ORDER,
    val hiddenCategories: Set<LogCategory> = emptySet(),
    val customCatalog: CustomLogCatalog = CustomLogCatalog(),
    val cycleDurationSettings: CycleDurationSettings = CycleDurationSettings(),
    val showCycleDayNumbers: Boolean = false,
    val showFertileWindow: Boolean = true,
    val showPredictions: Boolean = true,
    val pauseTracking: Boolean = false,
    val privacy: PrivacySettings = PrivacySettings(),
    val showReminderDetailsOnLockScreen: Boolean = false,
    val updateChecksEnabled: Boolean = false,
    val notificationsAllowed: Boolean = true,
    val isBusy: Boolean = false,
    val pendingImport: PendingImport? = null,
    val showImportPassphraseDialog: Boolean = false,
    val importPassphraseError: Boolean = false,
    val showDeleteFirstDialog: Boolean = false,
    val showDeleteTypedDialog: Boolean = false,
    val deleteTypedText: String = "",
    val error: SettingsError? = null,
    val message: SettingsMessage? = null,
    val isCheckingForUpdates: Boolean = false,
    val availableUpdate: ReleaseInfo? = null,
    val debugSampleActive: Boolean = false,
    val activeProfileName: String = "",
    val showNewProfilePrompt: Boolean = false,
)

class SettingsViewModel(
    private val repository: CycleRepository,
    private val contentResolver: ContentResolver,
    private val settingsStore: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val languagePreference: LanguagePreference,
    private val updateChecker: UpdateChecker,
    private val notificationPermission: NotificationPermissionChecker,
    private val debugBackupFile: File,
    private val debugBackupPassphrase: String = "",
    private val autoBackupStore: AutoBackupStore,
    private val appContext: Context,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            language = languagePreference.current(),
            skin = settingsStore.loadSkin(),
            themeMode = settingsStore.loadThemeMode(),
            textSize = settingsStore.loadTextSize(),
            autoBackupFrequency = settingsStore.loadAutoBackupFrequency(),
            hasAutoBackup = autoBackupStore.hasBackup(),
            autoBackupSavedAt = autoBackupStore.lastSavedAtMillis(),
            categoryOrder = settingsStore.loadCategoryOrder(),
            hiddenCategories = settingsStore.loadHiddenCategories(),
            customCatalog = settingsStore.loadCustomLogCatalog(),
            cycleDurationSettings = settingsStore.loadCycleDurationSettings(),
            showCycleDayNumbers = settingsStore.loadShowCycleDayNumbers(),
            showFertileWindow = settingsStore.loadShowFertileWindow(),
            showPredictions = settingsStore.loadPredictionsEnabled(),
            pauseTracking = settingsStore.loadReminderSettings().pauseTracking,
            privacy = settingsStore.loadPrivacySettings(),
            showReminderDetailsOnLockScreen = settingsStore.loadReminderSettings().showDetailsOnLockScreen,
            updateChecksEnabled = settingsStore.loadUpdateChecksEnabled(),
            notificationsAllowed = notificationPermission.isAllowed(),
            debugSampleActive = readDebugSampleActive(),
            activeProfileName = settingsStore.activeProfile().name,
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            AutoBackupStore.changes.collect {
                val hasBackup = withContext(Dispatchers.IO) { autoBackupStore.hasBackup() }
                val savedAt = withContext(Dispatchers.IO) { autoBackupStore.lastSavedAtMillis() }
                _uiState.update { it.copy(hasAutoBackup = hasBackup, autoBackupSavedAt = savedAt) }
            }
        }
    }

    private var pendingExport: ThaleiaExport? = null
    private var pendingEncryptedImport: String? = null

    fun refresh() {
        refreshLanguage()
        val skin = settingsStore.loadSkin()
        val themeMode = settingsStore.loadThemeMode()
        val textSize = settingsStore.loadTextSize()
        val autoBackupFrequency = settingsStore.loadAutoBackupFrequency()
        val hasAutoBackup = autoBackupStore.hasBackup()
        val autoBackupSavedAt = autoBackupStore.lastSavedAtMillis()
        val categoryOrder = settingsStore.loadCategoryOrder()
        val hiddenCategories = settingsStore.loadHiddenCategories()
        val customCatalog = settingsStore.loadCustomLogCatalog()
        val cycleDurationSettings = settingsStore.loadCycleDurationSettings()
        val showCycleDayNumbers = settingsStore.loadShowCycleDayNumbers()
        val showFertileWindow = settingsStore.loadShowFertileWindow()
        val showPredictions = settingsStore.loadPredictionsEnabled()
        val reminders = settingsStore.loadReminderSettings()
        val pauseTracking = reminders.pauseTracking
        val showReminderDetailsOnLockScreen = reminders.showDetailsOnLockScreen
        val privacy = settingsStore.loadPrivacySettings()
        val updateChecksEnabled = settingsStore.loadUpdateChecksEnabled()
        val notificationsAllowed = notificationPermission.isAllowed()
        val debugSampleActive = readDebugSampleActive()
        val activeProfileName = settingsStore.activeProfile().name
        _uiState.update { state ->
            if (
                state.activeProfileName == activeProfileName &&
                state.skin == skin &&
                state.themeMode == themeMode &&
                state.textSize == textSize &&
                state.autoBackupFrequency == autoBackupFrequency &&
                state.hasAutoBackup == hasAutoBackup &&
                state.autoBackupSavedAt == autoBackupSavedAt &&
                state.categoryOrder == categoryOrder &&
                state.hiddenCategories == hiddenCategories &&
                state.customCatalog == customCatalog &&
                state.cycleDurationSettings == cycleDurationSettings &&
                state.showCycleDayNumbers == showCycleDayNumbers &&
                state.showFertileWindow == showFertileWindow &&
                state.showPredictions == showPredictions &&
                state.pauseTracking == pauseTracking &&
                state.privacy == privacy &&
                state.showReminderDetailsOnLockScreen == showReminderDetailsOnLockScreen &&
                state.updateChecksEnabled == updateChecksEnabled &&
                state.notificationsAllowed == notificationsAllowed &&
                state.debugSampleActive == debugSampleActive
            ) {
                state
            } else {
                state.copy(
                    skin = skin,
                    themeMode = themeMode,
                    textSize = textSize,
                    autoBackupFrequency = autoBackupFrequency,
                    hasAutoBackup = hasAutoBackup,
                    autoBackupSavedAt = autoBackupSavedAt,
                    categoryOrder = categoryOrder,
                    hiddenCategories = hiddenCategories,
                    customCatalog = customCatalog,
                    cycleDurationSettings = cycleDurationSettings,
                    showCycleDayNumbers = showCycleDayNumbers,
                    showFertileWindow = showFertileWindow,
                    showPredictions = showPredictions,
                    pauseTracking = pauseTracking,
                    privacy = privacy,
                    showReminderDetailsOnLockScreen = showReminderDetailsOnLockScreen,
                    updateChecksEnabled = updateChecksEnabled,
                    notificationsAllowed = notificationsAllowed,
                    debugSampleActive = debugSampleActive,
                    activeProfileName = activeProfileName,
                )
            }
        }
    }

    fun refreshLanguage() {
        val current = languagePreference.current()
        if (_uiState.value.language != current) {
            _uiState.update { it.copy(language = current) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        if (_uiState.value.language == language) return
        _uiState.update { it.copy(language = language) }
        languagePreference.set(language)
    }

    fun setSkin(skin: AppSkin) {
        if (_uiState.value.skin == skin) return
        _uiState.update { it.copy(skin = skin) }
        settingsStore.saveSkin(skin)
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (_uiState.value.themeMode == mode) return
        _uiState.update { it.copy(themeMode = mode) }
        settingsStore.saveThemeMode(mode)
    }

    fun setTextSize(size: AppTextSize) {
        if (_uiState.value.textSize == size) return
        _uiState.update { it.copy(textSize = size) }
        settingsStore.saveTextSize(size)
    }

    fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
        if (_uiState.value.autoBackupFrequency == frequency) return
        _uiState.update { it.copy(autoBackupFrequency = frequency) }
        settingsStore.saveAutoBackupFrequency(frequency)
        viewModelScope.launch {
            AutoBackupScheduler.apply(appContext, frequency)
        }
    }

    /** Loads the newest automatic backup and opens the usual import confirmation. */
    fun restoreLatestAutoBackup() {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val read = withContext(Dispatchers.IO) {
                    autoBackupStore.readLatest(SecurePrefs.databasePassphrase(appContext))
                }
                when (read) {
                    AutoBackupReadResult.Missing -> _uiState.update {
                        it.copy(isBusy = false, hasAutoBackup = false, autoBackupSavedAt = null)
                    }
                    AutoBackupReadResult.Unreadable -> {
                        val hasBackup = withContext(Dispatchers.IO) { autoBackupStore.hasBackup() }
                        val savedAt = withContext(Dispatchers.IO) { autoBackupStore.lastSavedAtMillis() }
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                hasAutoBackup = hasBackup,
                                autoBackupSavedAt = savedAt,
                                error = SettingsError.AUTO_BACKUP_UNREADABLE,
                            )
                        }
                    }
                    is AutoBackupReadResult.Success -> {
                        val decoded = withContext(Dispatchers.IO) {
                            decodeImportedData(read.plain)
                        }
                        handleDecodedImport(decoded)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_READ_FAILED)
                }
            }
        }
    }

    fun setCategoryOrder(order: List<LogCategory>) {
        val normalized = normalizeCategoryOrder(order)
        if (_uiState.value.categoryOrder == normalized) return
        settingsStore.saveCategoryOrder(normalized)
        _uiState.update { it.copy(categoryOrder = normalized) }
    }

    /** Saves the shared order of built-in categories and custom categories. */
    fun setCategoryKeyOrder(keys: List<String>) {
        val current = _uiState.value
        val builtIn = normalizeCategoryOrder(keys.mapNotNull(LogCategory::fromKey))
        val updatedCatalog = current.customCatalog.withCategoryOrder(keys)
        if (builtIn != current.categoryOrder) {
            settingsStore.saveCategoryOrder(builtIn)
        }
        if (updatedCatalog != current.customCatalog) {
            settingsStore.saveCustomLogCatalog(updatedCatalog)
        }
        _uiState.update {
            it.copy(categoryOrder = builtIn, customCatalog = updatedCatalog)
        }
    }

    fun setCategoryEnabled(category: LogCategory, enabled: Boolean) {
        val hidden = _uiState.value.hiddenCategories
        val updated = if (enabled) hidden - category else hidden + category
        if (updated == hidden) return
        settingsStore.saveHiddenCategories(updated)
        _uiState.update { it.copy(hiddenCategories = updated) }
    }

    fun addCustomCategory(name: String) = updateCustomCatalog { it.withCategoryAdded(name) }

    fun removeCustomCategory(id: String) = updateCustomCatalog { it.withCategoryRemoved(id) }

    fun addCustomLabel(categoryKey: String, name: String) =
        updateCustomCatalog { it.withLabelAdded(categoryKey, name) }

    fun removeCustomLabel(id: String) = updateCustomCatalog { it.withLabelRemoved(id) }

    fun setCustomCategoryEnabled(id: String, enabled: Boolean) =
        updateCustomCatalog { it.withCategoryHidden(id, !enabled) }


    fun setLabelOrder(categoryKey: String, orderedIds: List<String>) =
        updateCustomCatalog { it.withLabelOrder(categoryKey, orderedIds) }

    fun setBuiltInLabelEnabled(label: LogLabel, enabled: Boolean) =
        updateCustomCatalog { it.withBuiltInLabelHidden(label, !enabled) }

    private fun updateCustomCatalog(transform: (CustomLogCatalog) -> CustomLogCatalog) {
        val current = _uiState.value.customCatalog
        val updated = transform(current)
        if (updated == current) return
        settingsStore.saveCustomLogCatalog(updated)
        _uiState.update { it.copy(customCatalog = updated) }
    }

    fun setCycleLengthDays(days: Int?) =
        updateCycleDurations { it.copy(cycleLengthDays = days) }

    fun setPeriodDurationDays(days: Int?) =
        updateCycleDurations { it.copy(periodDurationDays = days) }

    fun setFollicularPhaseDays(days: Int?) =
        updateCycleDurations { it.copy(follicularPhaseDays = days) }

    fun setOvulatoryPhaseDays(days: Int?) =
        updateCycleDurations { it.copy(ovulatoryPhaseDays = days) }

    fun setLutealPhaseDays(days: Int?) =
        updateCycleDurations { it.copy(lutealPhaseDays = days) }

    fun setShowCycleDayNumbers(enabled: Boolean) {
        if (_uiState.value.showCycleDayNumbers == enabled) return
        settingsStore.saveShowCycleDayNumbers(enabled)
        _uiState.update { it.copy(showCycleDayNumbers = enabled) }
    }

    fun setShowFertileWindow(enabled: Boolean) {
        if (_uiState.value.showFertileWindow == enabled) return
        settingsStore.saveShowFertileWindow(enabled)
        _uiState.update { it.copy(showFertileWindow = enabled) }
    }

    /** Turns all cycle estimates and predictions on or off. */
    fun setShowPredictions(enabled: Boolean) {
        if (_uiState.value.showPredictions == enabled) return
        settingsStore.savePredictionsEnabled(enabled)
        _uiState.update { it.copy(showPredictions = enabled) }
        viewModelScope.launch {
            try {
                val reminders = settingsStore.loadReminderSettings()
                val estimate = if (enabled && !reminders.pauseTracking) {
                    repository.getEstimatedNextStart()
                } else {
                    null
                }
                reminderScheduler.reschedule(reminders, estimate)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    /** Hides period estimates, late notices and upcoming reminders for users without periods. */
    fun setPauseTracking(enabled: Boolean) {
        if (_uiState.value.pauseTracking == enabled) return
        _uiState.update { it.copy(pauseTracking = enabled) }
        viewModelScope.launch {
            try {
                val updated = settingsStore.loadReminderSettings().copy(pauseTracking = enabled)
                settingsStore.saveReminderSettings(updated)
                val estimate = if (updated.pauseTracking) null else repository.getEstimatedNextStart()
                reminderScheduler.reschedule(updated, estimate)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        val privacy = _uiState.value.privacy
        val updated = privacy.copy(appLockEnabled = enabled)
        savePrivacy(updated)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        savePrivacy(_uiState.value.privacy.copy(biometricEnabled = enabled))
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        savePrivacy(_uiState.value.privacy.copy(autoLockTimeout = timeout))
    }

    fun setDisableScreenshots(enabled: Boolean) {
        savePrivacy(_uiState.value.privacy.copy(disableScreenshots = enabled))
    }

    fun setHideNotificationContent(enabled: Boolean) {
        if ((!enabled) == _uiState.value.showReminderDetailsOnLockScreen) {
            _uiState.update { it.copy(showReminderDetailsOnLockScreen = !enabled) }
            viewModelScope.launch {
                try {
                    val updated = settingsStore.loadReminderSettings()
                        .copy(showDetailsOnLockScreen = !enabled)
                    settingsStore.saveReminderSettings(updated)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
        }
    }

    fun setPin(pin: String): Boolean {
        if (!isValidPin(pin)) return false
        val privacy = _uiState.value.privacy
        savePrivacy(privacy.copy(pinHash = createPinHash(pin)))
        return true
    }

    fun clearPin() {
        val privacy = _uiState.value.privacy
        savePrivacy(
            privacy.copy(
                pinHash = null,
                appLockEnabled = if (privacy.biometricEnabled) privacy.appLockEnabled else false,
            ),
        )
    }

    private fun savePrivacy(privacy: PrivacySettings) {
        if (privacy == _uiState.value.privacy) return
        settingsStore.savePrivacySettings(privacy)
        _uiState.update { it.copy(privacy = privacy) }
    }

    private fun updateCycleDurations(
        transform: (CycleDurationSettings) -> CycleDurationSettings,
    ) {
        val updated = transform(_uiState.value.cycleDurationSettings).sanitized()
        if (updated == _uiState.value.cycleDurationSettings) return
        settingsStore.saveCycleDurationSettings(updated)
        _uiState.update { it.copy(cycleDurationSettings = updated) }
        viewModelScope.launch {
            try {
                val estimate = repository.getEstimatedNextStart()
                reminderScheduler.reschedule(settingsStore.loadReminderSettings(), estimate)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    /** Exports data as JSON, CSV, or PDF. Encrypts text formats when a passphrase is given. */
    fun exportTo(
        uri: Uri,
        passphrase: String,
        format: ExportFormat = ExportFormat.JSON,
    ) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val exportDate = now().toString()
                val payload: ByteArray = withContext(Dispatchers.IO) {
                    when (format) {
                        ExportFormat.PDF -> DataPdfExporter.export(
                            repository.getDayEntries(),
                            exportDate,
                            repository.getReproductiveEvents(),
                        )
                        ExportFormat.JSON, ExportFormat.CSV -> {
                            val export = repository.exportData(exportDate)
                            val text = if (format == ExportFormat.CSV) {
                                encodeDataCsv(export)
                            } else {
                                encodeDataExport(export)
                            }
                            val output = if (passphrase.isEmpty()) {
                                text
                            } else {
                                BackupCrypto.encrypt(text, passphrase.toCharArray())
                            }
                            output.toByteArray(Charsets.UTF_8)
                        }
                    }
                }
                withContext(Dispatchers.IO) {
                    val stream = contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("Could not open export destination")
                    stream.use { it.write(payload) }
                }
                _uiState.update {
                    it.copy(isBusy = false, message = SettingsMessage.EXPORTED)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.EXPORT_FAILED)
                }
            }
        }
    }

    fun importFrom(uri: Uri) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val stream = contentResolver.openInputStream(uri)
                        ?: throw IOException("Could not open import source")
                    stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
                if (BackupCrypto.isEncrypted(text)) {
                    pendingEncryptedImport = text
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            showImportPassphraseDialog = true,
                            importPassphraseError = false,
                        )
                    }
                    return@launch
                }
                val result = withContext(Dispatchers.IO) { decodeImportedData(text) }
                handleDecodedImport(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_READ_FAILED)
                }
            }
        }
    }

    fun submitImportPassphrase(passphrase: String) {
        val text = pendingEncryptedImport ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    BackupCrypto.decrypt(text, passphrase.toCharArray())
                }
                when (result) {
                    is BackupCrypto.DecryptResult.Success -> {
                        val decoded = withContext(Dispatchers.IO) { decodeImportedData(result.plain) }
                        pendingEncryptedImport = null
                        handleDecodedImport(decoded, keepPassphraseDialog = false)
                    }
                    BackupCrypto.DecryptResult.WrongPassphrase -> _uiState.update {
                        it.copy(
                            isBusy = false,
                            showImportPassphraseDialog = true,
                            importPassphraseError = true,
                        )
                    }
                    BackupCrypto.DecryptResult.Invalid -> {
                        pendingEncryptedImport = null
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                showImportPassphraseDialog = false,
                                importPassphraseError = false,
                                error = SettingsError.IMPORT_INVALID_FILE,
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_READ_FAILED)
                }
            }
        }
    }

    fun dismissImportPassphrase() {
        pendingEncryptedImport = null
        _uiState.update {
            it.copy(
                showImportPassphraseDialog = false,
                importPassphraseError = false,
            )
        }
    }

    private fun handleDecodedImport(
        result: ExportDecodeResult,
        keepPassphraseDialog: Boolean = false,
    ) {
        when (result) {
            is ExportDecodeResult.Success -> {
                pendingExport = result.export
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        showImportPassphraseDialog = false,
                        importPassphraseError = false,
                        pendingImport = PendingImport(
                            periodCount = result.export.periodCount,
                            dayLogCount = result.export.dayLogCount,
                            eventCount = result.export.reproductiveEvents.size,
                        ),
                    )
                }
            }
            ExportDecodeResult.InvalidFile -> _uiState.update {
                it.copy(
                    isBusy = false,
                    showImportPassphraseDialog = keepPassphraseDialog,
                    importPassphraseError = false,
                    error = SettingsError.IMPORT_INVALID_FILE,
                )
            }
            ExportDecodeResult.UnsupportedVersion -> _uiState.update {
                it.copy(
                    isBusy = false,
                    showImportPassphraseDialog = keepPassphraseDialog,
                    importPassphraseError = false,
                    error = SettingsError.IMPORT_UNSUPPORTED_VERSION,
                )
            }
        }
    }

    fun dismissImport() {
        pendingExport = null
        _uiState.update { it.copy(pendingImport = null) }
    }

    fun confirmImport(mode: ImportMode) {
        val export = pendingExport ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, pendingImport = null, error = null) }
        viewModelScope.launch {
            try {
                repository.importData(export, mode)
                pendingExport = null
                refresh()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = SettingsMessage.IMPORTED,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                pendingExport = null
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_FAILED)
                }
            }
        }
    }

    /** Opens the name and picture prompt to import the pending export into a new profile. */
    fun startImportIntoNewProfile() {
        if (pendingExport == null || _uiState.value.isBusy) return
        _uiState.update { it.copy(showNewProfilePrompt = true) }
    }

    fun dismissNewProfilePrompt() {
        _uiState.update { it.copy(showNewProfilePrompt = false) }
    }

    fun confirmImportIntoNewProfile(draft: ProfileDraft) {
        val export = pendingExport ?: return
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                isBusy = true,
                pendingImport = null,
                showNewProfilePrompt = false,
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                // Finish the import even if switching the profile recreates the screen.
                withContext(NonCancellable + Dispatchers.IO) {
                    val created = settingsStore.createProfile(
                        name = draft.name,
                        avatarSeed = draft.avatarSeed,
                    )
                    val avatarStore = ProfileAvatarStore(appContext)
                    val photoFileName = when {
                        draft.photo != null -> {
                            val fileName = ProfileAvatarStore.photoFileNameFor(created.id)
                            avatarStore.save(fileName, draft.photo)
                            fileName
                        }
                        draft.removePhoto -> null
                        else -> created.photoFileName
                    }
                    if (photoFileName != created.photoFileName) {
                        settingsStore.updateProfile(created.copy(photoFileName = photoFileName))
                    }
                    settingsStore.activateProfile(created.id)
                    repository.importData(export, ImportMode.REPLACE)
                }
                pendingExport = null
                refresh()
                _uiState.update {
                    it.copy(isBusy = false, message = SettingsMessage.IMPORTED)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pendingExport = null
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_FAILED)
                }
            }
        }
    }

    fun requestDelete() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(showDeleteFirstDialog = true, error = null)
        }
    }

    fun dismissDeleteDialogs() {
        _uiState.update {
            it.copy(
                showDeleteFirstDialog = false,
                showDeleteTypedDialog = false,
                deleteTypedText = "",
            )
        }
    }

    fun confirmDeleteFirstStep() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                showDeleteFirstDialog = false,
                showDeleteTypedDialog = true,
                deleteTypedText = "",
            )
        }
    }

    fun onDeleteTextChanged(value: String) {
        _uiState.update { it.copy(deleteTypedText = value.take(MAX_DELETE_INPUT_LENGTH)) }
    }

    fun confirmDeleteTyped() {
        val state = _uiState.value
        if (state.isBusy || state.deleteTypedText != DELETE_CONFIRMATION_WORD) return
        _uiState.update {
            it.copy(
                isBusy = true,
                showDeleteTypedDialog = false,
                deleteTypedText = "",
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.deleteAllData()
                withContext(Dispatchers.IO) { autoBackupStore.deleteAll() }
                settingsStore.clear()
                languagePreference.set(AppLanguage.SYSTEM)
                reminderScheduler.cancelAll()
                AutoBackupScheduler.apply(appContext, AutoBackupFrequency.DEFAULT)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        language = AppLanguage.SYSTEM,
                        skin = AppSkin.DEFAULT,
                        themeMode = AppThemeMode.DEFAULT,
                        textSize = AppTextSize.DEFAULT,
                        autoBackupFrequency = AutoBackupFrequency.DEFAULT,
                        hasAutoBackup = false,
                        autoBackupSavedAt = null,
                        categoryOrder = DEFAULT_LOG_CATEGORY_ORDER,
                        hiddenCategories = emptySet(),
                        customCatalog = CustomLogCatalog(),
                        cycleDurationSettings = CycleDurationSettings(),
                        showCycleDayNumbers = false,
                        showFertileWindow = true,
                        showPredictions = true,
                        pauseTracking = false,
                        privacy = PrivacySettings(),
                        showReminderDetailsOnLockScreen = false,
                        updateChecksEnabled = false,
                        notificationsAllowed = notificationPermission.isAllowed(),
                        availableUpdate = null,
                        message = SettingsMessage.DELETED,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.DELETE_FAILED)
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    fun setUpdateChecksEnabled(enabled: Boolean) {
        if (!BuildConfig.UPDATE_CHECK_ENABLED) return
        if (_uiState.value.updateChecksEnabled == enabled) return
        settingsStore.saveUpdateChecksEnabled(enabled)
        _uiState.update {
            it.copy(
                updateChecksEnabled = enabled,
                availableUpdate = if (enabled) it.availableUpdate else null,
            )
        }
        if (enabled) checkForUpdates()
    }

    fun checkForUpdates() {
        if (!BuildConfig.UPDATE_CHECK_ENABLED) return
        if (_uiState.value.isCheckingForUpdates) return
        if (!_uiState.value.updateChecksEnabled) return
        _uiState.update {
            it.copy(
                isCheckingForUpdates = true,
                error = null,
                message = null,
                availableUpdate = null,
            )
        }
        viewModelScope.launch {
            val release = try {
                updateChecker.fetchLatestRelease()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (release == null) {
                _uiState.update {
                    it.copy(isCheckingForUpdates = false, error = SettingsError.UPDATE_CHECK_FAILED)
                }
            } else if (isNewerVersion(release.tagName, BuildConfig.VERSION_NAME)) {
                _uiState.update {
                    it.copy(isCheckingForUpdates = false, availableUpdate = release)
                }
            } else {
                _uiState.update {
                    it.copy(isCheckingForUpdates = false, message = SettingsMessage.UPDATE_UP_TO_DATE)
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(availableUpdate = null) }
    }

    private fun readDebugSampleActive(): Boolean =
        BuildConfig.DEBUG && debugBackupFile.exists()

    fun loadSampleData() {
        if (!BuildConfig.DEBUG || _uiState.value.isBusy) return
        if (_uiState.value.debugSampleActive) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            var backupWritten = false
            try {
                val entries = debugSampleEntries() ?: error("Sample data is unavailable")
                val sampleCatalog = debugSampleValue<CustomLogCatalog>("sampleCustomCatalog")
                    ?: CustomLogCatalog()
                val sampleEvents = debugSampleValue<List<ReproductiveEvent>>("sampleReproductiveEvents")
                    .orEmpty()
                val samplePregnancyState = debugSampleValue<PregnancyState>("samplePregnancyState")
                    ?: PregnancyState()
                val samplePregnancyLogs =
                    debugSampleValue<List<PregnancyLogEntry>>("samplePregnancyLogs").orEmpty()
                val sampleAppointments =
                    debugSampleValue<List<PregnancyAppointment>>("samplePregnancyAppointments")
                        .orEmpty()
                val backupData = SampleBackupData(
                    entries = repository.getDayEntries(),
                    reproductiveEvents = repository.getReproductiveEvents(),
                    pauseTracking = settingsStore.loadReminderSettings().pauseTracking,
                    customLogCatalog = settingsStore.loadCustomLogCatalog(),
                    pregnancyState = settingsStore.loadPregnancyState(),
                    pregnancyLogs = settingsStore.loadPregnancyLogs(),
                    pregnancyAppointments = settingsStore.loadPregnancyAppointments(),
                )
                withContext(Dispatchers.IO) {
                    val backup = BackupCrypto.encrypt(
                        encodeSampleBackup(backupData),
                        debugBackupPassphrase.toCharArray(),
                    )
                    val tempFile = File(debugBackupFile.parentFile, "${debugBackupFile.name}.tmp")
                    tempFile.writeText(backup, Charsets.UTF_8)
                    if (!tempFile.renameTo(debugBackupFile)) {
                        tempFile.delete()
                        throw IOException("Could not save the original data backup")
                    }
                }
                backupWritten = true
                repository.replaceAllDayEntries(entries)
                settingsStore.saveCustomLogCatalog(sampleCatalog)
                settingsStore.saveReproductiveEvents(
                    sampleEvents.map { it.copy(id = repository.allocateReproductiveEventId()) },
                )
                settingsStore.savePregnancyState(samplePregnancyState)
                settingsStore.savePregnancyLogs(samplePregnancyLogs)
                settingsStore.savePregnancyAppointments(
                    sampleAppointments.map { it.copy(id = repository.allocatePregnancyAppointmentId()) },
                )
                settingsStore.saveReminderSettings(
                    settingsStore.loadReminderSettings().copy(pauseTracking = true),
                )
                repository.notifyPregnancyStateChanged()
                refresh()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        debugSampleActive = true,
                        message = SettingsMessage.SAMPLE_LOADED,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (backupWritten) {
                    withContext(Dispatchers.IO) { debugBackupFile.delete() }
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        debugSampleActive = readDebugSampleActive(),
                        error = SettingsError.SAMPLE_LOAD_FAILED,
                    )
                }
            }
        }
    }

    fun restoreOriginalData() {
        if (!BuildConfig.DEBUG || _uiState.value.isBusy) return
        if (!_uiState.value.debugSampleActive) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val backupData = withContext(Dispatchers.IO) {
                    if (!debugBackupFile.exists()) throw IOException("No original data backup")
                    val text = debugBackupFile.readText(Charsets.UTF_8)
                    val plain = if (BackupCrypto.isEncrypted(text)) {
                        val decrypted = BackupCrypto.decrypt(text, debugBackupPassphrase.toCharArray())
                        (decrypted as? BackupCrypto.DecryptResult.Success)?.plain
                            ?: throw IOException("Invalid original data backup")
                    } else {
                        text
                    }
                    decodeSampleBackup(plain)
                }
                repository.replaceAllDayEntries(backupData.entries)
                settingsStore.saveReproductiveEvents(backupData.reproductiveEvents)
                settingsStore.saveCustomLogCatalog(backupData.customLogCatalog)
                settingsStore.savePregnancyState(backupData.pregnancyState)
                settingsStore.savePregnancyLogs(backupData.pregnancyLogs)
                settingsStore.savePregnancyAppointments(backupData.pregnancyAppointments)
                settingsStore.saveReminderSettings(
                    settingsStore.loadReminderSettings().copy(pauseTracking = backupData.pauseTracking),
                )
                repository.notifyPregnancyStateChanged()
                withContext(Dispatchers.IO) { debugBackupFile.delete() }
                refresh()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        debugSampleActive = false,
                        message = SettingsMessage.ORIGINAL_RESTORED,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.SAMPLE_RESTORE_FAILED)
                }
            }
        }
    }

    private fun encodeSampleBackup(data: SampleBackupData): String {
        val export = ThaleiaExport(
            exportDate = now().toString(),
            dayEntries = data.entries,
            pauseTracking = data.pauseTracking,
            reproductiveEvents = data.reproductiveEvents,
        )
        return JSONObject()
            .put("sampleBackupVersion", 1)
            .put("exportJson", encodeDataExport(export))
            .put("customLogCatalog", encodeCustomLogCatalog(data.customLogCatalog))
            .put("pregnancyState", settingsStore.encodePregnancyState(data.pregnancyState))
            .put("pregnancyLogs", settingsStore.encodePregnancyLogs(data.pregnancyLogs))
            .put(
                "pregnancyAppointments",
                settingsStore.encodePregnancyAppointments(data.pregnancyAppointments),
            )
            .toString()
    }

    private fun decodeSampleBackup(plain: String): SampleBackupData {
        val root = runCatching { JSONObject(plain) }.getOrNull()
        if (root != null && root.has("sampleBackupVersion")) {
            val decoded = decodeDataExport(root.optString("exportJson"))
            val export = (decoded as? ExportDecodeResult.Success)?.export
                ?: throw IOException("Invalid original data backup")
            return SampleBackupData(
                entries = export.resolvedDayEntries(),
                reproductiveEvents = export.reproductiveEvents,
                pauseTracking = export.pauseTracking,
                customLogCatalog = parseCustomLogCatalog(root.optString("customLogCatalog")),
                pregnancyState = settingsStore.decodePregnancyState(root.optString("pregnancyState")),
                pregnancyLogs = settingsStore.decodePregnancyLogs(root.optString("pregnancyLogs")),
                pregnancyAppointments = settingsStore.decodePregnancyAppointments(
                    root.optString("pregnancyAppointments"),
                ),
            )
        }
        val decoded = decodeDataExport(plain)
        val export = (decoded as? ExportDecodeResult.Success)?.export
            ?: throw IOException("Invalid original data backup")
        return SampleBackupData(
            entries = export.resolvedDayEntries(),
            reproductiveEvents = export.reproductiveEvents,
            pauseTracking = export.pauseTracking,
            customLogCatalog = CustomLogCatalog(),
            pregnancyState = PregnancyState(),
            pregnancyLogs = emptyList(),
            pregnancyAppointments = emptyList(),
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> debugSampleValue(method: String): T? =
        if (!BuildConfig.DEBUG) {
            null
        } else {
            try {
                Class.forName("com.paper.thaleia.DebugSampleData")
                    .getMethod(method)
                    .invoke(null) as? T
            } catch (_: Exception) {
                null
            }
        }

    private fun debugSampleEntries(): List<DayEntry>? =
        debugSampleValue<List<DayEntry>>("sampleEntries")

    companion object {
        const val DELETE_CONFIRMATION_WORD = "DELETE"
        const val MIN_EXPORT_PASSPHRASE_LENGTH = 8
        private const val MAX_DELETE_INPUT_LENGTH = 32

        fun factory(repository: CycleRepository, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    SettingsViewModel(
                        repository = repository,
                        contentResolver = appContext.contentResolver,
                        settingsStore = SettingsStore(appContext),
                        reminderScheduler = WorkManagerReminderScheduler(appContext),
                        languagePreference = AppCompatLanguagePreference,
                        updateChecker = UpdateCheckerProvider.create(),
                        notificationPermission = AndroidNotificationPermissionChecker(appContext),
                        debugBackupFile = File(appContext.filesDir, "debug_original_data.thaleia"),
                        debugBackupPassphrase = SecurePrefs.databasePassphrase(appContext),
                        autoBackupStore = AutoBackupStore(appContext),
                        appContext = appContext,
                    )
                }
            }
    }
}
