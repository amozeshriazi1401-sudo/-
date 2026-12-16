package com.example.data.usage

import android.graphics.drawable.Drawable
import com.example.data.local.SleepType

data class UsageTimelineBlock(
    val startMillis: Long,
    val endMillis: Long,
    val packageName: String? = null,
    val appName: String? = null,
    val isHighIntensity: Boolean = false
)

data class DetectedSleepSuggestion(
    val signature: String,
    val startMillis: Long,
    val endMillis: Long,
    val suggestedType: SleepType
) {
    val durationMinutes: Long
        get() = ((endMillis - startMillis) / 60_000L).coerceAtLeast(0L)
}

data class AppUsageSummary(
    val packageName: String,
    val appName: String,
    val durationMillis: Long,
    val appIcon: Drawable? = null
)

data class DailyUsageSnapshot(
    val hasPermission: Boolean,
    val activeBlocks: List<UsageTimelineBlock>,
    val suggestedSleeps: List<DetectedSleepSuggestion>,
    val appUsages: List<AppUsageSummary>,
    val totalScreenOnMillis: Long
)
