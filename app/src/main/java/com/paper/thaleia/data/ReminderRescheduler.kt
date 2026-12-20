package com.paper.thaleia.data

import java.time.LocalDate

class ReminderRescheduler(
    private val settingsStore: SettingsStore,
    private val scheduler: ReminderScheduler,
) {
    suspend fun reschedule(estimateDate: LocalDate?) {
        scheduler.reschedule(settingsStore.loadReminderSettings(), estimateDate)
    }
}
