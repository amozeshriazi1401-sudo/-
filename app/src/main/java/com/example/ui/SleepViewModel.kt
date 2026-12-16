package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SleepRepository
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupResult
import com.example.data.local.AppDatabase
import com.example.data.local.DismissedSuggestionEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepSettings
import com.example.data.local.SleepType
import com.example.data.usage.DailyUsageSnapshot
import com.example.data.usage.DetectedSleepSuggestion
import com.example.data.usage.HourlyTimelineGroup
import com.example.data.usage.UsageTrackerRepository
import com.example.util.DailySleepSummary
import com.example.util.DayBarPoint
import com.example.util.DayBounds
import com.example.util.JalaliCalendar
import com.example.util.SleepScoreCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SleepEditorState(
    val editingSessionId: Long? = null,
    val fromSuggestionSignature: String? = null,
    val dayStartMillis: Long,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val type: SleepType,
    val qualityRating: Int = 4,
    val note: String = "",
    val isAutoDetected: Boolean = false
)

data class WeeklyStatsSummary(
    val averageSleepMinutes: Long,
    val goalReachedDays: Int,
    val averageScore: Int?,
    val totalNapsCount: Int
)

data class SleepUiState(
    val selectedDayOffset: Int = 0,
    val dayBounds: DayBounds = JalaliCalendar.getDayBoundsForOffset(0),
    val fullJalaliDate: String = JalaliCalendar.formatFullJalaliDate(System.currentTimeMillis()),
    val relativeDayLabel: String = "امروز",
    val settings: SleepSettings = SleepSettings(),
    val dailySummary: DailySleepSummary = DailySleepSummary(0L, 0L, 0L, null, null, null, "بدون داده"),
    val daySessions: List<SleepSessionEntity> = emptyList(),
    val timelineSleeps: List<SleepSessionEntity> = emptyList(),
    val usageSnapshot: DailyUsageSnapshot = DailyUsageSnapshot(
        hasPermission = false,
        activeBlocks = emptyList(),
        suggestedSleeps = emptyList(),
        appUsages = emptyList(),
        totalScreenOnMillis = 0L
    ),
    val weeklyBars: List<DayBarPoint> = emptyList(),
    val weeklyStats: WeeklyStatsSummary = WeeklyStatsSummary(0L, 0, null, 0),
    val hourlyTimeline: List<HourlyTimelineGroup> = emptyList(),
    val timelineAscending: Boolean = true,
    val timelineIncludeSleep: Boolean = true,
    val isLoadingUsage: Boolean = false,
    val editorState: SleepEditorState? = null,
    val statusMessage: String? = null
)

class SleepViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SleepRepository by lazy {
        val db = AppDatabase.getInstance(application)
        SleepRepository(
            sleepDao = db.sleepDao(),
            settingsDataStore = SettingsDataStore(application),
            usageTracker = UsageTrackerRepository(application),
            backupManager = BackupManager(application)
        )
    }

    private val selectedDayOffsetFlow = MutableStateFlow(0)
    private val refreshTriggerFlow = MutableStateFlow(0)
    private val timelineAscendingFlow = MutableStateFlow(true)
    private val timelineIncludeSleepFlow = MutableStateFlow(true)
    private val usageSnapshotFlow = MutableStateFlow(
        DailyUsageSnapshot(
            hasPermission = repository.hasUsagePermission(),
            activeBlocks = emptyList(),
            suggestedSleeps = emptyList(),
            appUsages = emptyList(),
            appSessions = emptyList(),
            totalScreenOnMillis = 0L
        )
    )
    private val isLoadingUsageFlow = MutableStateFlow(false)
    private val editorStateFlow = MutableStateFlow<SleepEditorState?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        selectedDayOffsetFlow,
        repository.allSessionsFlow,
        repository.allDismissedFlow,
        repository.settingsFlow,
        refreshTriggerFlow
    ) { offset, sessions, dismissed, settings, _ ->
        Quad(offset, sessions, dismissed, settings)
    }

    private val timelinePrefsFlow = combine(
        timelineAscendingFlow,
        timelineIncludeSleepFlow
    ) { asc, includeSleep -> asc to includeSleep }

    val uiState: StateFlow<SleepUiState> = combine(
        baseDataFlow,
        usageSnapshotFlow,
        timelinePrefsFlow,
        isLoadingUsageFlow,
        editorStateFlow,
        statusMessageFlow
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val base = args[0] as Quad<Int, List<SleepSessionEntity>, List<DismissedSuggestionEntity>, SleepSettings>
        val usage = args[1] as DailyUsageSnapshot
        @Suppress("UNCHECKED_CAST")
        val timelinePrefs = args[2] as Pair<Boolean, Boolean>
        val loadingUsage = args[3] as Boolean
        val editor = args[4] as SleepEditorState?
        val statusMsg = args[5] as String?

        val (offset, sessions, _, settings) = base
        val (ascending, includeSleep) = timelinePrefs
        val bounds = JalaliCalendar.getDayBoundsForOffset(offset)
        val dailySummary = SleepScoreCalculator.calculateDailySummary(
            dayBounds = bounds,
            allSessions = sessions,
            sleepGoalMinutes = settings.sleepGoalMinutes
        )
        val daySessions = SleepScoreCalculator.sessionsAttributedToDay(
            allSessions = sessions,
            dayStartMillis = bounds.startMillis,
            dayEndMillis = bounds.endMillis
        )
        val timelineSleeps = SleepScoreCalculator.sessionsOverlappingDay(
            allSessions = sessions,
            dayStartMillis = bounds.startMillis,
            dayEndMillis = bounds.endMillis
        )
        val weeklyBars = SleepScoreCalculator.buildSevenDayChart(
            selectedDayOffset = offset,
            allSessions = sessions
        )
        val daysWithData = weeklyBars.filter { it.totalMinutes > 0L }
        val avgSleep = if (daysWithData.isNotEmpty()) {
            daysWithData.sumOf { it.totalMinutes } / daysWithData.size
        } else {
            0L
        }
        val goalReached = weeklyBars.count { it.totalMinutes >= settings.sleepGoalMinutes }
        val weekScores = (-6..0).mapNotNull { rel ->
            val b = JalaliCalendar.getDayBoundsForOffset(offset + rel)
            SleepScoreCalculator.calculateDailySummary(b, sessions, settings.sleepGoalMinutes).regularityScore
        }
        val avgScore = if (weekScores.isNotEmpty()) weekScores.average().toInt() else null
        val weekStart = JalaliCalendar.getDayBoundsForOffset(offset - 6).startMillis
        val totalNaps = sessions.count {
            it.type == SleepType.NAP && it.endMillis in weekStart until bounds.endMillis
        }

        val relLabel = when (offset) {
            0 -> "امروز"
            -1 -> "دیروز"
            else -> "${JalaliCalendar.formatIntFa(-offset)} روز پیش"
        }

        val rawGroups = UsageTrackerRepository.buildHourlyVerticalTimeline(
            dayStartMillis = bounds.startMillis,
            dayEndMillis = bounds.endMillis,
            appSessions = usage.appSessions,
            timelineSleeps = timelineSleeps,
            suggestedSleeps = usage.suggestedSleeps,
            includeSleepBlocks = includeSleep
        )
        val orderedGroups = if (ascending) {
            rawGroups
        } else {
            rawGroups.reversed().map { g -> g.copy(items = g.items.reversed()) }
        }

        SleepUiState(
            selectedDayOffset = offset,
            dayBounds = bounds,
            fullJalaliDate = JalaliCalendar.formatFullJalaliDate(bounds.startMillis),
            relativeDayLabel = relLabel,
            settings = settings,
            dailySummary = dailySummary,
            daySessions = daySessions,
            timelineSleeps = timelineSleeps,
            usageSnapshot = usage,
            weeklyBars = weeklyBars,
            weeklyStats = WeeklyStatsSummary(
                averageSleepMinutes = avgSleep,
                goalReachedDays = goalReached,
                averageScore = avgScore,
                totalNapsCount = totalNaps
            ),
            hourlyTimeline = orderedGroups,
            timelineAscending = ascending,
            timelineIncludeSleep = includeSleep,
            isLoadingUsage = loadingUsage,
            editorState = editor,
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SleepUiState()
    )

    init {
        viewModelScope.launch {
            baseDataFlow.collect { (offset, sessions, dismissed, settings) ->
                refreshUsageInternal(offset, sessions, dismissed, settings)
            }
        }
    }

    fun selectDayOffset(offset: Int) {
        selectedDayOffsetFlow.value = offset.coerceAtMost(0)
    }

    fun previousDay() {
        selectedDayOffsetFlow.value = selectedDayOffsetFlow.value - 1
    }

    fun nextDay() {
        if (selectedDayOffsetFlow.value < 0) {
            selectedDayOffsetFlow.value = selectedDayOffsetFlow.value + 1
        }
    }

    fun refreshUsage() {
        refreshTriggerFlow.value += 1
    }

    fun setTimelineAscending(ascending: Boolean) {
        timelineAscendingFlow.value = ascending
    }

    fun setTimelineIncludeSleep(includeSleep: Boolean) {
        timelineIncludeSleepFlow.value = includeSleep
    }

    private suspend fun refreshUsageInternal(
        offset: Int,
        sessions: List<SleepSessionEntity>,
        dismissed: List<DismissedSuggestionEntity>,
        settings: SleepSettings
    ) {
        isLoadingUsageFlow.value = true
        try {
            val bounds = JalaliCalendar.getDayBoundsForOffset(offset)
            val snap = repository.loadDailyUsage(
                dayBounds = bounds,
                settings = settings,
                confirmedSleeps = sessions,
                dismissed = dismissed
            )
            usageSnapshotFlow.value = snap
        } finally {
            isLoadingUsageFlow.value = false
        }
    }

    fun openNewSleepEditor(defaultType: SleepType = SleepType.NIGHT_SLEEP) {
        val bounds = JalaliCalendar.getDayBoundsForOffset(selectedDayOffsetFlow.value)
        editorStateFlow.value = if (defaultType == SleepType.NIGHT_SLEEP) {
            SleepEditorState(
                dayStartMillis = bounds.startMillis,
                startHour = 23,
                startMinute = 30,
                endHour = 7,
                endMinute = 0,
                type = SleepType.NIGHT_SLEEP
            )
        } else {
            SleepEditorState(
                dayStartMillis = bounds.startMillis,
                startHour = 14,
                startMinute = 0,
                endHour = 14,
                endMinute = 45,
                type = SleepType.NAP
            )
        }
    }

    fun openEditSession(session: SleepSessionEntity) {
        val (sh, sm) = JalaliCalendar.getHourAndMinute(session.startMillis)
        val (eh, em) = JalaliCalendar.getHourAndMinute(session.endMillis)
        val endBounds = JalaliCalendar.getDayBoundsForOffset(selectedDayOffsetFlow.value)
        editorStateFlow.value = SleepEditorState(
            editingSessionId = session.id,
            dayStartMillis = endBounds.startMillis,
            startHour = sh,
            startMinute = sm,
            endHour = eh,
            endMinute = em,
            type = session.type,
            qualityRating = session.qualityRating,
            note = session.note,
            isAutoDetected = session.isAutoDetected
        )
    }

    fun openEditSuggestion(suggestion: DetectedSleepSuggestion) {
        val (sh, sm) = JalaliCalendar.getHourAndMinute(suggestion.startMillis)
        val (eh, em) = JalaliCalendar.getHourAndMinute(suggestion.endMillis)
        val bounds = JalaliCalendar.getDayBoundsForOffset(selectedDayOffsetFlow.value)
        editorStateFlow.value = SleepEditorState(
            fromSuggestionSignature = suggestion.signature,
            dayStartMillis = bounds.startMillis,
            startHour = sh,
            startMinute = sm,
            endHour = eh,
            endMinute = em,
            type = suggestion.suggestedType,
            qualityRating = 4,
            note = "تاییدشده از بازه سکون",
            isAutoDetected = true
        )
    }

    fun updateEditorState(transform: (SleepEditorState) -> SleepEditorState) {
        editorStateFlow.value?.let { current ->
            editorStateFlow.value = transform(current)
        }
    }

    fun closeEditor() {
        editorStateFlow.value = null
    }

    fun saveEditor() {
        val editor = editorStateFlow.value ?: return
        val endMillis = JalaliCalendar.millisFromDayAndTime(
            editor.dayStartMillis,
            editor.endHour,
            editor.endMinute
        )
        var startMillis = JalaliCalendar.millisFromDayAndTime(
            editor.dayStartMillis,
            editor.startHour,
            editor.startMinute
        )
        // If start time is >= end time (e.g., 23:30 to 07:00), interpret start as previous evening
        if (startMillis >= endMillis) {
            startMillis -= 86_400_000L
        }
        if (endMillis - startMillis < 5 * 60_000L) {
            statusMessageFlow.value = "مدت خواب باید حداقل ۵ دقیقه باشد"
            return
        }

        viewModelScope.launch {
            val entity = SleepSessionEntity(
                id = editor.editingSessionId ?: 0L,
                startMillis = startMillis,
                endMillis = endMillis,
                type = editor.type,
                isAutoDetected = editor.isAutoDetected,
                qualityRating = editor.qualityRating,
                note = editor.note.trim()
            )
            repository.saveSleepSession(entity)
            editorStateFlow.value = null
            statusMessageFlow.value = if (editor.editingSessionId == null) {
                "بازه خواب با موفقیت ثبت شد"
            } else {
                "تغییرات بازه خواب ذخیره شد"
            }
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSleepSession(id)
            editorStateFlow.value = null
            statusMessageFlow.value = "بازه خواب حذف شد"
        }
    }

    fun quickConfirmSuggestion(suggestion: DetectedSleepSuggestion) {
        viewModelScope.launch {
            repository.confirmSuggestion(suggestion)
            statusMessageFlow.value = "بازه خواب پیشنهادی تایید و ذخیره شد"
        }
    }

    fun dismissSuggestion(suggestion: DetectedSleepSuggestion) {
        viewModelScope.launch {
            repository.dismissSuggestion(suggestion)
            statusMessageFlow.value = "بازه پیشنهادی نادیده گرفته شد"
        }
    }

    fun updateSleepGoalMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateSleepGoalMinutes(minutes)
        }
    }

    fun updateInactivityThresholdMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateInactivityThresholdMinutes(minutes)
        }
    }

    fun updateAutoDetectEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateAutoDetectEnabled(enabled)
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            when (val res = repository.exportBackup(uri)) {
                is BackupResult.ExportSuccess -> {
                    statusMessageFlow.value = "پشتیبان‌گیری با موفقیت انجام شد (${JalaliCalendar.formatIntFa(res.sessionCount)} رکورد)"
                }
                is BackupResult.Failure -> {
                    statusMessageFlow.value = res.messageFa
                }
                else -> Unit
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            when (val res = repository.importBackup(uri, replaceExisting = true)) {
                is BackupResult.ImportSuccess -> {
                    statusMessageFlow.value = "بازیابی اطلاعات انجام شد (${JalaliCalendar.formatIntFa(res.sessionCount)} بازه خواب)"
                }
                is BackupResult.Failure -> {
                    statusMessageFlow.value = res.messageFa
                }
                else -> Unit
            }
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
