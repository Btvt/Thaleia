package com.paper.thaleia.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

const val DEFAULT_REMINDER_HOUR = 9
const val DEFAULT_REMINDER_MINUTE = 0
const val MIN_REMINDER_OFFSET_DAYS = -60
const val MAX_REMINDER_OFFSET_DAYS = 60
const val DEFAULT_UPCOMING_REMINDER_OFFSET_DAYS = -1
const val MAX_REMINDER_LABEL_LENGTH = 40

data class DailyReminder(
    val enabled: Boolean = false,
    val hour: Int = DEFAULT_REMINDER_HOUR,
    val minute: Int = DEFAULT_REMINDER_MINUTE,
)

data class UpcomingReminder(
    val id: Long,
    val offsetDays: Int,
    val hour: Int = DEFAULT_REMINDER_HOUR,
    val minute: Int = DEFAULT_REMINDER_MINUTE,
    val enabled: Boolean = true,
    val label: String = "",
)

data class ReminderSettings(
    val daily: DailyReminder = DailyReminder(),
    val upcoming: List<UpcomingReminder> = emptyList(),
    val showDetailsOnLockScreen: Boolean = false,
    val pauseTracking: Boolean = false,
)

enum class ReminderKind {
    DAILY,
    UPCOMING,
}

data class ScheduledReminder(
    val kind: ReminderKind,
    val reminderId: Long? = null,
    val triggerAt: Instant,
)

data class ReminderNotificationContent(
    val title: String,
    val text: String,
    val visibilityPublic: Boolean,
)

fun DailyReminder.normalized(): DailyReminder = copy(
    hour = hour.coerceIn(0, 23),
    minute = minute.coerceIn(0, 59),
)

fun UpcomingReminder.normalized(): UpcomingReminder = copy(
    offsetDays = offsetDays.coerceIn(MIN_REMINDER_OFFSET_DAYS, MAX_REMINDER_OFFSET_DAYS),
    hour = hour.coerceIn(0, 23),
    minute = minute.coerceIn(0, 59),
    label = label.trim().take(MAX_REMINDER_LABEL_LENGTH),
)

fun ReminderSettings.normalized(): ReminderSettings = copy(
    daily = daily.normalized(),
    upcoming = upcoming.map { it.normalized() },
)

fun reminderTargetDate(estimateDate: LocalDate, offsetDays: Int): LocalDate =
    estimateDate.plusDays(offsetDays.toLong())

fun reminderTriggerInstant(
    date: LocalDate,
    hour: Int,
    minute: Int,
    zone: ZoneId,
): Instant = date.atTime(hour, minute).atZone(zone).toInstant()

fun nextDailyReminderInstant(
    now: Instant,
    hour: Int,
    minute: Int,
    zone: ZoneId,
): Instant {
    val today = now.atZone(zone).toLocalDate()
    val todayTrigger = reminderTriggerInstant(today, hour, minute, zone)
    return if (todayTrigger.isAfter(now)) {
        todayTrigger
    } else {
        reminderTriggerInstant(today.plusDays(1), hour, minute, zone)
    }
}

fun buildReminderSchedule(
    settings: ReminderSettings,
    estimateDate: LocalDate?,
    now: Instant,
    zone: ZoneId,
): List<ScheduledReminder> {
    val normalized = settings.normalized()
    val scheduled = mutableListOf<ScheduledReminder>()

    if (normalized.daily.enabled) {
        scheduled += ScheduledReminder(
            kind = ReminderKind.DAILY,
            triggerAt = nextDailyReminderInstant(
                now = now,
                hour = normalized.daily.hour,
                minute = normalized.daily.minute,
                zone = zone,
            ),
        )
    }

    if (estimateDate != null) {
        normalized.upcoming
            .filter { it.enabled }
            .forEach { reminder ->
                val triggerAt = reminderTriggerInstant(
                    date = reminderTargetDate(estimateDate, reminder.offsetDays),
                    hour = reminder.hour,
                    minute = reminder.minute,
                    zone = zone,
                )
                if (triggerAt.isAfter(now)) {
                    scheduled += ScheduledReminder(
                        kind = ReminderKind.UPCOMING,
                        reminderId = reminder.id,
                        triggerAt = triggerAt,
                    )
                }
            }
    }

    return scheduled
}

fun reminderNotificationContent(
    genericTitle: String,
    genericText: String,
    label: String,
    showDetails: Boolean,
): ReminderNotificationContent {
    val trimmedLabel = label.trim()
    val showLabel = showDetails && trimmedLabel.isNotEmpty()
    return ReminderNotificationContent(
        title = if (showLabel) trimmedLabel else genericTitle,
        text = genericText,
        visibilityPublic = showLabel,
    )
}
