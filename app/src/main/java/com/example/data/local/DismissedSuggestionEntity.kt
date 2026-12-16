package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dismissed_suggestions")
data class DismissedSuggestionEntity(
    @PrimaryKey val signature: String,
    val startMillis: Long,
    val endMillis: Long,
    val dismissedAtMillis: Long = System.currentTimeMillis()
)
