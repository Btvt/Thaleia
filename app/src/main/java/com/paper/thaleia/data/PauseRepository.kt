package com.paper.thaleia.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pause_settings")

data class PauseState(
    val isPaused: Boolean = false,
    val pauseStartDate: Long? = null // Store as epoch day
)

class PauseRepository(private val context: Context) {
    
    private val isPausedKey = booleanPreferencesKey("is_paused")
    private val pauseStartDateKey = longPreferencesKey("pause_start_date")
    
    fun getPauseState(): Flow<PauseState> {
        return context.dataStore.data.map { preferences ->
            val isPaused = preferences[isPausedKey] ?: false
            val pauseStartDate = preferences[pauseStartDateKey]
            
            PauseState(
                isPaused = isPaused,
                pauseStartDate = pauseStartDate
            )
        }
    }
    
    suspend fun setPauseState(isPaused: Boolean, pauseStartDate: Long? = null) {
        context.dataStore.edit { preferences ->
            preferences[isPausedKey] = isPaused
            if (pauseStartDate != null) {
                preferences[pauseStartDateKey] = pauseStartDate
            } else if (!isPaused) {
                // Clear the start date when pausing is turned off
                preferences.remove(pauseStartDateKey)
            }
        }
    }
    
    suspend fun clearPauseState() {
        context.dataStore.edit { preferences ->
            preferences.remove(isPausedKey)
            preferences.remove(pauseStartDateKey)
        }
    }
}