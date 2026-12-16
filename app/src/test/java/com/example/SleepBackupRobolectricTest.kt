package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPayload
import com.example.data.local.DismissedSuggestionEntity
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepSettings
import com.example.data.local.SleepType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SleepBackupRobolectricTest {

    @Test
    fun `json backup roundtrip preserves settings, sessions, and dismissed suggestions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = BackupManager(context)

        val payload = BackupPayload(
            settings = SleepSettings(
                sleepGoalMinutes = 510,
                inactivityThresholdMinutes = 75,
                autoDetectEnabled = true
            ),
            sessions = listOf(
                SleepSessionEntity(
                    startMillis = 1_700_000_000_000L,
                    endMillis = 1_700_028_800_000L,
                    type = SleepType.NIGHT_SLEEP,
                    isAutoDetected = true,
                    qualityRating = 5,
                    note = "خواب آرام"
                ),
                SleepSessionEntity(
                    startMillis = 1_700_050_000_000L,
                    endMillis = 1_700_052_700_000L,
                    type = SleepType.NAP,
                    isAutoDetected = false,
                    qualityRating = 4,
                    note = "چرت بعدازظهر"
                )
            ),
            dismissedSuggestions = listOf(
                DismissedSuggestionEntity(
                    signature = "12345_12405",
                    startMillis = 1_700_060_000_000L,
                    endMillis = 1_700_063_600_000L
                )
            )
        )

        val json = manager.serializeToJson(payload)
        assertTrue(json.contains("SabteKhab"))

        val restored = manager.deserializeFromJson(json)
        assertEquals(510, restored.settings.sleepGoalMinutes)
        assertEquals(75, restored.settings.inactivityThresholdMinutes)
        assertTrue(restored.settings.autoDetectEnabled)
        assertEquals(2, restored.sessions.size)
        assertEquals(SleepType.NIGHT_SLEEP, restored.sessions[0].type)
        assertEquals("خواب آرام", restored.sessions[0].note)
        assertEquals(SleepType.NAP, restored.sessions[1].type)
        assertEquals(1, restored.dismissedSuggestions.size)
        assertEquals("12345_12405", restored.dismissedSuggestions[0].signature)
    }
}
