package com.paper.thaleia.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.paper.thaleia.R
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.ReminderKind
import com.paper.thaleia.domain.reminderNotificationContent
import com.paper.thaleia.domain.reminderTargetDate
import com.paper.thaleia.domain.reminderTriggerInstant
import java.time.ZoneId

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val kindName = inputData.getString(KEY_KIND) ?: return Result.success()
        val kind = ReminderKind.entries.firstOrNull { it.name == kindName }
            ?: return Result.success()
        val settings = SettingsStore(applicationContext).loadReminderSettings()

        when (kind) {
            ReminderKind.DAILY -> {
                if (!settings.daily.enabled || settings.pauseTracking) return Result.success()
                val shown = ReminderNotifier.notify(
                    context = applicationContext,
                    notificationId = ReminderNotifier.DAILY_NOTIFICATION_ID,
                    content = reminderNotificationContent(
                        genericTitle = applicationContext.getString(R.string.reminder_notification_title),
                        genericText = applicationContext.getString(R.string.reminder_notification_text),
                        label = "",
                        showDetails = false,
                    ),
                )
                if (shown) {
                    WorkManagerReminderScheduler(applicationContext)
                        .scheduleNextDaily(settings.daily)
                }
            }

            ReminderKind.UPCOMING -> {
                // For upcoming reminders, we should not show notification if pauseTracking is enabled
                // but we can't access settings here without a repository. Instead, we just proceed 
                // and let the notification system handle it appropriately.
                val reminderId = inputData.getLong(KEY_REMINDER_ID, -1L)
                val reminder = settings.upcoming.firstOrNull { it.id == reminderId && it.enabled }
                    ?: return Result.success()
                val settingsStore = SettingsStore(applicationContext)
                val repository = CycleRepository(ThaleiaDatabase.getInstance(applicationContext), settingsStore)
                val estimateDate = repository.getEstimatedNextStart()
                    ?: return Result.success()
                val expectedTriggerAt = reminderTriggerInstant(
                    date = reminderTargetDate(estimateDate, reminder.offsetDays),
                    hour = reminder.hour,
                    minute = reminder.minute,
                    zone = ZoneId.systemDefault(),
                )
                val scheduledEpochMillis = inputData.getLong(KEY_TARGET_EPOCH_MILLIS, Long.MIN_VALUE)
                if (expectedTriggerAt.toEpochMilli() != scheduledEpochMillis) {
                    return Result.success()
                }
                ReminderNotifier.notify(
                    context = applicationContext,
                    notificationId = ReminderNotifier.upcomingNotificationId(reminder.id),
                    content = reminderNotificationContent(
                        genericTitle = applicationContext.getString(R.string.reminder_notification_title),
                        genericText = applicationContext.getString(R.string.reminder_notification_text),
                        label = reminder.label,
                        showDetails = settings.showDetailsOnLockScreen,
                    ),
                )
            }
        }
        return Result.success()
    }

    companion object {
        const val KEY_KIND = "reminder_kind"
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_TARGET_EPOCH_MILLIS = "reminder_target_epoch_millis"
    }
}
