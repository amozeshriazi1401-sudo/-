package com.example.util

import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class DailySleepSummary(
    val totalSleepMinutes: Long,
    val nightSleepMinutes: Long,
    val napMinutes: Long,
    val bedtimeMillis: Long?,
    val wakeUpMillis: Long?,
    val regularityScore: Int?, // null when no sleep is recorded for the day
    val scoreLabel: String
)

data class DayBarPoint(
    val dayOffset: Int,
    val dayStartMillis: Long,
    val shortWeekday: String,
    val dayNumberFa: String,
    val fullDateFa: String,
    val nightMinutes: Long,
    val napMinutes: Long
) {
    val totalMinutes: Long get() = nightMinutes + napMinutes
}

object SleepScoreCalculator {

    /**
     * Sessions whose wake-up (`endMillis`) falls inside [dayStartMillis, dayEndMillis)
     * belong to this day's sleep summary (matching Samsung Health's sleep-day attribution).
     */
    fun sessionsAttributedToDay(
        allSessions: List<SleepSessionEntity>,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): List<SleepSessionEntity> {
        return allSessions
            .filter { it.endMillis in dayStartMillis until dayEndMillis && it.endMillis > it.startMillis }
            .sortedBy { it.startMillis }
    }

    /**
     * Sessions that visually overlap the 24-hour window [dayStartMillis, dayEndMillis)
     * for the 24h timeline bar.
     */
    fun sessionsOverlappingDay(
        allSessions: List<SleepSessionEntity>,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): List<SleepSessionEntity> {
        return allSessions
            .filter { it.endMillis > dayStartMillis && it.startMillis < dayEndMillis && it.endMillis > it.startMillis }
            .sortedBy { it.startMillis }
    }

    fun calculateDailySummary(
        dayBounds: DayBounds,
        allSessions: List<SleepSessionEntity>,
        sleepGoalMinutes: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailySleepSummary {
        val daySessions = sessionsAttributedToDay(allSessions, dayBounds.startMillis, dayBounds.endMillis)
        if (daySessions.isEmpty()) {
            return DailySleepSummary(
                totalSleepMinutes = 0L,
                nightSleepMinutes = 0L,
                napMinutes = 0L,
                bedtimeMillis = null,
                wakeUpMillis = null,
                regularityScore = null,
                scoreLabel = "بدون داده"
            )
        }

        val nightSessions = daySessions.filter { it.type == SleepType.NIGHT_SLEEP }
        val napSessions = daySessions.filter { it.type == SleepType.NAP }

        val nightMinutes = nightSessions.sumOf { (it.endMillis - it.startMillis) / 60_000L }
        val napMinutes = napSessions.sumOf { (it.endMillis - it.startMillis) / 60_000L }
        val totalMinutes = nightMinutes + napMinutes

        val primarySession = nightSessions.maxByOrNull { it.endMillis - it.startMillis }
            ?: daySessions.maxByOrNull { it.endMillis - it.startMillis }

        val bedtimeMillis = primarySession?.startMillis
        val wakeUpMillis = primarySession?.endMillis

        // 1. Duration adequacy score (up to 50 points)
        val goal = sleepGoalMinutes.coerceAtLeast(180).toFloat()
        val durationErrorRatio = abs(totalMinutes - goal) / (goal * 0.65f)
        val durationScore = (50f * (1f - durationErrorRatio).coerceIn(0f, 1f))

        // 2. Bedtime & wake-up regularity across last 7 days (up to 35 points)
        val recentPrimaries = (-6..0).mapNotNull { offset ->
            val bounds = JalaliCalendar.getDayBoundsForOffset(0, timeZone)
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = dayBounds.startMillis
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.timeInMillis
            val attributed = sessionsAttributedToDay(allSessions, start, end)
            attributed.filter { it.type == SleepType.NIGHT_SLEEP }.maxByOrNull { it.endMillis - it.startMillis }
                ?: attributed.maxByOrNull { it.endMillis - it.startMillis }
        }

        val regularityComponent = if (recentPrimaries.size <= 1 || primarySession == null) {
            32f // Slight baseline bonus when only 1 day exists
        } else {
            val bedMinutes = recentPrimaries.map { minuteOfDayCenteredAtNoon(it.startMillis, timeZone) }
            val wakeMinutes = recentPrimaries.map { minuteOfDay(it.endMillis, timeZone) }
            val avgBed = bedMinutes.average()
            val avgWake = wakeMinutes.average()
            val currentBed = minuteOfDayCenteredAtNoon(primarySession.startMillis, timeZone)
            val currentWake = minuteOfDay(primarySession.endMillis, timeZone)
            val avgDeviation = (abs(currentBed - avgBed) + abs(currentWake - avgWake)) / 2.0
            (35.0 * (1.0 - (avgDeviation / 150.0)).coerceIn(0.0, 1.0)).toFloat()
        }

        // 3. Consolidation score (up to 15 points)
        val consolidationScore = when {
            daySessions.size <= 2 -> 15f
            daySessions.size == 3 -> 12f
            else -> (15f - (daySessions.size - 2) * 2.5f).coerceAtLeast(5f)
        }

        val totalScore = (durationScore + regularityComponent + consolidationScore)
            .roundToInt()
            .coerceIn(1, 100)

        val label = when {
            totalScore >= 85 -> "عالی"
            totalScore >= 70 -> "خوب"
            totalScore >= 50 -> "متوسط"
            else -> "نیاز به بهبود"
        }

        return DailySleepSummary(
            totalSleepMinutes = totalMinutes,
            nightSleepMinutes = nightMinutes,
            napMinutes = napMinutes,
            bedtimeMillis = bedtimeMillis,
            wakeUpMillis = wakeUpMillis,
            regularityScore = totalScore,
            scoreLabel = label
        )
    }

    fun buildSevenDayChart(
        selectedDayOffset: Int,
        allSessions: List<SleepSessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<DayBarPoint> {
        return (-6..0).map { rel ->
            val offset = selectedDayOffset + rel
            val bounds = JalaliCalendar.getDayBoundsForOffset(offset, timeZone)
            val attributed = sessionsAttributedToDay(allSessions, bounds.startMillis, bounds.endMillis)
            val nightMins = attributed.filter { it.type == SleepType.NIGHT_SLEEP }
                .sumOf { (it.endMillis - it.startMillis) / 60_000L }
            val napMins = attributed.filter { it.type == SleepType.NAP }
                .sumOf { (it.endMillis - it.startMillis) / 60_000L }
            val (shortDay, dayNum) = JalaliCalendar.formatShortJalaliDay(bounds.startMillis, timeZone)
            DayBarPoint(
                dayOffset = offset,
                dayStartMillis = bounds.startMillis,
                shortWeekday = shortDay,
                dayNumberFa = dayNum,
                fullDateFa = JalaliCalendar.formatCompactDateFa(bounds.startMillis, timeZone),
                nightMinutes = nightMins,
                napMinutes = napMins
            )
        }
    }

    private fun minuteOfDay(millis: Long, timeZone: TimeZone): Double {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).toDouble()
    }

    /**
     * Centers bedtime around midnight (e.g. 23:30 -> -30, 01:00 -> +60)
     * so evening/after-midnight bedtimes compare smoothly without 24h wrap jumps.
     */
    private fun minuteOfDayCenteredAtNoon(millis: Long, timeZone: TimeZone): Double {
        val raw = minuteOfDay(millis, timeZone)
        return if (raw >= 720.0) raw - 1440.0 else raw
    }
}
