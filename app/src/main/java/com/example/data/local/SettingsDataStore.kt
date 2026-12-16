package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sleepSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "sleep_settings")

data class SleepSettings(
    val sleepGoalMinutes: Int = 480,             // Default 8 hours
    val inactivityThresholdMinutes: Int = 60,    // Default 60 minutes
    val autoDetectEnabled: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SLEEP_GOAL_MINUTES = intPreferencesKey("sleep_goal_minutes")
        val INACTIVITY_THRESHOLD_MINUTES = intPreferencesKey("inactivity_threshold_minutes")
        val AUTO_DETECT_ENABLED = booleanPreferencesKey("auto_detect_enabled")
    }

    val settingsFlow: Flow<SleepSettings> = context.sleepSettingsDataStore.data.map { prefs ->
        SleepSettings(
            sleepGoalMinutes = prefs[Keys.SLEEP_GOAL_MINUTES] ?: 480,
            inactivityThresholdMinutes = prefs[Keys.INACTIVITY_THRESHOLD_MINUTES] ?: 60,
            autoDetectEnabled = prefs[Keys.AUTO_DETECT_ENABLED] ?: true
        )
    }

    suspend fun getSettingsOnce(): SleepSettings = settingsFlow.first()

    suspend fun setSleepGoalMinutes(minutes: Int) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.SLEEP_GOAL_MINUTES] = minutes.coerceIn(240, 720)
        }
    }

    suspend fun setInactivityThresholdMinutes(minutes: Int) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.INACTIVITY_THRESHOLD_MINUTES] = minutes.coerceIn(30, 240)
        }
    }

    suspend fun setAutoDetectEnabled(enabled: Boolean) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_DETECT_ENABLED] = enabled
        }
    }

    suspend fun applyAll(settings: SleepSettings) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.SLEEP_GOAL_MINUTES] = settings.sleepGoalMinutes.coerceIn(240, 720)
            prefs[Keys.INACTIVITY_THRESHOLD_MINUTES] = settings.inactivityThresholdMinutes.coerceIn(30, 240)
            prefs[Keys.AUTO_DETECT_ENABLED] = settings.autoDetectEnabled
        }
    }
}
