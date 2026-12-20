package com.paper.thaleia.data

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.paper.thaleia.domain.DailyReminder
import com.paper.thaleia.domain.ReminderKind
import com.paper.thaleia.domain.ReminderSettings
import com.paper.thaleia.domain.ScheduledReminder
import com.paper.thaleia.domain.buildReminderSchedule
import com.paper.thaleia.domain.nextDailyReminderInstant
import com.paper.thaleia.domain.normalized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class WorkManagerReminderScheduler(context: Context) : ReminderScheduler {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)

    override suspend fun reschedule(settings: ReminderSettings, estimateDate: LocalDate?) {
        // If pause tracking is enabled, don't schedule any reminders
        if (settings.pauseTracking) {
            cancelAllInternal()
            return
        }
        
        val schedule = buildReminderSchedule(
            settings = settings.normalized(),
            estimateDate = estimateDate,
            now = Instant.now(),
            zone = ZoneId.systemDefault(),
        )
        cancelAllInternal()
        schedule.forEach { item -> enqueue(item) }
    }

    override suspend fun cancelAll() {
        cancelAllInternal()
    }

    internal suspend fun scheduleNextDaily(
        daily: DailyReminder,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        val triggerAt = nextDailyReminderInstant(
            now = now,
            hour = daily.hour,
            minute = daily.minute,
            zone = zone,
        )
        enqueue(
            ScheduledReminder(
                kind = ReminderKind.DAILY,
                triggerAt = triggerAt,
            ),
        )
    }

    private suspend fun enqueue(item: ScheduledReminder) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_KIND to item.kind.name,
                    ReminderWorker.KEY_REMINDER_ID to (item.reminderId ?: -1L),
                    ReminderWorker.KEY_TARGET_EPOCH_MILLIS to item.triggerAt.toEpochMilli(),
                ),
            )
            .setInitialDelay(
                (item.triggerAt.toEpochMilli() - Instant.now().toEpochMilli()).coerceAtLeast(0L),
                TimeUnit.MILLISECONDS,
            )
            .addTag(TAG_REMINDER)
            .addTag(if (item.kind == ReminderKind.DAILY) TAG_DAILY else TAG_UPCOMING)
            .build()
        val uniqueName = when (item.kind) {
            ReminderKind.DAILY -> "thaleia_reminder_daily_${item.triggerAt.toEpochMilli()}"
            ReminderKind.UPCOMING -> "thaleia_reminder_upcoming_${item.reminderId}"
        }
        awaitOperation {
            workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
        }
    }

    private suspend fun cancelAllInternal() {
        awaitOperation { workManager.cancelAllWorkByTag(TAG_REMINDER) }
    }

    private suspend fun awaitOperation(operation: () -> androidx.work.Operation) {
        withContext(Dispatchers.IO) {
            try {
                operation().result.get()
            } catch (e: CancellationException) {
                throw e
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } catch (_: Exception) {
            }
        }
    }

    internal companion object {
        const val TAG_REMINDER = "thaleia_reminders"
        const val TAG_DAILY = "thaleia_reminders_daily"
        const val TAG_UPCOMING = "thaleia_reminders_upcoming"
    }
}
