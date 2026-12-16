package com.example.data.local

import androidx.room.TypeConverter

class SleepConverters {
    @TypeConverter
    fun fromSleepType(type: SleepType): String = type.name

    @TypeConverter
    fun toSleepType(value: String): SleepType =
        SleepType.entries.firstOrNull { it.name == value } ?: SleepType.NIGHT_SLEEP
}
