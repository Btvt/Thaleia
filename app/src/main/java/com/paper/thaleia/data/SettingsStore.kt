package com.paper.thaleia.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class SettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    suspend fun clear() {
        withContext(Dispatchers.IO) {
            if (!preferences.edit().clear().commit()) {
                throw IOException("Could not clear settings")
            }
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "thaleia_settings"
    }
}

fun interface ReminderScheduler {
    suspend fun cancelAll()
}

object NoOpReminderScheduler : ReminderScheduler {
    override suspend fun cancelAll() = Unit
}
