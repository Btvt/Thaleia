package com.paper.thaleia.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.paper.thaleia.R
import com.paper.thaleia.domain.PregnancyAppointment
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.reminderNotificationContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** Schedules local reminders for pregnancy appointments. */
class PregnancyReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)

    suspend fun reschedule(
        state: PregnancyState,
        appointments: List<PregnancyAppointment>,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        cancelAll()
        if (!state.active) return
        val settings = SettingsStore(appContext).loadReminderSettings()
        if (settings.pauseTracking) {
            // Pregnancy mode pauses period reminders, not appointment reminders.
        }
        appointments.filter { it.reminder }.forEach { appointment ->
            val triggerAt = appointment.date.atTime(appointment.time).atZone(zone).toInstant()
            if (!triggerAt.isAfter(now)) return@forEach
            val request = OneTimeWorkRequestBuilder<PregnancyAppointmentWorker>()
                .setInputData(
                    workDataOf(
                        PregnancyAppointmentWorker.KEY_APPOINTMENT_ID to appointment.id,
                        PregnancyAppointmentWorker.KEY_TARGET_EPOCH_MILLIS to triggerAt.toEpochMilli(),
                    ),
                )
                .setInitialDelay(
                    (triggerAt.toEpochMilli() - now.toEpochMilli()).coerceAtLeast(0L),
                    TimeUnit.MILLISECONDS,
                )
                .addTag(TAG_PREGNANCY_REMINDERS)
                .build()
            withContext(Dispatchers.IO) {
                try {
                    workManager.enqueueUniqueWork(
                        "thaleia_pregnancy_${appointment.id}",
                        ExistingWorkPolicy.REPLACE,
                        request,
                    ).result.get()
                } catch (_: Exception) {
                }
            }
        }
    }

    suspend fun cancelAll() {
        withContext(Dispatchers.IO) {
            try {
                workManager.cancelAllWorkByTag(TAG_PREGNANCY_REMINDERS).result.get()
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        const val TAG_PREGNANCY_REMINDERS = "thaleia_pregnancy_reminders"
    }
}

class PregnancyAppointmentWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val appointmentId = inputData.getLong(KEY_APPOINTMENT_ID, -1L)
        val target = inputData.getLong(KEY_TARGET_EPOCH_MILLIS, Long.MIN_VALUE)
        val store = SettingsStore(applicationContext)
        val state = store.loadPregnancyState()
        if (!state.active) return Result.success()
        val appointment = store.loadPregnancyAppointments()
            .firstOrNull { it.id == appointmentId && it.reminder } ?: return Result.success()
        val expected = appointment.date.atTime(appointment.time)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (expected != target) return Result.success()
        val showDetails = store.loadReminderSettings().showDetailsOnLockScreen
        val content = reminderNotificationContent(
            genericTitle = applicationContext.getString(R.string.pregnancy_appointment_reminder_title),
            genericText = applicationContext.getString(R.string.pregnancy_appointment_reminder_text),
            label = appointment.title,
            showDetails = showDetails,
        )
        ReminderNotifier.notify(
            context = applicationContext,
            notificationId = ReminderNotifier.pregnancyAppointmentNotificationId(appointment.id),
            content = content,
        )
        return Result.success()
    }

    companion object {
        const val KEY_APPOINTMENT_ID = "pregnancy_appointment_id"
        const val KEY_TARGET_EPOCH_MILLIS = "pregnancy_appointment_target"
    }
}
