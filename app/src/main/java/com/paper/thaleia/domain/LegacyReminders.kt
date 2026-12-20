package com.paper.thaleia.domain

const val LEGACY_DAILY_ENABLED_KEY = "reminder_daily_enabled"
const val LEGACY_DAILY_TIME_KEY = "reminder_daily_time"
const val LEGACY_PERIOD_ENABLED_KEY = "reminder_period_enabled"
const val LEGACY_PERIOD_TIME_KEY = "reminder_period_time"
const val LEGACY_PERIOD_OFFSET_DAYS_KEY = "reminder_period_offset_days"
const val LEGACY_PERIOD_DAYS_BEFORE_KEY = "reminder_period_days_before"

val LEGACY_REMINDER_KEYS: Set<String> = setOf(
    LEGACY_DAILY_ENABLED_KEY,
    LEGACY_DAILY_TIME_KEY,
    LEGACY_PERIOD_ENABLED_KEY,
    LEGACY_PERIOD_TIME_KEY,
    LEGACY_PERIOD_OFFSET_DAYS_KEY,
    LEGACY_PERIOD_DAYS_BEFORE_KEY,
)

private val LEGACY_PERIOD_KEYS = setOf(
    LEGACY_PERIOD_ENABLED_KEY,
    LEGACY_PERIOD_TIME_KEY,
    LEGACY_PERIOD_OFFSET_DAYS_KEY,
    LEGACY_PERIOD_DAYS_BEFORE_KEY,
)

/**
 * Migrates the two old fixed-reminder settings if any of their compatibility
 * keys exist. Legacy times are minutes since midnight or "HH:mm" strings.
 */
fun migrateLegacyReminderSettings(values: Map<String, *>): ReminderSettings? {
    if (values.keys.none { it in LEGACY_REMINDER_KEYS }) return null

    val dailyTime = parseLegacyTime(values[LEGACY_DAILY_TIME_KEY])
    val daily = DailyReminder(
        enabled = values[LEGACY_DAILY_ENABLED_KEY] as? Boolean ?: false,
        hour = dailyTime?.first ?: DEFAULT_REMINDER_HOUR,
        minute = dailyTime?.second ?: DEFAULT_REMINDER_MINUTE,
    )

    val upcoming = if (values.keys.any { it in LEGACY_PERIOD_KEYS }) {
        val periodTime = parseLegacyTime(values[LEGACY_PERIOD_TIME_KEY])
        val offset = (values[LEGACY_PERIOD_OFFSET_DAYS_KEY] as? Number)?.toInt()
            ?: (values[LEGACY_PERIOD_DAYS_BEFORE_KEY] as? Number)?.toInt()?.let { -it }
            ?: DEFAULT_UPCOMING_REMINDER_OFFSET_DAYS
        listOf(
            UpcomingReminder(
                id = 1L,
                offsetDays = offset,
                hour = periodTime?.first ?: DEFAULT_REMINDER_HOUR,
                minute = periodTime?.second ?: DEFAULT_REMINDER_MINUTE,
                enabled = values[LEGACY_PERIOD_ENABLED_KEY] as? Boolean ?: false,
            ).normalized(),
        )
    } else {
        emptyList()
    }

    return ReminderSettings(daily = daily.normalized(), upcoming = upcoming)
}

private fun parseLegacyTime(value: Any?): Pair<Int, Int>? = when (value) {
    is Number -> minutesSinceMidnightToTime(value.toInt())
    is String -> {
        val trimmed = value.trim()
        val parts = trimmed.split(":")
        if (parts.size == 2) {
            val hour = parts[0].toIntOrNull()
            val minute = parts[1].toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                hour to minute
            } else {
                null
            }
        } else {
            trimmed.toIntOrNull()?.let(::minutesSinceMidnightToTime)
        }
    }
    else -> null
}

private fun minutesSinceMidnightToTime(minutes: Int): Pair<Int, Int>? =
    minutes.takeIf { it in 0 until 24 * 60 }?.let { it / 60 to it % 60 }
