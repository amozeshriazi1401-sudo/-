package com.example.util

import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepSettings
import com.example.data.local.SleepType
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class CycleSuggestion(
    val cycles: Int,
    val sleepHoursTextFa: String,
    val bedtimeFormattedFa: String,
    val closeEyesFormattedFa: String,
    val isRecommended: Boolean
)

data class SleepGuidancePlan(
    val targetBedtimeFa: String,        // Time you actually want to be asleep
    val targetWakeFa: String,           // Target wake-up time
    val targetDurationMinutes: Int,
    val goToBedTimeFa: String,          // When to get into bed
    val putPhoneDownTimeFa: String,     // When to stop using phone
    val closeEyesTimeFa: String,        // When to turn off lights and close eyes
    val phoneOffBufferMinutes: Int,
    val inBedBufferMinutes: Int,
    val onsetLatencyMinutes: Int,
    val averageRecentBedtimeFa: String?,
    val averageRecentWakeFa: String?,
    val adviceTitleFa: String,
    val adviceBodyFa: String,
    val cycleSuggestions: List<CycleSuggestion>
)

object SleepCoachCalculator {

    fun calculateGuidance(
        settings: SleepSettings,
        allSessions: List<SleepSessionEntity>,
        referenceDayOffset: Int = 0,
        timeZone: TimeZone = TimeZone.getDefault()
    ): SleepGuidancePlan {
        val targetBedTotal = wrapMinutes(settings.targetBedtimeHour * 60 + settings.targetBedtimeMinute)
        val targetWakeTotal = wrapMinutes(settings.targetWakeHour * 60 + settings.targetWakeMinute)

        val targetDuration = if (targetBedTotal >= targetWakeTotal) {
            (1440 - targetBedTotal) + targetWakeTotal
        } else {
            (targetWakeTotal - targetBedTotal).coerceAtLeast(60)
        }

        val latency = settings.sleepOnsetLatencyMinutes.coerceIn(0, 45)
        val screenOffBuffer = settings.screenOffBeforeSleepMinutes.coerceIn(10, 60)
        val inBedBuffer = settings.inBedBeforePhoneOffMinutes.coerceIn(0, 45)

        val closeEyesTotal = wrapMinutes(targetBedTotal - latency)
        val putPhoneDownTotal = wrapMinutes(closeEyesTotal - screenOffBuffer)
        val goToBedTotal = wrapMinutes(putPhoneDownTotal - inBedBuffer)

        // Last 7 days average pattern
        val refBounds = JalaliCalendar.getDayBoundsForOffset(referenceDayOffset, timeZone)
        val recentNightSessions = (-6..0).mapNotNull { rel ->
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = refBounds.startMillis
                add(Calendar.DAY_OF_YEAR, rel)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.timeInMillis
            val dayList = SleepScoreCalculator.sessionsAttributedToDay(allSessions, start, end)
            dayList.filter { it.type == SleepType.NIGHT_SLEEP }.maxByOrNull { it.endMillis - it.startMillis }
                ?: dayList.maxByOrNull { it.endMillis - it.startMillis }
        }

        val avgBedtimeMinCentered = if (recentNightSessions.isNotEmpty()) {
            recentNightSessions.map { centeredMinuteOfDay(it.startMillis, timeZone) }.average()
        } else null

        val avgWakeMin = if (recentNightSessions.isNotEmpty()) {
            recentNightSessions.map { minuteOfDay(it.endMillis, timeZone) }.average()
        } else null

        val avgRecentDuration = if (recentNightSessions.isNotEmpty()) {
            recentNightSessions.map { (it.endMillis - it.startMillis) / 60_000L }.average().roundToInt()
        } else null

        val targetBedCentered = if (targetBedTotal >= 720) targetBedTotal - 1440 else targetBedTotal

        val (adviceTitle, adviceBody) = buildPersonalizedAdvice(
            recentCount = recentNightSessions.size,
            avgBedCentered = avgBedtimeMinCentered,
            targetBedCentered = targetBedCentered.toDouble(),
            avgDuration = avgRecentDuration,
            targetDuration = targetDuration,
            putPhoneDownFa = formatMinFa(putPhoneDownTotal),
            closeEyesFa = formatMinFa(closeEyesTotal)
        )

        // 90-minute sleep cycles anchored to target wake-up
        val cycles = listOf(4, 5, 6).map { count ->
            val totalSleepMins = count * 90
            val idealFallAsleep = wrapMinutes(targetWakeTotal - totalSleepMins)
            val idealCloseEyes = wrapMinutes(idealFallAsleep - latency)
            val hours = totalSleepMins / 60
            val mins = totalSleepMins % 60
            val durLabel = if (mins > 0) {
                "${JalaliCalendar.formatIntFa(hours)} ساعت و ${JalaliCalendar.formatIntFa(mins)} دقیقه"
            } else {
                "${JalaliCalendar.formatIntFa(hours)} ساعت"
            }
            CycleSuggestion(
                cycles = count,
                sleepHoursTextFa = durLabel,
                bedtimeFormattedFa = formatMinFa(idealFallAsleep),
                closeEyesFormattedFa = formatMinFa(idealCloseEyes),
                isRecommended = count == 5
            )
        }

        return SleepGuidancePlan(
            targetBedtimeFa = formatMinFa(targetBedTotal),
            targetWakeFa = formatMinFa(targetWakeTotal),
            targetDurationMinutes = targetDuration,
            goToBedTimeFa = formatMinFa(goToBedTotal),
            putPhoneDownTimeFa = formatMinFa(putPhoneDownTotal),
            closeEyesTimeFa = formatMinFa(closeEyesTotal),
            phoneOffBufferMinutes = screenOffBuffer,
            inBedBufferMinutes = inBedBuffer,
            onsetLatencyMinutes = latency,
            averageRecentBedtimeFa = avgBedtimeMinCentered?.let { formatMinFa(wrapMinutes(it.roundToInt())) },
            averageRecentWakeFa = avgWakeMin?.let { formatMinFa(wrapMinutes(it.roundToInt())) },
            adviceTitleFa = adviceTitle,
            adviceBodyFa = adviceBody,
            cycleSuggestions = cycles
        )
    }

    private fun buildPersonalizedAdvice(
        recentCount: Int,
        avgBedCentered: Double?,
        targetBedCentered: Double,
        avgDuration: Int?,
        targetDuration: Int,
        putPhoneDownFa: String,
        closeEyesFa: String
    ): Pair<String, String> {
        if (recentCount < 2 || avgBedCentered == null || avgDuration == null) {
            return "برنامه پیشنهادی امشب" to
                "برای رسیدن به برنامه هدف، ساعت $putPhoneDownFa گوشی را کنار بگذارید و حدود $closeEyesFa چشم‌هایتان را ببندید تا بدن آرام‌آرام وارد خواب عمیق شود."
        }

        val bedDriftMins = (avgBedCentered - targetBedCentered).roundToInt()
        val durationDiffMins = avgDuration - targetDuration

        return when {
            durationDiffMins <= -45 -> {
                val deficitFa = JalaliCalendar.formatDurationFa(abs(durationDiffMins).toLong())
                "کمبود خواب در هفته اخیر ($deficitFa)" to
                    "میانگین خواب شبانه شما کمتر از هدف است. امشب بهتر است ۱۵ تا ۳۰ دقیقه زودتر (حدود $putPhoneDownFa) گوشی را کنار بگذارید تا کمبود خواب جبران شود."
            }
            bedDriftMins >= 45 -> {
                val lateFa = JalaliCalendar.formatIntFa(bedDriftMins)
                "خوابیدن دیرتر از برنامه ($lateFa دقیقه)" to
                    "در روزهای اخیر به طور میانگین دیرتر از هدف خوابیده‌اید. برای تنظیم ساعت زیستی، ساعت $putPhoneDownFa نور صفحه را قطع کنید و ساعت $closeEyesFa در تاریکی بخوابید."
            }
            bedDriftMins <= -45 -> {
                "زودتر از برنامه می‌خوابید" to
                    "بدن شما به صورت طبیعی زودتر از ساعت هدف آماده خواب می‌شود. در صورت تمایل می‌توانید ساعت خواب هدف را کمی عقب‌تر بیاورید تا با ریتم بدنتان هماهنگ‌تر شود."
            }
            else -> {
                "نظم خواب شما بسیار عالی است" to
                    "زمان خواب و بیداری شما هماهنگ با هدف روزانه است. همین روال را حفظ کنید و امشب راس ساعت $putPhoneDownFa گوشی را کنار بگذارید."
            }
        }
    }

    private fun wrapMinutes(total: Int): Int {
        val mod = total % 1440
        return if (mod < 0) mod + 1440 else mod
    }

    private fun formatMinFa(totalMinutes: Int): String {
        val wrapped = wrapMinutes(totalMinutes)
        return JalaliCalendar.formatHourMinuteFa(wrapped / 60, wrapped % 60)
    }

    private fun minuteOfDay(millis: Long, timeZone: TimeZone): Double {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).toDouble()
    }

    private fun centeredMinuteOfDay(millis: Long, timeZone: TimeZone): Double {
        val raw = minuteOfDay(millis, timeZone)
        return if (raw >= 720.0) raw - 1440.0 else raw
    }
}
