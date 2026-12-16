package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.DismissedSuggestionEntity
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepSettings
import com.example.data.local.SleepType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val settings: SleepSettings,
    val sessions: List<SleepSessionEntity>,
    val dismissedSuggestions: List<DismissedSuggestionEntity>
)

sealed interface BackupResult {
    data class ExportSuccess(val sessionCount: Int) : BackupResult
    data class ImportSuccess(val sessionCount: Int) : BackupResult
    data class Failure(val messageFa: String) : BackupResult
}

class BackupManager(private val context: Context) {

    fun serializeToJson(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("app", "SabteKhab")
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())

            put("settings", JSONObject().apply {
                put("sleepGoalMinutes", payload.settings.sleepGoalMinutes)
                put("inactivityThresholdMinutes", payload.settings.inactivityThresholdMinutes)
                put("autoDetectEnabled", payload.settings.autoDetectEnabled)
            })

            val sessionsArray = JSONArray()
            for (s in payload.sessions) {
                sessionsArray.put(JSONObject().apply {
                    put("startMillis", s.startMillis)
                    put("endMillis", s.endMillis)
                    put("type", s.type.name)
                    put("isAutoDetected", s.isAutoDetected)
                    put("qualityRating", s.qualityRating)
                    put("note", s.note)
                    put("createdAtMillis", s.createdAtMillis)
                })
            }
            put("sessions", sessionsArray)

            val dismissedArray = JSONArray()
            for (d in payload.dismissedSuggestions) {
                dismissedArray.put(JSONObject().apply {
                    put("signature", d.signature)
                    put("startMillis", d.startMillis)
                    put("endMillis", d.endMillis)
                    put("dismissedAtMillis", d.dismissedAtMillis)
                })
            }
            put("dismissedSuggestions", dismissedArray)
        }
        return root.toString(2)
    }

    fun deserializeFromJson(jsonText: String): BackupPayload {
        val root = JSONObject(jsonText)
        val settingsObj = root.optJSONObject("settings")
        val settings = if (settingsObj != null) {
            SleepSettings(
                sleepGoalMinutes = settingsObj.optInt("sleepGoalMinutes", 480).coerceIn(240, 720),
                inactivityThresholdMinutes = settingsObj.optInt("inactivityThresholdMinutes", 60).coerceIn(30, 240),
                autoDetectEnabled = settingsObj.optBoolean("autoDetectEnabled", true)
            )
        } else {
            SleepSettings()
        }

        val sessionsArray = root.optJSONArray("sessions")
            ?: throw IllegalArgumentException("فهرست بازه‌های خواب در فایل یافت نشد")

        val sessions = mutableListOf<SleepSessionEntity>()
        for (i in 0 until sessionsArray.length()) {
            val obj = sessionsArray.getJSONObject(i)
            val start = obj.getLong("startMillis")
            val end = obj.getLong("endMillis")
            if (end <= start) continue
            val typeStr = obj.optString("type", SleepType.NIGHT_SLEEP.name)
            val type = SleepType.entries.firstOrNull { it.name == typeStr } ?: SleepType.NIGHT_SLEEP
            sessions.add(
                SleepSessionEntity(
                    startMillis = start,
                    endMillis = end,
                    type = type,
                    isAutoDetected = obj.optBoolean("isAutoDetected", false),
                    qualityRating = obj.optInt("qualityRating", 4).coerceIn(1, 5),
                    note = obj.optString("note", ""),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            )
        }

        val dismissedArray = root.optJSONArray("dismissedSuggestions") ?: JSONArray()
        val dismissed = mutableListOf<DismissedSuggestionEntity>()
        for (i in 0 until dismissedArray.length()) {
            val obj = dismissedArray.getJSONObject(i)
            val sig = obj.optString("signature", "")
            if (sig.isBlank()) continue
            dismissed.add(
                DismissedSuggestionEntity(
                    signature = sig,
                    startMillis = obj.optLong("startMillis", 0L),
                    endMillis = obj.optLong("endMillis", 0L),
                    dismissedAtMillis = obj.optLong("dismissedAtMillis", System.currentTimeMillis())
                )
            )
        }

        return BackupPayload(
            settings = settings,
            sessions = sessions,
            dismissedSuggestions = dismissed
        )
    }

    suspend fun writeBackupToUri(uri: Uri, payload: BackupPayload): BackupResult = withContext(Dispatchers.IO) {
        try {
            val json = serializeToJson(payload)
            val out = context.contentResolver.openOutputStream(uri)
                ?: return@withContext BackupResult.Failure("امکان نوشتن در مسیر انتخاب‌شده وجود ندارد")
            out.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(json)
            }
            BackupResult.ExportSuccess(payload.sessions.size)
        } catch (e: Exception) {
            BackupResult.Failure("خطا در ذخیره فایل پشتیبان: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun readBackupFromUri(uri: Uri): Result<BackupPayload> = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("امکان خواندن فایل انتخاب‌شده وجود ندارد"))
            val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            Result.success(deserializeFromJson(text))
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("فایل JSON معتبر نیست یا ساختار آن ناسازگار است"))
        }
    }
}
