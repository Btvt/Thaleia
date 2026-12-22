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
import com.paper.thaleia.data.AppCompatLanguagePreference
import com.paper.thaleia.data.AppLanguage
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.GitHubUpdateChecker
import com.paper.thaleia.data.LanguagePreference
import com.paper.thaleia.data.NotificationPermissionChecker
import com.paper.thaleia.data.ReminderScheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.UpdateChecker
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.domain.DEFAULT_REMINDER_HOUR
import com.paper.thaleia.domain.DEFAULT_REMINDER_MINUTE
import com.paper.thaleia.domain.DEFAULT_UPCOMING_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.ExportDecodeResult
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.MAX_REMINDER_LABEL_LENGTH
import com.paper.thaleia.domain.MAX_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.MIN_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.ReleaseInfo
import com.paper.thaleia.domain.ReminderSettings
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.UpcomingReminder
import com.paper.thaleia.domain.decodeDataExport
import com.paper.thaleia.domain.encodeDataExport
import com.paper.thaleia.domain.isNewerVersion
import com.paper.thaleia.domain.normalized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant

data class PendingImport(
    val periodCount: Int,
    val dayLogCount: Int,
)

data class ReminderEditorUiState(
    val reminderId: Long? = null,
    val offsetDaysText: String = DEFAULT_UPCOMING_REMINDER_OFFSET_DAYS.toString(),
    val hour: Int = DEFAULT_REMINDER_HOUR,
    val minute: Int = DEFAULT_REMINDER_MINUTE,
    val label: String = "",
    val enabled: Boolean = true,
    val offsetError: Boolean = false,
)

enum class SettingsError {
    EXPORT_FAILED,
    IMPORT_READ_FAILED,
    IMPORT_INVALID_FILE,
    IMPORT_UNSUPPORTED_VERSION,
    IMPORT_FAILED,
    DELETE_FAILED,
    REMINDER_SAVE_FAILED,
    UPDATE_CHECK_FAILED,
}

enum class SettingsMessage {
    EXPORTED,
    IMPORTED,
    DELETED,
    UPDATE_UP_TO_DATE,
}

data class SettingsUiState(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val skin: AppSkin = AppSkin.WARM,
    val reminders: ReminderSettings = ReminderSettings(),
    val hasEstimate: Boolean? = null,
    val notificationsAllowed: Boolean = true,
    val reminderEditor: ReminderEditorUiState? = null,
    val reminderDeleteId: Long? = null,
    val isBusy: Boolean = false,
    val pendingImport: PendingImport? = null,
    val showDeleteFirstDialog: Boolean = false,
    val showDeleteTypedDialog: Boolean = false,
    val deleteTypedText: String = "",
    val error: SettingsError? = null,
    val message: SettingsMessage? = null,
    val isCheckingForUpdates: Boolean = false,
    val availableUpdate: ReleaseInfo? = null,
)

class SettingsViewModel(
    private val repository: CycleRepository,
    private val contentResolver: ContentResolver,
    private val settingsStore: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val languagePreference: LanguagePreference,
    private val notificationPermission: NotificationPermissionChecker,
    private val updateChecker: UpdateChecker,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            language = languagePreference.current(),
            skin = settingsStore.loadSkin(),
            reminders = settingsStore.loadReminderSettings(),
            notificationsAllowed = notificationPermission.isAllowed(),
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val reminderMutex = Mutex()
    private var pendingExport: ThaleiaExport? = null

    fun refresh() {
        refreshLanguage()
        val skin = settingsStore.loadSkin()
        if (_uiState.value.skin != skin) {
            _uiState.update { it.copy(skin = skin) }
        }
        val allowed = notificationPermission.isAllowed()
        _uiState.update { state ->
            if (state.notificationsAllowed == allowed) state else state.copy(notificationsAllowed = allowed)
        }
        viewModelScope.launch {
            try {
                val estimate = repository.getEstimatedNextStart()
                _uiState.update { it.copy(hasEstimate = estimate != null) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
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

    fun setDailyEnabled(enabled: Boolean) {
        updateReminderSettings { settings ->
            settings.copy(daily = settings.daily.copy(enabled = enabled))
        }
    }

    fun setDailyTime(hour: Int, minute: Int) {
        updateReminderSettings { settings ->
            settings.copy(daily = settings.daily.copy(hour = hour, minute = minute))
        }
    }

    fun setShowDetailsOnLockScreen(enabled: Boolean) {
        updateReminderSettings { settings ->
            settings.copy(showDetailsOnLockScreen = enabled)
        }
    }

    fun setPauseTracking(pauseTracking: Boolean) {
        updateReminderSettings { settings ->
            settings.copy(pauseTracking = pauseTracking)
        }
    }

    fun setUpcomingEnabled(id: Long, enabled: Boolean) {
        updateReminderSettings { settings ->
            settings.copy(
                upcoming = settings.upcoming.map { reminder ->
                    if (reminder.id == id) reminder.copy(enabled = enabled) else reminder
                },
            )
        }
    }

    fun openAddReminder() {
        val daily = _uiState.value.reminders.daily
        _uiState.update {
            it.copy(
                reminderEditor = ReminderEditorUiState(
                    hour = daily.hour,
                    minute = daily.minute,
                ),
            )
        }
    }

    fun openEditReminder(id: Long) {
        val reminder = _uiState.value.reminders.upcoming.firstOrNull { it.id == id } ?: return
        _uiState.update {
            it.copy(
                reminderEditor = ReminderEditorUiState(
                    reminderId = reminder.id,
                    offsetDaysText = reminder.offsetDays.toString(),
                    hour = reminder.hour,
                    minute = reminder.minute,
                    label = reminder.label,
                    enabled = reminder.enabled,
                ),
            )
        }
    }

    fun dismissReminderEditor() {
        _uiState.update { it.copy(reminderEditor = null) }
    }

    fun onReminderOffsetChanged(value: String) {
        _uiState.update { state ->
            val editor = state.reminderEditor ?: return@update state
            state.copy(
                reminderEditor = editor.copy(
                    offsetDaysText = value.take(MAX_OFFSET_INPUT_LENGTH),
                    offsetError = false,
                ),
            )
        }
    }

    fun onReminderLabelChanged(value: String) {
        _uiState.update { state ->
            val editor = state.reminderEditor ?: return@update state
            state.copy(
                reminderEditor = editor.copy(
                    label = value.take(MAX_REMINDER_LABEL_LENGTH),
                ),
            )
        }
    }

    fun onReminderEditorEnabledChanged(enabled: Boolean) {
        _uiState.update { state ->
            val editor = state.reminderEditor ?: return@update state
            state.copy(reminderEditor = editor.copy(enabled = enabled))
        }
    }

    fun onReminderEditorTimeChanged(hour: Int, minute: Int) {
        _uiState.update { state ->
            val editor = state.reminderEditor ?: return@update state
            state.copy(
                reminderEditor = editor.copy(
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                ),
            )
        }
    }

    fun saveReminder() {
        val state = _uiState.value
        val editor = state.reminderEditor ?: return
        val offset = editor.offsetDaysText.trim().toIntOrNull()
        if (offset == null || offset !in MIN_REMINDER_OFFSET_DAYS..MAX_REMINDER_OFFSET_DAYS) {
            _uiState.update {
                it.copy(reminderEditor = editor.copy(offsetError = true))
            }
            return
        }
        if (editor.reminderId != null && state.reminders.upcoming.none { it.id == editor.reminderId }) {
            _uiState.update { it.copy(reminderEditor = null) }
            return
        }

        val reminder = UpcomingReminder(
            id = editor.reminderId ?: settingsStore.allocateUpcomingReminderId(),
            offsetDays = offset,
            hour = editor.hour,
            minute = editor.minute,
            enabled = editor.enabled,
            label = editor.label.trim().take(MAX_REMINDER_LABEL_LENGTH),
        ).normalized()
        val upcoming = if (editor.reminderId == null) {
            state.reminders.upcoming + reminder
        } else {
            state.reminders.upcoming.map {
                if (it.id == editor.reminderId) reminder else it
            }
        }
        val updated = state.reminders.copy(upcoming = upcoming).normalized()
        _uiState.update {
            it.copy(reminders = updated, reminderEditor = null)
        }
        persistLatestReminderSettings()
    }

    fun requestDeleteReminder(id: Long) {
        if (_uiState.value.reminders.upcoming.none { it.id == id }) return
        _uiState.update { it.copy(reminderDeleteId = id) }
    }

    fun dismissDeleteReminder() {
        _uiState.update { it.copy(reminderDeleteId = null) }
    }

    fun confirmDeleteReminder() {
        val id = _uiState.value.reminderDeleteId ?: return
        val updated = _uiState.value.reminders.let { settings ->
            settings.copy(upcoming = settings.upcoming.filterNot { it.id == id })
        }
        _uiState.update {
            it.copy(reminders = updated, reminderDeleteId = null)
        }
        persistLatestReminderSettings()
    }

    fun onNotificationPermissionResult(granted: Boolean): Boolean {
        val allowed = granted && notificationPermission.isAllowed()
        _uiState.update { it.copy(notificationsAllowed = allowed) }
        return allowed
    }

    private fun updateReminderSettings(transform: (ReminderSettings) -> ReminderSettings) {
        val updated = transform(_uiState.value.reminders).normalized()
        _uiState.update { it.copy(reminders = updated) }
        persistLatestReminderSettings()
    }

    private fun persistLatestReminderSettings() {
        viewModelScope.launch {
            reminderMutex.withLock {
                try {
                    val latest = _uiState.value.reminders
                    settingsStore.saveReminderSettings(latest)
                    val estimate = repository.getEstimatedNextStart()
                    _uiState.update { it.copy(hasEstimate = estimate != null) }
                    reminderScheduler.reschedule(latest, estimate)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _uiState.update { it.copy(error = SettingsError.REMINDER_SAVE_FAILED) }
                }
            }
        }
    }

    fun exportTo(uri: Uri) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val export = repository.exportData(now().toString())
                val json = encodeDataExport(export)
                withContext(Dispatchers.IO) {
                    val stream = contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("Could not open export destination")
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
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
                val result = withContext(Dispatchers.IO) {
                    val stream = contentResolver.openInputStream(uri)
                        ?: throw IOException("Could not open import source")
                    val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    decodeDataExport(text)
                }
                when (result) {
                    is ExportDecodeResult.Success -> {
                        pendingExport = result.export
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pendingImport = PendingImport(
                                    periodCount = result.export.periodCount,
                                    dayLogCount = result.export.dayLogCount,
                                ),
                            )
                        }
                    }
                    ExportDecodeResult.InvalidFile -> _uiState.update {
                        it.copy(isBusy = false, error = SettingsError.IMPORT_INVALID_FILE)
                    }
                    ExportDecodeResult.UnsupportedVersion -> _uiState.update {
                        it.copy(
                            isBusy = false,
                            error = SettingsError.IMPORT_UNSUPPORTED_VERSION,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_READ_FAILED)
                }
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
                val hasEstimate = try {
                    repository.getEstimatedNextStart() != null
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _uiState.value.hasEstimate
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = SettingsMessage.IMPORTED,
                        hasEstimate = hasEstimate,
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
                settingsStore.clear()
                languagePreference.set(AppLanguage.SYSTEM)
                reminderScheduler.cancelAll()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        language = AppLanguage.SYSTEM,
                        skin = AppSkin.WARM,
                        reminders = ReminderSettings(),
                        hasEstimate = false,
                        reminderEditor = null,
                        reminderDeleteId = null,
                        notificationsAllowed = notificationPermission.isAllowed(),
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

    fun checkForUpdates() {
        if (_uiState.value.isCheckingForUpdates) return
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

    companion object {
        const val DELETE_CONFIRMATION_WORD = "DELETE"
        private const val MAX_DELETE_INPUT_LENGTH = 32
        private const val MAX_OFFSET_INPUT_LENGTH = 5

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
                        notificationPermission = AndroidNotificationPermissionChecker(appContext),
                        updateChecker = GitHubUpdateChecker(),
                    )
                }
            }
    }
}
