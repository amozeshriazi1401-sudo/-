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
    val sleepGoalMinutes: Int = 480,              // Default 8 hours (derived from schedule or manual)
    val inactivityThresholdMinutes: Int = 60,     // Minimum continuous rest to propose sleep
    val autoDetectEnabled: Boolean = true,
    // Smart sleep detection accuracy settings
    val sleepOnsetLatencyMinutes: Int = 15,       // Time between putting phone down & falling asleep
    val briefWakeGraceMinutes: Int = 4,           // Short phone checks / alarm snoozes ignored inside sleep
    val wakeBeforePickupMinutes: Int = 0,         // Optional offset if user wakes before grabbing phone
    val ignoreAlarmAppsEnabled: Boolean = true,   // Treat clock/alarm interactions as snooze/wake hints
    // Target sleep schedule for Sleep Guidance Coach
    val targetBedtimeHour: Int = 23,
    val targetBedtimeMinute: Int = 30,
    val targetWakeHour: Int = 7,
    val targetWakeMinute: Int = 30,
    val screenOffBeforeSleepMinutes: Int = 20,    // Put phone down X minutes before closing eyes
    val inBedBeforePhoneOffMinutes: Int = 15      // Get into bed X minutes before putting phone away
) {
    val computedScheduleGoalMinutes: Int
        get() {
            val startTotal = targetBedtimeHour * 60 + targetBedtimeMinute
            val endTotal = targetWakeHour * 60 + targetWakeMinute
            return if (startTotal >= endTotal) {
                (24 * 60 - startTotal) + endTotal
            } else {
                (endTotal - startTotal).coerceAtLeast(60)
            }
        }
}

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SLEEP_GOAL_MINUTES = intPreferencesKey("sleep_goal_minutes")
        val INACTIVITY_THRESHOLD_MINUTES = intPreferencesKey("inactivity_threshold_minutes")
        val AUTO_DETECT_ENABLED = booleanPreferencesKey("auto_detect_enabled")
        val SLEEP_ONSET_LATENCY_MINUTES = intPreferencesKey("sleep_onset_latency_minutes")
        val BRIEF_WAKE_GRACE_MINUTES = intPreferencesKey("brief_wake_grace_minutes")
        val WAKE_BEFORE_PICKUP_MINUTES = intPreferencesKey("wake_before_pickup_minutes")
        val IGNORE_ALARM_APPS_ENABLED = booleanPreferencesKey("ignore_alarm_apps_enabled")
        val TARGET_BEDTIME_HOUR = intPreferencesKey("target_bedtime_hour")
        val TARGET_BEDTIME_MINUTE = intPreferencesKey("target_bedtime_minute")
        val TARGET_WAKE_HOUR = intPreferencesKey("target_wake_hour")
        val TARGET_WAKE_MINUTE = intPreferencesKey("target_wake_minute")
        val SCREEN_OFF_BEFORE_SLEEP_MINUTES = intPreferencesKey("screen_off_before_sleep_minutes")
        val IN_BED_BEFORE_PHONE_OFF_MINUTES = intPreferencesKey("in_bed_before_phone_off_minutes")
    }

    val settingsFlow: Flow<SleepSettings> = context.sleepSettingsDataStore.data.map { prefs ->
        val bedH = (prefs[Keys.TARGET_BEDTIME_HOUR] ?: 23).coerceIn(0, 23)
        val bedM = (prefs[Keys.TARGET_BEDTIME_MINUTE] ?: 30).coerceIn(0, 59)
        val wakeH = (prefs[Keys.TARGET_WAKE_HOUR] ?: 7).coerceIn(0, 23)
        val wakeM = (prefs[Keys.TARGET_WAKE_MINUTE] ?: 30).coerceIn(0, 59)
        val storedGoal = prefs[Keys.SLEEP_GOAL_MINUTES] ?: 480
        SleepSettings(
            sleepGoalMinutes = storedGoal.coerceIn(240, 720),
            inactivityThresholdMinutes = (prefs[Keys.INACTIVITY_THRESHOLD_MINUTES] ?: 60).coerceIn(30, 240),
            autoDetectEnabled = prefs[Keys.AUTO_DETECT_ENABLED] ?: true,
            sleepOnsetLatencyMinutes = (prefs[Keys.SLEEP_ONSET_LATENCY_MINUTES] ?: 15).coerceIn(0, 45),
            briefWakeGraceMinutes = (prefs[Keys.BRIEF_WAKE_GRACE_MINUTES] ?: 4).coerceIn(1, 15),
            wakeBeforePickupMinutes = (prefs[Keys.WAKE_BEFORE_PICKUP_MINUTES] ?: 0).coerceIn(0, 20),
            ignoreAlarmAppsEnabled = prefs[Keys.IGNORE_ALARM_APPS_ENABLED] ?: true,
            targetBedtimeHour = bedH,
            targetBedtimeMinute = bedM,
            targetWakeHour = wakeH,
            targetWakeMinute = wakeM,
            screenOffBeforeSleepMinutes = (prefs[Keys.SCREEN_OFF_BEFORE_SLEEP_MINUTES] ?: 20).coerceIn(10, 60),
            inBedBeforePhoneOffMinutes = (prefs[Keys.IN_BED_BEFORE_PHONE_OFF_MINUTES] ?: 15).coerceIn(0, 45)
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

    suspend fun setSleepOnsetLatencyMinutes(minutes: Int) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.SLEEP_ONSET_LATENCY_MINUTES] = minutes.coerceIn(0, 45)
        }
    }

    suspend fun setBriefWakeGraceMinutes(minutes: Int) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.BRIEF_WAKE_GRACE_MINUTES] = minutes.coerceIn(1, 15)
        }
    }

    suspend fun setWakeBeforePickupMinutes(minutes: Int) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.WAKE_BEFORE_PICKUP_MINUTES] = minutes.coerceIn(0, 20)
        }
    }

    suspend fun setIgnoreAlarmAppsEnabled(enabled: Boolean) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.IGNORE_ALARM_APPS_ENABLED] = enabled
        }
    }

    suspend fun setTargetSchedule(
        bedtimeHour: Int,
        bedtimeMinute: Int,
        wakeHour: Int,
        wakeMinute: Int
    ) {
        val bh = bedtimeHour.coerceIn(0, 23)
        val bm = bedtimeMinute.coerceIn(0, 59)
        val wh = wakeHour.coerceIn(0, 23)
        val wm = wakeMinute.coerceIn(0, 59)
        val startTotal = bh * 60 + bm
        val endTotal = wh * 60 + wm
        val goal = if (startTotal >= endTotal) {
            (24 * 60 - startTotal) + endTotal
        } else {
            endTotal - startTotal
        }.coerceIn(240, 720)

        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.TARGET_BEDTIME_HOUR] = bh
            prefs[Keys.TARGET_BEDTIME_MINUTE] = bm
            prefs[Keys.TARGET_WAKE_HOUR] = wh
            prefs[Keys.TARGET_WAKE_MINUTE] = wm
            prefs[Keys.SLEEP_GOAL_MINUTES] = goal
        }
    }

    suspend fun setWindDownBuffers(screenOffMinutes: Int, inBedMinutes: Int) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.SCREEN_OFF_BEFORE_SLEEP_MINUTES] = screenOffMinutes.coerceIn(10, 60)
            prefs[Keys.IN_BED_BEFORE_PHONE_OFF_MINUTES] = inBedMinutes.coerceIn(0, 45)
        }
    }

    suspend fun applyAll(settings: SleepSettings) {
        context.sleepSettingsDataStore.edit { prefs ->
            prefs[Keys.SLEEP_GOAL_MINUTES] = settings.sleepGoalMinutes.coerceIn(240, 720)
            prefs[Keys.INACTIVITY_THRESHOLD_MINUTES] = settings.inactivityThresholdMinutes.coerceIn(30, 240)
            prefs[Keys.AUTO_DETECT_ENABLED] = settings.autoDetectEnabled
            prefs[Keys.SLEEP_ONSET_LATENCY_MINUTES] = settings.sleepOnsetLatencyMinutes.coerceIn(0, 45)
            prefs[Keys.BRIEF_WAKE_GRACE_MINUTES] = settings.briefWakeGraceMinutes.coerceIn(1, 15)
            prefs[Keys.WAKE_BEFORE_PICKUP_MINUTES] = settings.wakeBeforePickupMinutes.coerceIn(0, 20)
            prefs[Keys.IGNORE_ALARM_APPS_ENABLED] = settings.ignoreAlarmAppsEnabled
            prefs[Keys.TARGET_BEDTIME_HOUR] = settings.targetBedtimeHour.coerceIn(0, 23)
            prefs[Keys.TARGET_BEDTIME_MINUTE] = settings.targetBedtimeMinute.coerceIn(0, 59)
            prefs[Keys.TARGET_WAKE_HOUR] = settings.targetWakeHour.coerceIn(0, 23)
            prefs[Keys.TARGET_WAKE_MINUTE] = settings.targetWakeMinute.coerceIn(0, 59)
            prefs[Keys.SCREEN_OFF_BEFORE_SLEEP_MINUTES] = settings.screenOffBeforeSleepMinutes.coerceIn(10, 60)
            prefs[Keys.IN_BED_BEFORE_PHONE_OFF_MINUTES] = settings.inBedBeforePhoneOffMinutes.coerceIn(0, 45)
        }
    }
}
