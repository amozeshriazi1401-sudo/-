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
    val scoreLabel: String,
    val totalBriefWakeCount: Int = 0,
    val totalAlarmDismissCount: Int = 0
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

enum class ReportPeriod(val daysCount: Int, val persianTitle: String) {
    DAILY(1, "روزانه"),
    WEEKLY(7, "هفتگی"),
    TEN_DAYS(10, "۱۰ روزه"),
    MONTHLY(30, "ماهانه")
}

data class PeriodStatsSummary(
    val period: ReportPeriod,
    val bars: List<DayBarPoint>,
    val averageSleepMinutes: Long,
    val totalSleepMinutes: Long,
    val daysWithData: Int,
    val goalReachedDays: Int,
    val averageScore: Int?,
    val totalNapsCount: Int,
    val averageBedtimeFa: String?,
    val averageWakeFa: String?,
    val totalAlarmDismissCount: Int,
    val totalBriefWakeCount: Int
)

data class MultiPeriodAverages(
    val weeklyAverageMinutes: Long,
    val tenDayAverageMinutes: Long,
    val monthlyAverageMinutes: Long,
    val weeklyDaysWithData: Int,
    val tenDayDaysWithData: Int,
    val monthlyDaysWithData: Int
)

object SleepScoreCalculator {

    fun sessionsAttributedToDay(
        allSessions: List<SleepSessionEntity>,
        dayStartMillis: Long,
        dayEndMillis: Long
    ): List<SleepSessionEntity> {
        return allSessions
            .filter { it.endMillis in dayStartMillis until dayEndMillis && it.endMillis > it.startMillis }
            .sortedBy { it.startMillis }
    }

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

        val totalBriefWakes = daySessions.sumOf { it.briefWakeCount }
        val totalAlarmDismisses = daySessions.sumOf { it.alarmDismissCount }

        // 1. Duration adequacy score (up to 50 points)
        val goal = sleepGoalMinutes.coerceAtLeast(180).toFloat()
        val durationErrorRatio = abs(totalMinutes - goal) / (goal * 0.65f)
        val durationScore = (50f * (1f - durationErrorRatio).coerceIn(0f, 1f))

        // 2. Bedtime & wake-up regularity across last 7 days (up to 35 points)
        val recentPrimaries = (-6..0).mapNotNull { offset ->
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
            32f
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

        // 3. Consolidation & interruption score (up to 15 points)
        val sessionCountPenalty = if (daySessions.size <= 2) 0f else (daySessions.size - 2) * 2.5f
        val interruptionPenalty = (totalBriefWakes * 0.8f + totalAlarmDismisses * 0.5f).coerceAtMost(4f)
        val consolidationScore = (15f - sessionCountPenalty - interruptionPenalty).coerceAtLeast(4f)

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
            scoreLabel = label,
            totalBriefWakeCount = totalBriefWakes,
            totalAlarmDismissCount = totalAlarmDismisses
        )
    }

    fun buildSevenDayChart(
        selectedDayOffset: Int,
        allSessions: List<SleepSessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<DayBarPoint> = buildPeriodChart(selectedDayOffset, 7, allSessions, timeZone)

    fun buildPeriodChart(
        selectedDayOffset: Int,
        daysCount: Int,
        allSessions: List<SleepSessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<DayBarPoint> {
        val count = daysCount.coerceAtLeast(1)
        return (-(count - 1)..0).map { rel ->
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

    fun calculatePeriodStats(
        period: ReportPeriod,
        selectedDayOffset: Int,
        allSessions: List<SleepSessionEntity>,
        sleepGoalMinutes: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): PeriodStatsSummary {
        val bars = buildPeriodChart(selectedDayOffset, period.daysCount, allSessions, timeZone)
        val daysWithDataBars = bars.filter { it.totalMinutes > 0L }
        val totalSleep = daysWithDataBars.sumOf { it.totalMinutes }
        val avgSleep = if (daysWithDataBars.isNotEmpty()) totalSleep / daysWithDataBars.size else 0L
        val goalReached = bars.count { it.totalMinutes >= sleepGoalMinutes }

        val periodStartBounds = JalaliCalendar.getDayBoundsForOffset(selectedDayOffset - (period.daysCount - 1), timeZone)
        val periodEndBounds = JalaliCalendar.getDayBoundsForOffset(selectedDayOffset, timeZone)
        val periodSessions = allSessions.filter {
            it.endMillis in periodStartBounds.startMillis until periodEndBounds.endMillis && it.endMillis > it.startMillis
        }

        val scores = (-(period.daysCount - 1)..0).mapNotNull { rel ->
            val b = JalaliCalendar.getDayBoundsForOffset(selectedDayOffset + rel, timeZone)
            calculateDailySummary(b, allSessions, sleepGoalMinutes, timeZone).regularityScore
        }
        val avgScore = if (scores.isNotEmpty()) scores.average().roundToInt() else null

        val primaryNightSessions = (-(period.daysCount - 1)..0).mapNotNull { rel ->
            val b = JalaliCalendar.getDayBoundsForOffset(selectedDayOffset + rel, timeZone)
            val attributed = sessionsAttributedToDay(allSessions, b.startMillis, b.endMillis)
            attributed.filter { it.type == SleepType.NIGHT_SLEEP }.maxByOrNull { it.endMillis - it.startMillis }
                ?: attributed.maxByOrNull { it.endMillis - it.startMillis }
        }

        val avgBedtimeFa = if (primaryNightSessions.isNotEmpty()) {
            val avgCentered = primaryNightSessions.map { minuteOfDayCenteredAtNoon(it.startMillis, timeZone) }.average().roundToInt()
            val wrapped = ((avgCentered % 1440) + 1440) % 1440
            JalaliCalendar.formatHourMinuteFa(wrapped / 60, wrapped % 60)
        } else null

        val avgWakeFa = if (primaryNightSessions.isNotEmpty()) {
            val avgWake = primaryNightSessions.map { minuteOfDay(it.endMillis, timeZone) }.average().roundToInt()
            val wrapped = ((avgWake % 1440) + 1440) % 1440
            JalaliCalendar.formatHourMinuteFa(wrapped / 60, wrapped % 60)
        } else null

        return PeriodStatsSummary(
            period = period,
            bars = bars,
            averageSleepMinutes = avgSleep,
            totalSleepMinutes = totalSleep,
            daysWithData = daysWithDataBars.size,
            goalReachedDays = goalReached,
            averageScore = avgScore,
            totalNapsCount = periodSessions.count { it.type == SleepType.NAP },
            averageBedtimeFa = avgBedtimeFa,
            averageWakeFa = avgWakeFa,
            totalAlarmDismissCount = periodSessions.sumOf { it.alarmDismissCount },
            totalBriefWakeCount = periodSessions.sumOf { it.briefWakeCount }
        )
    }

    fun calculateMultiPeriodAverages(
        selectedDayOffset: Int,
        allSessions: List<SleepSessionEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): MultiPeriodAverages {
        val monthlyBars = buildPeriodChart(selectedDayOffset, 30, allSessions, timeZone)
        val tenDayBars = monthlyBars.takeLast(10)
        val weeklyBars = monthlyBars.takeLast(7)

        val wData = weeklyBars.filter { it.totalMinutes > 0L }
        val tData = tenDayBars.filter { it.totalMinutes > 0L }
        val mData = monthlyBars.filter { it.totalMinutes > 0L }

        return MultiPeriodAverages(
            weeklyAverageMinutes = if (wData.isNotEmpty()) wData.sumOf { it.totalMinutes } / wData.size else 0L,
            tenDayAverageMinutes = if (tData.isNotEmpty()) tData.sumOf { it.totalMinutes } / tData.size else 0L,
            monthlyAverageMinutes = if (mData.isNotEmpty()) mData.sumOf { it.totalMinutes } / mData.size else 0L,
            weeklyDaysWithData = wData.size,
            tenDayDaysWithData = tData.size,
            monthlyDaysWithData = mData.size
        )
    }

    private fun minuteOfDay(millis: Long, timeZone: TimeZone): Double {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).toDouble()
    }

    private fun minuteOfDayCenteredAtNoon(millis: Long, timeZone: TimeZone): Double {
        val raw = minuteOfDay(millis, timeZone)
        return if (raw >= 720.0) raw - 1440.0 else raw
    }
}
