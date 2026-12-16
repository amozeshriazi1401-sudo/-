package com.example

import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType
import com.example.data.usage.AppUsageSession
import com.example.data.usage.UsageTrackerRepository
import com.example.data.usage.VerticalTimelineItem
import com.example.util.JalaliCalendar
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
        val nightStart = today.startMillis - 30 * 60_000L // 23:30 previous night
        val nightEnd = today.startMillis + 7 * 3600_000L // 07:00 today -> 7h30m = 450m
        val napStart = today.startMillis + 14 * 3600_000L
        val napEnd = napStart + 30 * 60_000L // 30m nap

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
            AppUsageSession("2", "com.b", "Lichess", t2210 + 45_000L, t2210 + 56_000L), // 11s
            AppUsageSession("3", "com.c", "Home", t2210 + 57_000L, t2210 + 59_000L),    // 2s -> quick looks group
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
}
