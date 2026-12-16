package com.example

import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType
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
}
