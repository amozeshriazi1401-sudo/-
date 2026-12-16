package com.example.util

import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
)

data class DayBounds(
    val startMillis: Long,
    val endMillis: Long,
    val epochDay: Long
)

object JalaliCalendar {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    private val monthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    // Calendar.DAY_OF_WEEK: 1=Sunday .. 7=Saturday
    private val weekdayNames = arrayOf(
        "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه", "شنبه"
    )

    private val weekdayShortNames = arrayOf(
        "ی", "د", "س", "چ", "پ", "ج", "ش"
    )

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatIntFa(value: Int): String = toPersianDigits(value.toString())

    fun pad2Fa(value: Int): String = toPersianDigits(value.toString().padStart(2, '0'))

    fun getMonthName(month: Int): String = monthNames.getOrElse(month - 1) { "" }

    fun getWeekdayName(dayOfWeek: Int): String = weekdayNames.getOrElse(dayOfWeek - 1) { "" }

    fun getWeekdayShort(dayOfWeek: Int): String = weekdayShortNames.getOrElse(dayOfWeek - 1) { "" }

    fun isJalaliLeapYear(jy: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun getJalaliMonthLength(jy: Int, jm: Int): Int {
        return when {
            jm <= 6 -> 31
            jm <= 11 -> 30
            else -> if (isJalaliLeapYear(jy)) 30 else 29
        }
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) ((jm - 1) * 31) else (((jm - 7) * 30) + 186)
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun todayDayOffset(): Int = 0

    fun getDayBoundsForOffset(dayOffsetFromToday: Int, timeZone: TimeZone = TimeZone.getDefault()): DayBounds {
        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, dayOffsetFromToday)
        }
        val start = cal.timeInMillis
        val offsetMillis = timeZone.getOffset(start)
        val epochDay = (start + offsetMillis) / 86_400_000L
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val end = cal.timeInMillis
        return DayBounds(startMillis = start, endMillis = end, epochDay = epochDay)
    }

    fun getJalaliDateForMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): JalaliDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return gregorianToJalali(
            gy = cal.get(Calendar.YEAR),
            gm = cal.get(Calendar.MONTH) + 1,
            gd = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatFullJalaliDate(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val j = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val weekday = getWeekdayName(cal.get(Calendar.DAY_OF_WEEK))
        return "$weekday، ${formatIntFa(j.day)} ${getMonthName(j.month)} ${formatIntFa(j.year)}"
    }

    fun formatShortJalaliDay(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Pair<String, String> {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val j = gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val shortDay = getWeekdayShort(cal.get(Calendar.DAY_OF_WEEK))
        return shortDay to formatIntFa(j.day)
    }

    fun formatCompactDateFa(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val j = getJalaliDateForMillis(millis, timeZone)
        return "${formatIntFa(j.day)} ${getMonthName(j.month)}"
    }

    fun formatTimeFa(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return "${pad2Fa(h)}:${pad2Fa(m)}"
    }

    fun formatHourMinuteFa(hour: Int, minute: Int): String {
        return "${pad2Fa(hour)}:${pad2Fa(minute)}"
    }

    fun formatDurationFa(totalMinutes: Long): String {
        if (totalMinutes <= 0L) return "۰ دقیقه"
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "${toPersianDigits(hours.toString())} ساعت و ${toPersianDigits(mins.toString())} دقیقه"
            hours > 0L -> "${toPersianDigits(hours.toString())} ساعت"
            else -> "${toPersianDigits(mins.toString())} دقیقه"
        }
    }

    fun formatDurationShortFa(totalMinutes: Long): String {
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return "${toPersianDigits(hours.toString())}س ${pad2Fa(mins.toInt())}د"
    }

    fun formatCompactDurationFa(durationMillis: Long): String {
        val totalSeconds = (durationMillis / 1000L).coerceAtLeast(1L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0L -> "${formatIntFa(hours.toInt())}س ${pad2Fa(minutes.toInt())}د"
            minutes >= 5L -> "${formatIntFa(minutes.toInt())} دقیقه"
            minutes > 0L && seconds > 0L -> "${formatIntFa(minutes.toInt())}د ${formatIntFa(seconds.toInt())}ث"
            minutes > 0L -> "${formatIntFa(minutes.toInt())} دقیقه"
            else -> "${formatIntFa(seconds.toInt())} ثانیه"
        }
    }

    fun millisFromDayAndTime(dayStartMillis: Long, hour: Int, minute: Int, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = dayStartMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun getHourAndMinute(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Pair<Int, Int> {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
    }

    fun getHourOfDay(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY)
    }
}
