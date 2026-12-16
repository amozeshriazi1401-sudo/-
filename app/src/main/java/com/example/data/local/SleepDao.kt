package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SleepDao {

    @Query("SELECT * FROM sleep_sessions ORDER BY startMillis ASC")
    fun observeAllSessions(): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions ORDER BY startMillis ASC")
    suspend fun getAllSessionsOnce(): List<SleepSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SleepSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<SleepSessionEntity>)

    @Update
    suspend fun updateSession(session: SleepSessionEntity)

    @Query("DELETE FROM sleep_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM sleep_sessions")
    suspend fun deleteAllSessions()

    @Query("SELECT * FROM dismissed_suggestions")
    fun observeAllDismissed(): Flow<List<DismissedSuggestionEntity>>

    @Query("SELECT * FROM dismissed_suggestions")
    suspend fun getAllDismissedOnce(): List<DismissedSuggestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDismissed(item: DismissedSuggestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDismissedList(items: List<DismissedSuggestionEntity>)

    @Query("DELETE FROM dismissed_suggestions")
    suspend fun deleteAllDismissed()
}
