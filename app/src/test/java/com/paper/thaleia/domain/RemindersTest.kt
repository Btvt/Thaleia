package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class RemindersTest {
    private val zone = ZoneOffset.UTC
    private val now = Instant.parse("2025-05-01T08:00:00Z")
    private val estimate = LocalDate.of(2025, 5, 10)

    @Test
    fun `relative reminder dates support before on and after the estimate`() {
        assertEquals(LocalDate.of(2025, 5, 8), reminderTargetDate(estimate, -2))
        assertEquals(LocalDate.of(2025, 5, 10), reminderTargetDate(estimate, 0))
        assertEquals(LocalDate.of(2025, 5, 13), reminderTargetDate(estimate, 3))
    }

    @Test
    fun `schedule includes daily and upcoming reminders with their target times`() {
        val settings = ReminderSettings(
            daily = DailyReminder(enabled = true, hour = 9, minute = 30),
            upcoming = listOf(
                UpcomingReminder(id = 1L, offsetDays = -2, hour = 8, minute = 15),
                UpcomingReminder(id = 2L, offsetDays = 0, hour = 8, minute = 15),
                UpcomingReminder(id = 3L, offsetDays = 3, hour = 10, minute = 0),
            ),
        )

        val schedule = buildReminderSchedule(settings, estimate, now, zone)

        assertEquals(4, schedule.size)
        assertEquals(
            Instant.parse("2025-05-01T09:30:00Z"),
            schedule.single { it.kind == ReminderKind.DAILY }.triggerAt,
        )
        val upcoming = schedule
            .filter { it.kind == ReminderKind.UPCOMING }
            .associateBy { it.reminderId }
        assertEquals(Instant.parse("2025-05-08T08:15:00Z"), upcoming.getValue(1L).triggerAt)
        assertEquals(Instant.parse("2025-05-10T08:15:00Z"), upcoming.getValue(2L).triggerAt)
        assertEquals(Instant.parse("2025-05-13T10:00:00Z"), upcoming.getValue(3L).triggerAt)
    }

    @Test
    fun `upcoming reminders without an estimate are skipped while daily still schedules`() {
        val settings = ReminderSettings(
            daily = DailyReminder(enabled = true, hour = 9, minute = 30),
            upcoming = listOf(UpcomingReminder(id = 1L, offsetDays = 0)),
        )

        val schedule = buildReminderSchedule(settings, estimateDate = null, now = now, zone = zone)

        assertEquals(listOf(ReminderKind.DAILY), schedule.map { it.kind })
    }

    @Test
    fun `upcoming targets in the past or exactly now are skipped`() {
        val settings = ReminderSettings(
            daily = DailyReminder(enabled = false),
            upcoming = listOf(
                UpcomingReminder(id = 1L, offsetDays = -2, hour = 8, minute = 15),
                UpcomingReminder(id = 2L, offsetDays = 0, hour = 8, minute = 15),
            ),
        )

        val schedule = buildReminderSchedule(
            settings = settings,
            estimateDate = LocalDate.of(2025, 4, 30),
            now = now,
            zone = zone,
        )
        assertTrue(schedule.isEmpty())

        val exactlyNow = settings.copy(
            upcoming = listOf(UpcomingReminder(id = 1L, offsetDays = 0, hour = 8, minute = 0)),
        )
        assertTrue(
            buildReminderSchedule(
                settings = exactlyNow,
                estimateDate = LocalDate.of(2025, 5, 1),
                now = now,
                zone = zone,
            ).isEmpty(),
        )
    }

    @Test
    fun `disabled reminders are omitted`() {
        val settings = ReminderSettings(
            daily = DailyReminder(enabled = false),
            upcoming = listOf(UpcomingReminder(id = 1L, offsetDays = 0, enabled = false)),
        )

        assertTrue(buildReminderSchedule(settings, estimate, now, zone).isEmpty())
    }

    @Test
    fun `daily reminder uses the next day after today's time has passed`() {
        val laterToday = Instant.parse("2025-05-01T10:00:00Z")
        assertEquals(
            Instant.parse("2025-05-02T09:30:00Z"),
            nextDailyReminderInstant(laterToday, 9, 30, zone),
        )
        assertEquals(
            Instant.parse("2025-05-01T09:30:00Z"),
            nextDailyReminderInstant(now, 9, 30, zone),
        )
    }

    @Test
    fun `notification content never includes a label unless details are shown`() {
        val hidden = reminderNotificationContent(
            genericTitle = "Thaleia reminder",
            genericText = "Open Thaleia to check in",
            label = "Private label",
            showDetails = false,
        )
        assertFalse(hidden.visibilityPublic)
        assertEquals("Thaleia reminder", hidden.title)
        assertEquals("Open Thaleia to check in", hidden.text)

        val shown = reminderNotificationContent(
            genericTitle = "Thaleia reminder",
            genericText = "Open Thaleia to check in",
            label = "Private label",
            showDetails = true,
        )
        assertTrue(shown.visibilityPublic)
        assertEquals("Private label", shown.title)
        assertEquals("Open Thaleia to check in", shown.text)

        val blankLabel = reminderNotificationContent(
            genericTitle = "Thaleia reminder",
            genericText = "Open Thaleia to check in",
            label = "   ",
            showDetails = true,
        )
        assertFalse(blankLabel.visibilityPublic)
        assertEquals("Thaleia reminder", blankLabel.title)
    }

    @Test
    fun `normalization clamps times and offsets and trims labels`() {
        val normalized = ReminderSettings(
            daily = DailyReminder(hour = 25, minute = -1),
            upcoming = listOf(
                UpcomingReminder(
                    id = 1L,
                    offsetDays = 999,
                    hour = -2,
                    minute = 70,
                    label = "  a label that is definitely longer than the maximum allowed length  ",
                ),
            ),
        ).normalized()

        assertEquals(DailyReminder(hour = 23, minute = 0), normalized.daily)
        val reminder = normalized.upcoming.single()
        assertEquals(MAX_REMINDER_OFFSET_DAYS, reminder.offsetDays)
        assertEquals(0, reminder.hour)
        assertEquals(59, reminder.minute)
        assertEquals(MAX_REMINDER_LABEL_LENGTH, reminder.label.length)
        assertFalse(reminder.label.startsWith(" "))
    }
}
