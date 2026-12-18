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
import com.example.data.local.SleepSettings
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
            @Suppress("DEPRECATION")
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
        settings: SleepSettings,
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
                appSessions = emptyList(),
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
                appSessions = emptyList(),
                totalScreenOnMillis = 0L
            )
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext DailyUsageSnapshot(
                hasPermission = true,
                activeBlocks = emptyList(),
                suggestedSleeps = emptyList(),
                appUsages = emptyList(),
                appSessions = emptyList(),
                totalScreenOnMillis = 0L
            )

        // Look back 14 hours before midnight so overnight sleep starting the previous evening
        // (even early bedtimes like 21:00) plus alarms/snoozes are captured continuously.
        val lookbackStart = dayStartMillis - 14L * 3_600_000L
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
                appSessions = emptyList(),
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
                    isHighIntensity = durationMin >= 25L,
                    isBriefCheck = durationMin <= settings.briefWakeGraceMinutes.toLong()
                )
            } else {
                null
            }
        }

        val totalScreenOnMillis = dayActiveBlocks.sumOf { it.endMillis - it.startMillis }
        val metadataCache = mutableMapOf<String, Pair<String, Drawable?>>()

        fun getCachedMeta(pkg: String): Pair<String, Drawable?> {
            return metadataCache.getOrPut(pkg) { resolveAppMetadata(pkg) }
        }

        val appSummaries = parsed.appDurationsMillis
            .filter { (_, duration) -> duration >= 15_000L }
            .entries
            .sortedByDescending { it.value }
            .take(15)
            .map { (pkg, duration) ->
                val info = getCachedMeta(pkg)
                AppUsageSummary(
                    packageName = pkg,
                    appName = info.first,
                    durationMillis = duration,
                    appIcon = info.second
                )
            }

        val appSessions = parsed.appSessions.mapIndexed { idx, raw ->
            val info = getCachedMeta(raw.packageName)
            AppUsageSession(
                id = "${raw.packageName}_${raw.start}_${idx}",
                packageName = raw.packageName,
                appName = info.first,
                startMillis = raw.start,
                endMillis = raw.end,
                appIcon = info.second,
                isAlarmApp = isAlarmOrClockPackage(raw.packageName)
            )
        }

        val suggestions = if (settings.autoDetectEnabled) {
            detectSmartSleepSuggestions(
                screenBlocks = parsed.screenBlocks,
                earliestEventMillis = rawEvents.first().timestamp,
                dayStartMillis = dayStartMillis,
                dayEndMillis = effectiveEnd,
                thresholdMinutes = settings.inactivityThresholdMinutes,
                sleepOnsetLatencyMinutes = settings.sleepOnsetLatencyMinutes,
                briefWakeGraceMinutes = settings.briefWakeGraceMinutes,
                wakeBeforePickupMinutes = settings.wakeBeforePickupMinutes,
                ignoreAlarmAppsEnabled = settings.ignoreAlarmAppsEnabled,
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
            appSessions = appSessions,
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
        val rawAppSessions = mutableListOf<RawAppSession>()
        val appDurations = mutableMapOf<String, Long>()

        var isScreenOn = false
        var screenOnStart = windowStart
        var currentForegroundPkg: String? = null
        var foregroundAppStart = windowStart
        val activeScreenPackages = mutableSetOf<String>()
        var lastPkgInScreen: String? = null

        fun closeApp(atMillis: Long) {
            val pkg = currentForegroundPkg ?: return
            val s = max(foregroundAppStart, dayStartMillis)
            val e = min(atMillis, dayEndMillis)
            if (e > s) {
                val duration = e - s
                appDurations[pkg] = (appDurations[pkg] ?: 0L) + duration
                if (duration >= 1_000L) {
                    val prev = rawAppSessions.lastOrNull()
                    if (prev != null && prev.packageName == pkg && (s - prev.end) <= 5_000L) {
                        rawAppSessions[rawAppSessions.lastIndex] = prev.copy(end = max(prev.end, e))
                    } else {
                        rawAppSessions.add(RawAppSession(pkg, s, e))
                    }
                }
            }
            currentForegroundPkg = null
        }

        fun closeScreen(atMillis: Long) {
            if (isScreenOn && atMillis > screenOnStart) {
                val isAlarmOnly = activeScreenPackages.isNotEmpty() && activeScreenPackages.all {
                    isAlarmOrClockPackage(it) || isSystemOrLauncherPackage(it)
                } && activeScreenPackages.any { isAlarmOrClockPackage(it) }
                rawScreenIntervals.add(
                    MutableInterval(
                        start = screenOnStart,
                        end = atMillis,
                        packageName = lastPkgInScreen,
                        isAlarmInteraction = isAlarmOnly
                    )
                )
            }
            isScreenOn = false
            activeScreenPackages.clear()
            lastPkgInScreen = null
        }

        for (ev in events) {
            val ts = ev.timestamp.coerceIn(windowStart, dayEndMillis)
            when (ev.eventType) {
                EVENT_SCREEN_INTERACTIVE, EVENT_KEYGUARD_HIDDEN -> {
                    if (!isScreenOn) {
                        isScreenOn = true
                        screenOnStart = ts
                        activeScreenPackages.clear()
                    }
                }
                EVENT_SCREEN_NON_INTERACTIVE, EVENT_KEYGUARD_SHOWN -> {
                    closeApp(ts)
                    closeScreen(ts)
                }
                EVENT_ACTIVITY_RESUMED -> {
                    if (!isScreenOn) {
                        isScreenOn = true
                        screenOnStart = ts
                        activeScreenPackages.clear()
                    }
                    ev.packageName?.let { pkg ->
                        activeScreenPackages.add(pkg)
                        lastPkgInScreen = pkg
                        if (pkg != currentForegroundPkg) {
                            closeApp(ts)
                            currentForegroundPkg = pkg
                            foregroundAppStart = ts
                        }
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
            closeScreen(dayEndMillis)
        }

        // Merge tiny screen-off gaps (< 90 seconds) where user barely locked/unlocked phone
        val merged = mutableListOf<UsageTimelineBlock>()
        for (interval in rawScreenIntervals.sortedBy { it.start }) {
            if (merged.isEmpty()) {
                merged.add(
                    UsageTimelineBlock(
                        startMillis = interval.start,
                        endMillis = interval.end,
                        packageName = interval.packageName,
                        isAlarmInteraction = interval.isAlarmInteraction
                    )
                )
            } else {
                val prev = merged.last()
                if (interval.start - prev.endMillis <= 90_000L) {
                    merged[merged.lastIndex] = prev.copy(
                        endMillis = max(prev.endMillis, interval.end),
                        packageName = interval.packageName ?: prev.packageName,
                        isAlarmInteraction = prev.isAlarmInteraction || interval.isAlarmInteraction
                    )
                } else {
                    merged.add(
                        UsageTimelineBlock(
                            startMillis = interval.start,
                            endMillis = interval.end,
                            packageName = interval.packageName,
                            isAlarmInteraction = interval.isAlarmInteraction
                        )
                    )
                }
            }
        }

        return ParsedUsageTimeline(
            screenBlocks = merged,
            appDurationsMillis = appDurations,
            appSessions = rawAppSessions
        )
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
        val packageName: String?,
        val isAlarmInteraction: Boolean
    )

    private data class RawAppSession(
        val packageName: String,
        val start: Long,
        val end: Long
    )

    private data class ParsedUsageTimeline(
        val screenBlocks: List<UsageTimelineBlock>,
        val appDurationsMillis: Map<String, Long>,
        val appSessions: List<RawAppSession>
    )

    companion object {
        private const val EVENT_ACTIVITY_RESUMED = 1
        private const val EVENT_ACTIVITY_PAUSED = 2
        private const val EVENT_SCREEN_INTERACTIVE = 15
        private const val EVENT_SCREEN_NON_INTERACTIVE = 16
        private const val EVENT_KEYGUARD_SHOWN = 17
        private const val EVENT_KEYGUARD_HIDDEN = 18

        fun isAlarmOrClockPackage(packageName: String?): Boolean {
            if (packageName.isNullOrBlank()) return false
            val lower = packageName.lowercase()
            return lower.contains("deskclock") ||
                lower.contains("clockpackage") ||
                lower.contains("alarmclock") ||
                lower.contains(".alarm") ||
                lower.contains(".clock") ||
                lower.contains("worldclock") ||
                lower.contains("sleepasandroid") ||
                lower.contains("urbandroid")
        }

        fun isSystemOrLauncherPackage(packageName: String?): Boolean {
            if (packageName.isNullOrBlank()) return false
            val lower = packageName.lowercase()
            return lower.contains("systemui") ||
                lower.contains("launcher") ||
                lower.contains("miui.home") ||
                lower.contains("trebuchet") ||
                lower.contains("incallui") ||
                lower.contains("keyguard")
        }

        fun buildSignature(startMillis: Long, endMillis: Long): String {
            val sMin = startMillis / 60_000L
            val eMin = endMillis / 60_000L
            return "${sMin}_${eMin}"
        }

        /**
         * Smart sleep gap detection that accounts for:
         * - Brief phone checks (<= briefWakeGraceMinutes)
         * - Dismissing / snoozing multiple alarms and going back to sleep (minutes or hours)
         * - Sleep onset latency after putting phone down (sleepOnsetLatencyMinutes)
         * - Distinguishing alarm wake-ups from manual wake-before-pickup offsets
         */
        fun detectSmartSleepSuggestions(
            screenBlocks: List<UsageTimelineBlock>,
            earliestEventMillis: Long,
            dayStartMillis: Long,
            dayEndMillis: Long,
            thresholdMinutes: Int,
            sleepOnsetLatencyMinutes: Int,
            briefWakeGraceMinutes: Int,
            wakeBeforePickupMinutes: Int,
            ignoreAlarmAppsEnabled: Boolean,
            confirmedSleeps: List<SleepSessionEntity>,
            dismissedSuggestions: List<DismissedSuggestionEntity>,
            timeZone: TimeZone = TimeZone.getDefault()
        ): List<DetectedSleepSuggestion> {
            val sortedBlocks = screenBlocks.sortedBy { it.startMillis }
            val graceMillis = briefWakeGraceMinutes.coerceIn(1, 15) * 60_000L
            val alarmGraceMillis = max(graceMillis, 8 * 60_000L)
            val thresholdMillis = thresholdMinutes.coerceAtLeast(15) * 60_000L

            data class RestSpan(
                val rawStart: Long,
                val rawEnd: Long,
                val interruptions: List<SleepInterruptionMarker>,
                val endedByAlarm: Boolean
            )

            fun isDismissableInterruption(block: UsageTimelineBlock): Boolean {
                val isAlarm = block.isAlarmInteraction || isAlarmOrClockPackage(block.packageName)
                if (ignoreAlarmAppsEnabled && isAlarm && block.durationMillis <= alarmGraceMillis) {
                    return true
                }
                return block.durationMillis <= graceMillis
            }

            // Build merged rest spans across brief checks and snoozed/dismissed alarms
            val rawSpans = mutableListOf<RestSpan>()
            val scanStart = min(earliestEventMillis, dayStartMillis)
            var cursor = scanStart
            var activeStart: Long? = null
            var lastRestEnd = scanStart
            val currentInterruptions = mutableListOf<SleepInterruptionMarker>()
            var lastEndedByAlarm = false

            fun flushSpan() {
                val s = activeStart ?: return
                if (lastRestEnd > s) {
                    rawSpans.add(
                        RestSpan(
                            rawStart = s,
                            rawEnd = lastRestEnd,
                            interruptions = currentInterruptions.toList(),
                            endedByAlarm = lastEndedByAlarm
                        )
                    )
                }
                activeStart = null
                currentInterruptions.clear()
                lastEndedByAlarm = false
            }

            val minGapToBridgeMillis = 8 * 60_000L // Sleep resumes for >= 8 min after snooze/glance

            for (i in sortedBlocks.indices) {
                val block = sortedBlocks[i]
                if (block.startMillis > cursor) {
                    val gapDur = block.startMillis - cursor
                    if (activeStart == null) {
                        if (gapDur >= minGapToBridgeMillis) {
                            activeStart = cursor
                            lastRestEnd = block.startMillis
                        }
                    } else {
                        // Continuing an already-started sleep span after a brief interruption
                        lastRestEnd = block.startMillis
                    }
                }

                // Decide whether this screen block interrupts sleep or permanently ends it
                val nextStart = sortedBlocks.getOrNull(i + 1)?.startMillis ?: dayEndMillis
                val restAfterBlock = (nextStart - block.endMillis).coerceAtLeast(0L)
                val blockIsAlarm = block.isAlarmInteraction || isAlarmOrClockPackage(block.packageName)

                if (activeStart != null && isDismissableInterruption(block) && restAfterBlock >= minGapToBridgeMillis) {
                    // User snoozed an alarm, dismissed an alarm and went back to sleep, or briefly checked phone
                    currentInterruptions.add(
                        SleepInterruptionMarker(
                            timeMillis = block.startMillis,
                            durationSeconds = (block.durationMillis / 1000L).coerceAtLeast(1L),
                            isAlarm = blockIsAlarm
                        )
                    )
                } else {
                    if (activeStart != null) {
                        lastEndedByAlarm = blockIsAlarm
                        flushSpan()
                    }
                }
                cursor = max(cursor, block.endMillis)
            }

            if (dayEndMillis > cursor) {
                if (activeStart == null) {
                    activeStart = cursor
                    lastRestEnd = dayEndMillis
                } else {
                    lastRestEnd = dayEndMillis
                }
            }
            flushSpan()

            val dismissedSignatures = dismissedSuggestions.map { it.signature }.toSet()

            return rawSpans.mapNotNull { span ->
                val rawDuration = span.rawEnd - span.rawStart
                if (rawDuration < thresholdMillis) return@mapNotNull null

                val belongsToDay = (span.rawEnd in (dayStartMillis + 1)..dayEndMillis) ||
                    (span.rawStart in dayStartMillis until dayEndMillis && rawDuration >= thresholdMillis)
                if (!belongsToDay) return@mapNotNull null

                // Apply smart sleep-onset latency (putting phone down != instantly asleep)
                val rawDurationMins = rawDuration / 60_000L
                val maxLatencyAllowed = (rawDurationMins * 0.25).toInt().coerceAtLeast(0)
                val appliedLatencyMins = if (rawDurationMins >= 45L) {
                    sleepOnsetLatencyMinutes.coerceIn(0, maxLatencyAllowed)
                } else {
                    0
                }

                // If woken by an alarm, use exact alarm time; otherwise apply user's wake-before-pickup offset
                val appliedWakeBufferMins = if (span.endedByAlarm) {
                    0
                } else {
                    wakeBeforePickupMinutes.coerceIn(0, (rawDurationMins * 0.15).toInt().coerceAtLeast(0))
                }

                val adjustedStart = span.rawStart + appliedLatencyMins * 60_000L
                val adjustedEnd = span.rawEnd - appliedWakeBufferMins * 60_000L
                if (adjustedEnd - adjustedStart < 20 * 60_000L) return@mapNotNull null

                val overlapsConfirmed = confirmedSleeps.any { confirmed ->
                    val overlapStart = max(adjustedStart, confirmed.startMillis)
                    val overlapEnd = min(adjustedEnd, confirmed.endMillis)
                    val overlap = overlapEnd - overlapStart
                    val dur = adjustedEnd - adjustedStart
                    overlap > 20 * 60_000L || (dur > 0 && overlap.toDouble() / dur > 0.30)
                }
                if (overlapsConfirmed) return@mapNotNull null

                val sig = buildSignature(span.rawStart, span.rawEnd)
                if (sig in dismissedSignatures) return@mapNotNull null

                val alarmCount = span.interruptions.count { it.isAlarm }
                val briefCount = span.interruptions.count { !it.isAlarm }

                val (startHour, _) = JalaliCalendar.getHourAndMinute(adjustedStart, timeZone)
                val adjDurationMins = (adjustedEnd - adjustedStart) / 60_000L
                val suggestedType = if (adjDurationMins >= 180L || startHour >= 20 || startHour <= 5) {
                    SleepType.NIGHT_SLEEP
                } else {
                    SleepType.NAP
                }

                val wakeReason = when {
                    span.endedByAlarm && alarmCount > 0 -> "بیداری با آلارم (پس از ${JalaliCalendar.formatIntFa(alarmCount)} بار قطع/تعویق)"
                    span.endedByAlarm -> "بیداری با آلارم گوشی"
                    alarmCount > 0 && briefCount > 0 -> "بیداری فعال (با ${JalaliCalendar.formatIntFa(alarmCount)} آلارم و ${JalaliCalendar.formatIntFa(briefCount)} چک کوتاه)"
                    alarmCount > 0 -> "بیداری پس از ${JalaliCalendar.formatIntFa(alarmCount)} بار قطع آلارم"
                    briefCount > 0 -> "بیداری فعال (با ${JalaliCalendar.formatIntFa(briefCount)} چک کوتاه نادیده‌گرفته‌شده)"
                    appliedWakeBufferMins > 0 -> "شروع استفاده از گوشی (${JalaliCalendar.formatIntFa(appliedWakeBufferMins)} دقیقه قبل لحاظ شد)"
                    else -> "شروع استفاده فعال از گوشی"
                }

                DetectedSleepSuggestion(
                    signature = sig,
                    startMillis = adjustedStart,
                    endMillis = adjustedEnd,
                    rawStartMillis = span.rawStart,
                    rawEndMillis = span.rawEnd,
                    suggestedType = suggestedType,
                    sleepLatencyAppliedMinutes = appliedLatencyMins,
                    wakeBufferAppliedMinutes = appliedWakeBufferMins,
                    briefWakeCount = briefCount,
                    alarmDismissCount = alarmCount,
                    endedByAlarm = span.endedByAlarm,
                    wakeReasonFa = wakeReason,
                    interruptions = span.interruptions
                )
            }
        }

        /**
         * Groups chronological [appSessions], confirmed [timelineSleeps], and [suggestedSleeps]
         * by hour of the day (00:00 -> 23:59) in ascending chronological order.
         */
        fun buildHourlyVerticalTimeline(
            dayStartMillis: Long,
            dayEndMillis: Long,
            appSessions: List<AppUsageSession>,
            timelineSleeps: List<SleepSessionEntity>,
            suggestedSleeps: List<DetectedSleepSuggestion>,
            includeSleepBlocks: Boolean = true,
            timeZone: TimeZone = TimeZone.getDefault()
        ): List<HourlyTimelineGroup> {
            val groupedAppItems = mutableListOf<VerticalTimelineItem>()

            val quickBuffer = mutableListOf<AppUsageSession>()
            fun flushQuickBuffer() {
                if (quickBuffer.isEmpty()) return
                if (quickBuffer.size == 1) {
                    groupedAppItems.add(VerticalTimelineItem.SingleApp(quickBuffer.first()))
                } else {
                    val first = quickBuffer.first()
                    groupedAppItems.add(
                        VerticalTimelineItem.QuickLooksGroup(
                            key = "ql_${first.id}_${quickBuffer.size}",
                            sessions = quickBuffer.toList()
                        )
                    )
                }
                quickBuffer.clear()
            }

            for (session in appSessions.sortedBy { it.startMillis }) {
                if (session.durationMillis < 20_000L) {
                    val prev = quickBuffer.lastOrNull()
                    if (prev == null || (session.startMillis - prev.endMillis) <= 60_000L) {
                        quickBuffer.add(session)
                    } else {
                        flushQuickBuffer()
                        quickBuffer.add(session)
                    }
                } else {
                    flushQuickBuffer()
                    groupedAppItems.add(VerticalTimelineItem.SingleApp(session))
                }
            }
            flushQuickBuffer()

            val allItems = mutableListOf<VerticalTimelineItem>()
            allItems.addAll(groupedAppItems)

            if (includeSleepBlocks) {
                for (sleep in timelineSleeps) {
                    val s = max(sleep.startMillis, dayStartMillis)
                    val e = min(sleep.endMillis, dayEndMillis)
                    if (e > s) {
                        allItems.add(VerticalTimelineItem.SleepBlock(sleep, s, e))
                    }
                }
                for (sug in suggestedSleeps) {
                    val s = max(sug.startMillis, dayStartMillis)
                    val e = min(sug.endMillis, dayEndMillis)
                    if (e > s) {
                        allItems.add(VerticalTimelineItem.SuggestedSleepBlock(sug, s, e))
                    }
                }
            }

            val byHour = sortedMapOf<Int, MutableList<VerticalTimelineItem>>()
            for (item in allItems.sortedBy { it.startMillis }) {
                val hour = JalaliCalendar.getHourOfDay(item.startMillis, timeZone).coerceIn(0, 23)
                byHour.getOrPut(hour) { mutableListOf() }.add(item)
            }

            return byHour.entries.map { (hour, items) ->
                val hourAppMillis = items.sumOf { item ->
                    when (item) {
                        is VerticalTimelineItem.SingleApp -> item.session.durationMillis
                        is VerticalTimelineItem.QuickLooksGroup -> item.totalDurationMillis
                        is VerticalTimelineItem.SleepBlock,
                        is VerticalTimelineItem.SuggestedSleepBlock -> 0L
                    }
                }
                HourlyTimelineGroup(
                    hour = hour,
                    totalAppUsageMillis = hourAppMillis,
                    items = items.sortedBy { it.startMillis }
                )
            }
        }
    }
}
