package com.example.data.usage

import android.graphics.drawable.Drawable
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType

data class UsageTimelineBlock(
    val startMillis: Long,
    val endMillis: Long,
    val packageName: String? = null,
    val appName: String? = null,
    val isHighIntensity: Boolean = false,
    val isAlarmInteraction: Boolean = false,
    val isBriefCheck: Boolean = false
) {
    val durationMillis: Long
        get() = (endMillis - startMillis).coerceAtLeast(0L)
}

data class SleepInterruptionMarker(
    val timeMillis: Long,
    val durationSeconds: Long,
    val isAlarm: Boolean
)

data class DetectedSleepSuggestion(
    val signature: String,
    val startMillis: Long,
    val endMillis: Long,
    val rawStartMillis: Long = startMillis,
    val rawEndMillis: Long = endMillis,
    val suggestedType: SleepType,
    val sleepLatencyAppliedMinutes: Int = 0,
    val wakeBufferAppliedMinutes: Int = 0,
    val briefWakeCount: Int = 0,
    val alarmDismissCount: Int = 0,
    val endedByAlarm: Boolean = false,
    val wakeReasonFa: String = "",
    val interruptions: List<SleepInterruptionMarker> = emptyList()
) {
    val durationMinutes: Long
        get() = ((endMillis - startMillis) / 60_000L).coerceAtLeast(0L)

    val rawDurationMinutes: Long
        get() = ((rawEndMillis - rawStartMillis) / 60_000L).coerceAtLeast(0L)
}

data class AppUsageSummary(
    val packageName: String,
    val appName: String,
    val durationMillis: Long,
    val appIcon: Drawable? = null
)

data class AppUsageSession(
    val id: String,
    val packageName: String,
    val appName: String,
    val startMillis: Long,
    val endMillis: Long,
    val appIcon: Drawable? = null,
    val isAlarmApp: Boolean = false
) {
    val durationMillis: Long
        get() = (endMillis - startMillis).coerceAtLeast(0L)
}

sealed interface VerticalTimelineItem {
    val startMillis: Long
    val endMillis: Long
    val key: String

    data class SingleApp(
        val session: AppUsageSession
    ) : VerticalTimelineItem {
        override val startMillis: Long get() = session.startMillis
        override val endMillis: Long get() = session.endMillis
        override val key: String get() = "app_${session.id}"
    }

    data class QuickLooksGroup(
        override val key: String,
        val sessions: List<AppUsageSession>
    ) : VerticalTimelineItem {
        override val startMillis: Long get() = sessions.first().startMillis
        override val endMillis: Long get() = sessions.last().endMillis
        val totalDurationMillis: Long get() = sessions.sumOf { it.durationMillis }
    }

    data class SleepBlock(
        val sleep: SleepSessionEntity,
        val clippedStartMillis: Long,
        val clippedEndMillis: Long
    ) : VerticalTimelineItem {
        override val startMillis: Long get() = clippedStartMillis
        override val endMillis: Long get() = clippedEndMillis
        override val key: String get() = "sleep_${sleep.id}_${clippedStartMillis}"
    }

    data class SuggestedSleepBlock(
        val suggestion: DetectedSleepSuggestion,
        val clippedStartMillis: Long,
        val clippedEndMillis: Long
    ) : VerticalTimelineItem {
        override val startMillis: Long get() = clippedStartMillis
        override val endMillis: Long get() = clippedEndMillis
        override val key: String get() = "sug_${suggestion.signature}_${clippedStartMillis}"
    }
}

data class HourlyTimelineGroup(
    val hour: Int, // 0..23
    val totalAppUsageMillis: Long,
    val items: List<VerticalTimelineItem>
)

data class DailyUsageSnapshot(
    val hasPermission: Boolean,
    val activeBlocks: List<UsageTimelineBlock>,
    val suggestedSleeps: List<DetectedSleepSuggestion>,
    val appUsages: List<AppUsageSummary>,
    val appSessions: List<AppUsageSession> = emptyList(),
    val totalScreenOnMillis: Long
)
