package com.paper.thaleia.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.paper.thaleia.MainActivity
import com.paper.thaleia.R
import com.paper.thaleia.domain.ReminderNotificationContent

object ReminderNotifier {
    const val CHANNEL_ID = "thaleia_reminders"
    const val DAILY_NOTIFICATION_ID = 1000
    private const val UPCOMING_NOTIFICATION_BASE_ID = 2000
    private const val UPCOMING_NOTIFICATION_MODULO = 1_000_000L

    fun upcomingNotificationId(reminderId: Long): Int =
        UPCOMING_NOTIFICATION_BASE_ID + (reminderId % UPCOMING_NOTIFICATION_MODULO).toInt()

    fun pregnancyAppointmentNotificationId(appointmentId: Long): Int =
        3000 + (appointmentId % UPCOMING_NOTIFICATION_MODULO).toInt()

    fun canPostNotifications(context: Context): Boolean =
        AndroidNotificationPermissionChecker(context).isAllowed()

    fun notify(
        context: Context,
        notificationId: Int,
        content: ReminderNotificationContent,
    ): Boolean {
        if (!canPostNotifications(context)) return false
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setLocalOnly(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(
                if (content.visibilityPublic) {
                    NotificationCompat.VISIBILITY_PUBLIC
                } else {
                    NotificationCompat.VISIBILITY_PRIVATE
                },
            )
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.reminder_channel_description)
        }
        manager.createNotificationChannel(channel)
    }
}
