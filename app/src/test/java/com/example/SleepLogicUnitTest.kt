package com.example

import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepSettings
import com.example.data.local.SleepType
import com.example.data.usage.AppUsageSession
import com.example.data.usage.UsageTimelineBlock
import com.example.data.usage.UsageTrackerRepository
import com.example.data.usage.VerticalTimelineItem
import com.example.util.JalaliCalendar
import com.example.util.ReportPeriod
import com.example.util.SleepCoachCalculator
import com.example.util.SleepScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class SleepLogicUnitTest {

    @Test
    fun `gregorian to jalali conversion matches known dates`() {
        val j1 = JalaliCalendar.gregorianToJalali(2026, 12, 16)
        assertEquals(1405, j1.year)
        assertEquals(9, j1.month)
        assertEquals(25, j1.day)

        val j2 = JalaliCalendar.gregorianToJalali(2025, 3, 21)
        assertEquals(1404, j2.year)
        assertEquals(1, j2.month)
        assertEquals(1, j2.day)

        assertTrue(JalaliCalendar.isJalaliLeapYear(1403))
        assertEquals(30, JalaliCalendar.getJalaliMonthLength(1403, 12))
    }

    @Test
    fun `jalali roundtrip preserves date`() {
        val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(1405, 9, 25)
        assertEquals(2026, gy)
        assertEquals(12, gm)
        assertEquals(16, gd)
    }

    @Test
    fun `persian digits and duration formatting work correctly`() {
        assertEquals("۰۷:۳۰", JalaliCalendar.formatHourMinuteFa(7, 30))
        assertEquals("۷ ساعت و ۳۰ دقیقه", JalaliCalendar.formatDurationFa(450))
    }

    @Test
    fun `sleep score and summary combine night sleep and daytime nap`() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val today = JalaliCalendar.getDayBoundsForOffset(0, tz)
        val nightStart = today.startMillis - 30 * 60_000L
        val nightEnd = today.startMillis + 7 * 3600_000L
        val napStart = today.startMillis + 14 * 3600_000L
        val napEnd = napStart + 30 * 60_000L

        val sessions = listOf(
            SleepSessionEntity(id = 1, startMillis = nightStart, endMillis = nightEnd, type = SleepType.NIGHT_SLEEP),
            SleepSessionEntity(id = 2, startMillis = napStart, endMillis = napEnd, type = SleepType.NAP)
        )

        val summary = SleepScoreCalculator.calculateDailySummary(
            dayBounds = today,
            allSessions = sessions,
            sleepGoalMinutes = 480,
            timeZone = tz
        )

        assertEquals(480L, summary.totalSleepMinutes)
        assertEquals(450L, summary.nightSleepMinutes)
        assertEquals(30L, summary.napMinutes)
        assertNotNull(summary.regularityScore)
        assertTrue(summary.regularityScore!! in 80..100)

        val bars = SleepScoreCalculator.buildSevenDayChart(0, sessions, tz)
        assertEquals(7, bars.size)
        assertEquals(480L, bars.last().totalMinutes)
    }

    @Test
    fun `hourly vertical timeline orders from 00 to 23 and groups quick looks`() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val day = JalaliCalendar.getDayBoundsForOffset(0, tz)

        val t0705 = day.startMillis + 7 * 3600_000L + 5 * 60_000L
        val t2210 = day.startMillis + 22 * 3600_000L + 10 * 60_000L

        val appSessions = listOf(
            AppUsageSession("1", "com.a", "دیوار", t2210, t2210 + 40_000L),
            AppUsageSession("2", "com.b", "Lichess", t2210 + 45_000L, t2210 + 56_000L),
            AppUsageSession("3", "com.c", "Home", t2210 + 57_000L, t2210 + 59_000L),
            AppUsageSession("4", "com.d", "Google", t0705, t0705 + 120_000L)
        )

        val sleeps = listOf(
            SleepSessionEntity(
                id = 10,
                startMillis = day.startMillis,
                endMillis = day.startMillis + 7 * 3600_000L,
                type = SleepType.NIGHT_SLEEP
            )
        )

        val groups = UsageTrackerRepository.buildHourlyVerticalTimeline(
            dayStartMillis = day.startMillis,
            dayEndMillis = day.endMillis,
            appSessions = appSessions,
            timelineSleeps = sleeps,
            suggestedSleeps = emptyList(),
            includeSleepBlocks = true,
            timeZone = tz
        )

        assertEquals(listOf(0, 7, 22), groups.map { it.hour })
        assertTrue(groups[0].items.first() is VerticalTimelineItem.SleepBlock)
        assertTrue(groups[1].items.first() is VerticalTimelineItem.SingleApp)
        val hour22 = groups[2].items
        assertEquals(2, hour22.size)
        assertTrue(hour22[0] is VerticalTimelineItem.SingleApp)
        assertTrue(hour22[1] is VerticalTimelineItem.QuickLooksGroup)
        assertEquals(2, (hour22[1] as VerticalTimelineItem.QuickLooksGroup).sessions.size)
    }

    @Test
    fun `smart sleep detector merges snoozed alarms, brief check, and applies onset latency`() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val day = JalaliCalendar.getDayBoundsForOffset(0, tz)

        val phoneDown = day.startMillis - 60 * 60_000L      // 23:00 prev night
        val alarm1Start = day.startMillis + 6 * 3600_000L   // 06:00 dismissed alarm (45s)
        val alarm1End = alarm1Start + 45_000L
        val briefCheckStart = alarm1End + 25 * 60_000L      // 06:25 quick 2m glance
        val briefCheckEnd = briefCheckStart + 2 * 60_000L
        val alarm2FinalStart = briefCheckEnd + 90 * 60_000L // ~07:57 final alarm wake (3m)
        val alarm2FinalEnd = alarm2FinalStart + 3 * 60_000L
        val activeUseStart = alarm2FinalEnd + 2 * 60_000L   // 08:02 sustained phone use (20m)
        val activeUseEnd = activeUseStart + 20 * 60_000L

        val blocks = listOf(
            UsageTimelineBlock(alarm1Start, alarm1End, "com.sec.android.app.clockpackage", isAlarmInteraction = true),
            UsageTimelineBlock(briefCheckStart, briefCheckEnd, "com.android.systemui", isAlarmInteraction = false),
            UsageTimelineBlock(alarm2FinalStart, alarm2FinalEnd, "com.sec.android.app.clockpackage", isAlarmInteraction = true),
            UsageTimelineBlock(activeUseStart, activeUseEnd, "com.example.social", isAlarmInteraction = false)
        )

        val suggestions = UsageTrackerRepository.detectSmartSleepSuggestions(
            screenBlocks = blocks,
            earliestEventMillis = phoneDown,
            dayStartMillis = day.startMillis,
            dayEndMillis = activeUseEnd,
            thresholdMinutes = 60,
            sleepOnsetLatencyMinutes = 15,
            briefWakeGraceMinutes = 4,
            wakeBeforePickupMinutes = 5,
            ignoreAlarmAppsEnabled = true,
            confirmedSleeps = emptyList(),
            dismissedSuggestions = emptyList(),
            timeZone = tz
        )

        assertEquals(1, suggestions.size)
        val s = suggestions.first()
        assertEquals(SleepType.NIGHT_SLEEP, s.suggestedType)
        assertEquals(15, s.sleepLatencyAppliedMinutes)
        assertEquals(phoneDown + 15 * 60_000L, s.startMillis) // 23:15 estimated sleep onset
        assertEquals(0, s.wakeBufferAppliedMinutes) // exact alarm wake time preserved!
        assertEquals(alarm2FinalStart, s.endMillis)
        assertEquals(1, s.alarmDismissCount)
        assertEquals(1, s.briefWakeCount)
        assertTrue(s.endedByAlarm)
        assertEquals(2, s.interruptions.size)
    }

    @Test
    fun `sleep coach calculates exact wind-down times and 90-minute cycles`() {
        val settings = SleepSettings(
            targetBedtimeHour = 23,
            targetBedtimeMinute = 30,
            targetWakeHour = 7,
            targetWakeMinute = 30,
            sleepOnsetLatencyMinutes = 15,
            screenOffBeforeSleepMinutes = 20,
            inBedBeforePhoneOffMinutes = 15
        )
        val plan = SleepCoachCalculator.calculateGuidance(settings, emptyList())
        assertEquals("۲۳:۳۰", plan.targetBedtimeFa)
        assertEquals("۰۷:۳۰", plan.targetWakeFa)
        assertEquals(480, plan.targetDurationMinutes)
        assertEquals("۲۳:۱۵", plan.closeEyesTimeFa)
        assertEquals("۲۲:۵۵", plan.putPhoneDownTimeFa)
        assertEquals("۲۲:۴۰", plan.goToBedTimeFa)
        assertEquals(3, plan.cycleSuggestions.size)
        assertTrue(plan.cycleSuggestions[1].isRecommended)
    }

    @Test
    fun `multi-period averages compute 7d, 10d, and 30d accurately`() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val sessions = (0 until 15).map { daysAgo ->
            val b = JalaliCalendar.getDayBoundsForOffset(-daysAgo, tz)
            val durMins = if (daysAgo < 7) 420L else 480L
            SleepSessionEntity(
                id = (daysAgo + 1).toLong(),
                startMillis = b.startMillis + 1 * 3600_000L,
                endMillis = b.startMillis + 1 * 3600_000L + durMins * 60_000L,
                type = SleepType.NIGHT_SLEEP
            )
        }

        val avgs = SleepScoreCalculator.calculateMultiPeriodAverages(0, sessions, tz)
        assertEquals(7, avgs.weeklyDaysWithData)
        assertEquals(420L, avgs.weeklyAverageMinutes)
        assertEquals(10, avgs.tenDayDaysWithData)
        assertEquals((7 * 420L + 3 * 480L) / 10L, avgs.tenDayAverageMinutes)
        assertEquals(15, avgs.monthlyDaysWithData)
        assertEquals((7 * 420L + 8 * 480L) / 15L, avgs.monthlyAverageMinutes)

        val monthReport = SleepScoreCalculator.calculatePeriodStats(ReportPeriod.MONTHLY, 0, sessions, 480, tz)
        assertEquals(30, monthReport.bars.size)
        assertEquals(8, monthReport.goalReachedDays)
    }
}
