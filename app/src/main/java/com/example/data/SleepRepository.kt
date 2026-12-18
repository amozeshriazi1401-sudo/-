package com.example.data

import android.net.Uri
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPayload
import com.example.data.backup.BackupResult
import com.example.data.local.DismissedSuggestionEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SleepDao
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepSettings
import com.example.data.local.SleepType
import com.example.data.usage.DailyUsageSnapshot
import com.example.data.usage.DetectedSleepSuggestion
import com.example.data.usage.UsageTrackerRepository
import com.example.util.DayBounds
import kotlinx.coroutines.flow.Flow

class SleepRepository(
    private val sleepDao: SleepDao,
    private val settingsDataStore: SettingsDataStore,
    private val usageTracker: UsageTrackerRepository,
    private val backupManager: BackupManager
) {

    val allSessionsFlow: Flow<List<SleepSessionEntity>> = sleepDao.observeAllSessions()
    val allDismissedFlow: Flow<List<DismissedSuggestionEntity>> = sleepDao.observeAllDismissed()
    val settingsFlow: Flow<SleepSettings> = settingsDataStore.settingsFlow

    fun hasUsagePermission(): Boolean = usageTracker.hasUsageStatsPermission()

    suspend fun loadDailyUsage(
        dayBounds: DayBounds,
        settings: SleepSettings,
        confirmedSleeps: List<SleepSessionEntity>,
        dismissed: List<DismissedSuggestionEntity>
    ): DailyUsageSnapshot {
        return usageTracker.loadDailyUsage(
            dayStartMillis = dayBounds.startMillis,
            dayEndMillis = dayBounds.endMillis,
            settings = settings,
            confirmedSleeps = confirmedSleeps,
            dismissedSuggestions = dismissed
        )
    }

    suspend fun saveSleepSession(session: SleepSessionEntity): Long {
        return if (session.id == 0L) {
            sleepDao.insertSession(session)
        } else {
            sleepDao.updateSession(session)
            session.id
        }
    }

    suspend fun deleteSleepSession(id: Long) {
        sleepDao.deleteSessionById(id)
    }

    suspend fun confirmSuggestion(
        suggestion: DetectedSleepSuggestion,
        overrideType: SleepType = suggestion.suggestedType
    ) {
        sleepDao.insertSession(
            SleepSessionEntity(
                startMillis = suggestion.startMillis,
                endMillis = suggestion.endMillis,
                type = overrideType,
                isAutoDetected = true,
                qualityRating = if (suggestion.briefWakeCount + suggestion.alarmDismissCount >= 3) 3 else 4,
                note = suggestion.wakeReasonFa.ifBlank { "تشخیص خودکار از سکون گوشی" },
                briefWakeCount = suggestion.briefWakeCount,
                alarmDismissCount = suggestion.alarmDismissCount,
                wakeReason = suggestion.wakeReasonFa
            )
        )
    }

    suspend fun dismissSuggestion(suggestion: DetectedSleepSuggestion) {
        sleepDao.insertDismissed(
            DismissedSuggestionEntity(
                signature = suggestion.signature,
                startMillis = suggestion.rawStartMillis,
                endMillis = suggestion.rawEndMillis
            )
        )
    }

    suspend fun updateSleepGoalMinutes(minutes: Int) {
        settingsDataStore.setSleepGoalMinutes(minutes)
    }

    suspend fun updateInactivityThresholdMinutes(minutes: Int) {
        settingsDataStore.setInactivityThresholdMinutes(minutes)
    }

    suspend fun updateAutoDetectEnabled(enabled: Boolean) {
        settingsDataStore.setAutoDetectEnabled(enabled)
    }

    suspend fun updateSleepOnsetLatencyMinutes(minutes: Int) {
        settingsDataStore.setSleepOnsetLatencyMinutes(minutes)
    }

    suspend fun updateBriefWakeGraceMinutes(minutes: Int) {
        settingsDataStore.setBriefWakeGraceMinutes(minutes)
    }

    suspend fun updateWakeBeforePickupMinutes(minutes: Int) {
        settingsDataStore.setWakeBeforePickupMinutes(minutes)
    }

    suspend fun updateIgnoreAlarmAppsEnabled(enabled: Boolean) {
        settingsDataStore.setIgnoreAlarmAppsEnabled(enabled)
    }

    suspend fun updateTargetSchedule(
        bedtimeHour: Int,
        bedtimeMinute: Int,
        wakeHour: Int,
        wakeMinute: Int
    ) {
        settingsDataStore.setTargetSchedule(bedtimeHour, bedtimeMinute, wakeHour, wakeMinute)
    }

    suspend fun updateWindDownBuffers(screenOffMinutes: Int, inBedMinutes: Int) {
        settingsDataStore.setWindDownBuffers(screenOffMinutes, inBedMinutes)
    }

    suspend fun exportBackup(uri: Uri): BackupResult {
        val payload = BackupPayload(
            settings = settingsDataStore.getSettingsOnce(),
            sessions = sleepDao.getAllSessionsOnce(),
            dismissedSuggestions = sleepDao.getAllDismissedOnce()
        )
        return backupManager.writeBackupToUri(uri, payload)
    }

    suspend fun importBackup(uri: Uri, replaceExisting: Boolean = true): BackupResult {
        val parsed = backupManager.readBackupFromUri(uri)
        return parsed.fold(
            onSuccess = { payload ->
                if (replaceExisting) {
                    sleepDao.deleteAllSessions()
                    sleepDao.deleteAllDismissed()
                }
                sleepDao.insertSessions(payload.sessions)
                sleepDao.insertDismissedList(payload.dismissedSuggestions)
                settingsDataStore.applyAll(payload.settings)
                BackupResult.ImportSuccess(payload.sessions.size)
            },
            onFailure = { error ->
                BackupResult.Failure(error.message ?: "خطا در بازیابی پشتیبان")
            }
        )
    }
}
