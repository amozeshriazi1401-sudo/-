package com.example.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import com.example.data.local.DismissedSuggestionEntity
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType
import com.example.util.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min

class UsageTrackerRepository(private val context: Context) {

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun loadDailyUsage(
        dayStartMillis: Long,
        dayEndMillis: Long,
        inactivityThresholdMinutes: Int,
        autoDetectEnabled: Boolean,
        confirmedSleeps: List<SleepSessionEntity>,
        dismissedSuggestions: List<DismissedSuggestionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyUsageSnapshot = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) {
            return@withContext DailyUsageSnapshot(
                hasPermission = false,
                activeBlocks = emptyList(),
                suggestedSleeps = emptyList(),
                appUsages = emptyList(),
                totalScreenOnMillis = 0L
            )
        }

        val effectiveEnd = min(dayEndMillis, nowMillis)
        if (effectiveEnd <= dayStartMillis) {
            return@withContext DailyUsageSnapshot(
                hasPermission = true,
                activeBlocks = emptyList(),
                suggestedSleeps = emptyList(),
                appUsages = emptyList(),
                totalScreenOnMillis = 0L
            )
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext DailyUsageSnapshot(
                hasPermission = true,
                activeBlocks = emptyList(),
                suggestedSleeps = emptyList(),
                appUsages = emptyList(),
                totalScreenOnMillis = 0L
            )

        // Look back 12 hours before midnight so overnight sleep starting the previous evening
        // (e.g., 23:15 -> 07:10) is captured as a continuous idle interval.
        val lookbackStart = dayStartMillis - 12L * 3_600_000L
        val usageEvents = usageStatsManager.queryEvents(lookbackStart, effectiveEnd)

        val rawEvents = mutableListOf<RawUsageEvent>()
        val event = UsageEvents.Event()
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            rawEvents.add(
                RawUsageEvent(
                    timestamp = event.timeStamp,
                    eventType = event.eventType,
                    packageName = event.packageName
                )
            )
        }

        if (rawEvents.isEmpty()) {
            return@withContext DailyUsageSnapshot(
                hasPermission = true,
                activeBlocks = emptyList(),
                suggestedSleeps = emptyList(),
                appUsages = emptyList(),
                totalScreenOnMillis = 0L
            )
        }

        rawEvents.sortBy { it.timestamp }

        val parsed = parseEventsIntoTimeline(
            events = rawEvents,
            windowStart = lookbackStart,
            dayStartMillis = dayStartMillis,
            dayEndMillis = effectiveEnd
        )

        val dayActiveBlocks = parsed.screenBlocks.mapNotNull { block ->
            val s = max(block.startMillis, dayStartMillis)
            val e = min(block.endMillis, effectiveEnd)
            if (e > s) {
                val durationMin = (e - s) / 60_000L
                block.copy(
                    startMillis = s,
                    endMillis = e,
                    isHighIntensity = durationMin >= 25L
                )
            } else {
                null
            }
        }

        val totalScreenOnMillis = dayActiveBlocks.sumOf { it.endMillis - it.startMillis }

        val appSummaries = parsed.appDurationsMillis
            .filter { (_, duration) -> duration >= 15_000L } // Ignore sub-15s transient flashes
            .entries
            .sortedByDescending { it.value }
            .take(15)
            .map { (pkg, duration) ->
                val info = resolveAppMetadata(pkg)
                AppUsageSummary(
                    packageName = pkg,
                    appName = info.first,
                    durationMillis = duration,
                    appIcon = info.second
                )
            }

        val suggestions = if (autoDetectEnabled) {
            detectSleepSuggestions(
                mergedScreenBlocks = parsed.screenBlocks,
                earliestEventMillis = rawEvents.first().timestamp,
                dayStartMillis = dayStartMillis,
                dayEndMillis = effectiveEnd,
                thresholdMinutes = inactivityThresholdMinutes,
                confirmedSleeps = confirmedSleeps,
                dismissedSuggestions = dismissedSuggestions
            )
        } else {
            emptyList()
        }

        DailyUsageSnapshot(
            hasPermission = true,
            activeBlocks = dayActiveBlocks,
            suggestedSleeps = suggestions,
            appUsages = appSummaries,
            totalScreenOnMillis = totalScreenOnMillis
        )
    }

    private fun parseEventsIntoTimeline(
        events: List<RawUsageEvent>,
        windowStart: Long,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): ParsedUsageTimeline {
        val rawScreenIntervals = mutableListOf<MutableInterval>()
        val appDurations = mutableMapOf<String, Long>()

        var isScreenOn = false
        var screenOnStart = windowStart
        var currentForegroundPkg: String? = null
        var foregroundAppStart = windowStart

        fun closeApp(atMillis: Long) {
            val pkg = currentForegroundPkg ?: return
            val s = max(foregroundAppStart, dayStartMillis)
            val e = min(atMillis, dayEndMillis)
            if (e > s) {
                appDurations[pkg] = (appDurations[pkg] ?: 0L) + (e - s)
            }
            currentForegroundPkg = null
        }

        fun closeScreen(atMillis: Long, lastPkg: String?) {
            if (isScreenOn && atMillis > screenOnStart) {
                rawScreenIntervals.add(MutableInterval(screenOnStart, atMillis, lastPkg))
            }
            isScreenOn = false
        }

        for (ev in events) {
            val ts = ev.timestamp.coerceIn(windowStart, dayEndMillis)
            when (ev.eventType) {
                EVENT_SCREEN_INTERACTIVE, EVENT_KEYGUARD_HIDDEN -> {
                    if (!isScreenOn) {
                        isScreenOn = true
                        screenOnStart = ts
                    }
                }
                EVENT_SCREEN_NON_INTERACTIVE, EVENT_KEYGUARD_SHOWN -> {
                    val lastPkg = currentForegroundPkg
                    closeApp(ts)
                    closeScreen(ts, lastPkg)
                }
                EVENT_ACTIVITY_RESUMED -> {
                    if (!isScreenOn) {
                        isScreenOn = true
                        screenOnStart = ts
                    }
                    if (ev.packageName != null && ev.packageName != currentForegroundPkg) {
                        closeApp(ts)
                        currentForegroundPkg = ev.packageName
                        foregroundAppStart = ts
                    }
                }
                EVENT_ACTIVITY_PAUSED -> {
                    if (ev.packageName != null && ev.packageName == currentForegroundPkg) {
                        closeApp(ts)
                    }
                }
            }
        }

        if (currentForegroundPkg != null) {
            closeApp(dayEndMillis)
        }
        if (isScreenOn) {
            closeScreen(dayEndMillis, currentForegroundPkg)
        }

        // Merge tiny screen-off gaps (< 3 minutes) so brief glances don't fragment active blocks
        val merged = mutableListOf<UsageTimelineBlock>()
        for (interval in rawScreenIntervals.sortedBy { it.start }) {
            if (merged.isEmpty()) {
                merged.add(UsageTimelineBlock(interval.start, interval.end, interval.packageName))
            } else {
                val prev = merged.last()
                if (interval.start - prev.endMillis <= 180_000L) {
                    merged[merged.lastIndex] = prev.copy(
                        endMillis = max(prev.endMillis, interval.end),
                        packageName = interval.packageName ?: prev.packageName
                    )
                } else {
                    merged.add(UsageTimelineBlock(interval.start, interval.end, interval.packageName))
                }
            }
        }

        return ParsedUsageTimeline(screenBlocks = merged, appDurationsMillis = appDurations)
    }

    private fun detectSleepSuggestions(
        mergedScreenBlocks: List<UsageTimelineBlock>,
        earliestEventMillis: Long,
        dayStartMillis: Long,
        dayEndMillis: Long,
        thresholdMinutes: Int,
        confirmedSleeps: List<SleepSessionEntity>,
        dismissedSuggestions: List<DismissedSuggestionEntity>
    ): List<DetectedSleepSuggestion> {
        val thresholdMillis = thresholdMinutes.coerceAtLeast(15) * 60_000L
        val candidates = mutableListOf<Pair<Long, Long>>()

        val scanStart = min(earliestEventMillis, dayStartMillis)
        var cursor = scanStart

        for (block in mergedScreenBlocks) {
            if (block.startMillis > cursor) {
                candidates.add(cursor to block.startMillis)
            }
            cursor = max(cursor, block.endMillis)
        }
        if (dayEndMillis > cursor) {
            candidates.add(cursor to dayEndMillis)
        }

        val dismissedSignatures = dismissedSuggestions.map { it.signature }.toSet()
        val timeZone = TimeZone.getDefault()

        return candidates.mapNotNull { (gapStart, gapEnd) ->
            val duration = gapEnd - gapStart
            if (duration < thresholdMillis) return@mapNotNull null

            // Attribute suggestion to this day if its end (wake-up) falls inside [dayStartMillis, dayEndMillis]
            // or if its midpoint is inside this day when still ongoing.
            val belongsToDay = (gapEnd in (dayStartMillis + 1)..dayEndMillis) ||
                (gapStart in dayStartMillis until dayEndMillis && (gapEnd - gapStart) >= thresholdMillis)
            if (!belongsToDay) return@mapNotNull null

            // Skip if overlaps significantly (> 20 minutes or > 30%) with confirmed sleep
            val overlapsConfirmed = confirmedSleeps.any { confirmed ->
                val overlapStart = max(gapStart, confirmed.startMillis)
                val overlapEnd = min(gapEnd, confirmed.endMillis)
                val overlap = overlapEnd - overlapStart
                overlap > 20 * 60_000L || (duration > 0 && overlap.toDouble() / duration > 0.30)
            }
            if (overlapsConfirmed) return@mapNotNull null

            val sig = buildSignature(gapStart, gapEnd)
            if (sig in dismissedSignatures) return@mapNotNull null

            val (startHour, _) = JalaliCalendar.getHourAndMinute(gapStart, timeZone)
            val durationMins = duration / 60_000L
            val suggestedType = if (durationMins >= 180L || startHour >= 20 || startHour <= 5) {
                SleepType.NIGHT_SLEEP
            } else {
                SleepType.NAP
            }

            DetectedSleepSuggestion(
                signature = sig,
                startMillis = gapStart,
                endMillis = gapEnd,
                suggestedType = suggestedType
            )
        }
    }

    private fun resolveAppMetadata(packageName: String): Pair<String, Drawable?> {
        val pm = context.packageManager
        return try {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            val label = pm.getApplicationLabel(appInfo).toString()
            val icon = pm.getApplicationIcon(appInfo)
            label to icon
        } catch (_: Exception) {
            val fallbackName = packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            fallbackName to null
        }
    }

    private data class RawUsageEvent(
        val timestamp: Long,
        val eventType: Int,
        val packageName: String?
    )

    private data class MutableInterval(
        val start: Long,
        val end: Long,
        val packageName: String?
    )

    private data class ParsedUsageTimeline(
        val screenBlocks: List<UsageTimelineBlock>,
        val appDurationsMillis: Map<String, Long>
    )

    companion object {
        private const val EVENT_ACTIVITY_RESUMED = 1
        private const val EVENT_ACTIVITY_PAUSED = 2
        private const val EVENT_SCREEN_INTERACTIVE = 15
        private const val EVENT_SCREEN_NON_INTERACTIVE = 16
        private const val EVENT_KEYGUARD_SHOWN = 17
        private const val EVENT_KEYGUARD_HIDDEN = 18

        fun buildSignature(startMillis: Long, endMillis: Long): String {
            val sMin = startMillis / 60_000L
            val eMin = endMillis / 60_000L
            return "${sMin}_${eMin}"
        }
    }
}
