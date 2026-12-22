package com.paper.thaleia.ui.notifications

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.AndroidNotificationPermissionChecker
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.NotificationPermissionChecker
import com.paper.thaleia.data.ReminderScheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.domain.DEFAULT_REMINDER_HOUR
import com.paper.thaleia.domain.DEFAULT_REMINDER_MINUTE
import com.paper.thaleia.domain.DEFAULT_UPCOMING_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.MAX_REMINDER_LABEL_LENGTH
import com.paper.thaleia.domain.MAX_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.MIN_REMINDER_OFFSET_DAYS
import com.paper.thaleia.domain.ReminderSettings
import com.paper.thaleia.domain.UpcomingReminder
import com.paper.thaleia.domain.normalized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ReminderEditorUiState(
    val reminderId: Long? = null,
    val offsetDaysText: String = DEFAULT_UPCOMING_REMINDER_OFFSET_DAYS.toString(),
    val hour: Int = DEFAULT_REMINDER_HOUR,
    val minute: Int = DEFAULT_REMINDER_MINUTE,
    val label: String = "",
    val enabled: Boolean = true,
    val offsetError: Boolean = false,
)

data class NotificationsUiState(
    val reminders: ReminderSettings = ReminderSettings(),
    val hasEstimate: Boolean? = null,
    val notificationsAllowed: Boolean = true,
    val reminderEditor: ReminderEditorUiState? = null,
    val reminderDeleteId: Long? = null,
    val saveFailed: Boolean = false,
)

class NotificationsViewModel(
    private val repository: CycleRepository,
    private val settingsStore: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val notificationPermission: NotificationPermissionChecker,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        NotificationsUiState(
            reminders = settingsStore.loadReminderSettings(),
            notificationsAllowed = notificationPermission.isAllowed(),
        ),
    )
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private val reminderMutex = Mutex()

    fun refresh() {
        val allowed = notificationPermission.isAllowed()
        val reminders = settingsStore.loadReminderSettings()
        _uiState.update { state ->
            state.copy(reminders = reminders, notificationsAllowed = allowed)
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

    fun refreshPermission() {
        val allowed = notificationPermission.isAllowed()
        _uiState.update { state ->
            if (state.notificationsAllowed == allowed) state else state.copy(notificationsAllowed = allowed)
        }
    }

    fun onNotificationPermissionResult(granted: Boolean): Boolean {
        val allowed = granted && notificationPermission.isAllowed()
        _uiState.update { it.copy(notificationsAllowed = allowed) }
        return allowed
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

    fun dismissSaveFailed() {
        _uiState.update { it.copy(saveFailed = false) }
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
                    _uiState.update { it.copy(saveFailed = true) }
                }
            }
        }
    }

    companion object {
        private const val MAX_OFFSET_INPUT_LENGTH = 5

        fun factory(repository: CycleRepository, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    NotificationsViewModel(
                        repository = repository,
                        settingsStore = SettingsStore(appContext),
                        reminderScheduler = WorkManagerReminderScheduler(appContext),
                        notificationPermission = AndroidNotificationPermissionChecker(appContext),
                    )
                }
            }
    }
}
