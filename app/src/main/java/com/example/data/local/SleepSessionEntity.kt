package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sleep_sessions")
data class SleepSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startMillis: Long,
    val endMillis: Long,
    val type: SleepType,
    val isAutoDetected: Boolean = false,
    val qualityRating: Int = 4,
    val note: String = "",
    val briefWakeCount: Int = 0,
    val alarmDismissCount: Int = 0,
    val wakeReason: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
