package com.example.data.repository

import android.content.Context
import com.example.core.SafeStorage
import com.example.util.SecuritySanitizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class UserWinRecord(
    val gameTitle: String,
    val fpsBefore: Int?,
    val fpsAfter: Int?,
    val timestamp: Long
) {
    val gain: Int?
        get() = if (fpsBefore != null && fpsAfter != null && fpsAfter > fpsBefore) {
            fpsAfter - fpsBefore
        } else null
}

data class WinsSummary(
    val totalGamesTuned: Int,
    val averageGainFps: Int?,
    val records: List<UserWinRecord>
)

class WinsRepository(
    context: Context,
    private val storage: SafeStorage = SafeStorage(context.applicationContext)
) {
    companion object {
        private const val DOMAIN = "wins"
        private const val KEY_RECORDS = "records"
        private const val MAX_RECORDS = 100
    }

    private val _winsSummary = MutableStateFlow(loadSummary())
    val winsSummary: StateFlow<WinsSummary> = _winsSummary.asStateFlow()

    private fun loadSummary(): WinsSummary {
        val list = mutableListOf<UserWinRecord>()
        val arr = storage.getValidatedJsonArray(DOMAIN, KEY_RECORDS)
        val limit = minOf(arr.length(), MAX_RECORDS)
        for (i in 0 until limit) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = SecuritySanitizer.sanitizeSingleLineInput(
                obj.optString("gameTitle", "Unknown Game"),
                SecuritySanitizer.MAX_GAME_TITLE_LENGTH
            ).ifBlank { "Unknown Game" }
            val beforeRaw = if (obj.has("fpsBefore")) obj.optInt("fpsBefore", -1) else -1
            val afterRaw = if (obj.has("fpsAfter")) obj.optInt("fpsAfter", -1) else -1
            val before = beforeRaw.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }
            val after = afterRaw.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }
            val ts = obj.optLong("timestamp", System.currentTimeMillis()).coerceAtLeast(0L)
            list.add(
                UserWinRecord(
                    gameTitle = title,
                    fpsBefore = before,
                    fpsAfter = after,
                    timestamp = ts
                )
            )
        }

        val validGains = list.mapNotNull { it.gain }
        val avgGain = if (validGains.isNotEmpty()) validGains.average().toInt() else null

        return WinsSummary(
            totalGamesTuned = list.size,
            averageGainFps = avgGain,
            records = list
        )
    }

    fun recordWin(gameTitle: String, fpsBefore: Int?, fpsAfter: Int?) {
        val cleanTitle = SecuritySanitizer.sanitizeSingleLineInput(gameTitle, SecuritySanitizer.MAX_GAME_TITLE_LENGTH)
            .ifBlank { "Unknown Game" }
        val cleanBefore = fpsBefore?.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }
        val cleanAfter = fpsAfter?.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }

        val current = _winsSummary.value.records.toMutableList()
        current.add(
            UserWinRecord(
                gameTitle = cleanTitle,
                fpsBefore = cleanBefore,
                fpsAfter = cleanAfter,
                timestamp = System.currentTimeMillis()
            )
        )
        val bounded = if (current.size > MAX_RECORDS) current.takeLast(MAX_RECORDS) else current

        val arr = JSONArray()
        bounded.forEach { win ->
            val obj = JSONObject().apply {
                put("gameTitle", win.gameTitle)
                win.fpsBefore?.let { put("fpsBefore", it) }
                win.fpsAfter?.let { put("fpsAfter", it) }
                put("timestamp", win.timestamp)
            }
            arr.put(obj)
        }
        storage.putJsonArray(DOMAIN, KEY_RECORDS, arr)

        val validGains = bounded.mapNotNull { it.gain }
        val avgGain = if (validGains.isNotEmpty()) validGains.average().toInt() else null

        _winsSummary.value = WinsSummary(
            totalGamesTuned = bounded.size,
            averageGainFps = avgGain,
            records = bounded
        )
    }

    fun toJsonArray(): JSONArray {
        val arr = JSONArray()
        _winsSummary.value.records.forEach { win ->
            arr.put(JSONObject().apply {
                put("gameTitle", win.gameTitle)
                win.fpsBefore?.let { put("fpsBefore", it) }
                win.fpsAfter?.let { put("fpsAfter", it) }
                put("timestamp", win.timestamp)
                put("selfReported", true)
            })
        }
        return arr
    }

    fun replaceFromCloud(cloudRecords: List<UserWinRecord>) {
        val bounded = cloudRecords.take(MAX_RECORDS)
        val arr = JSONArray()
        bounded.forEach { win ->
            val obj = JSONObject().apply {
                put("gameTitle", win.gameTitle)
                win.fpsBefore?.let { put("fpsBefore", it) }
                win.fpsAfter?.let { put("fpsAfter", it) }
                put("timestamp", win.timestamp)
            }
            arr.put(obj)
        }
        storage.putJsonArray(DOMAIN, KEY_RECORDS, arr)

        val validGains = bounded.mapNotNull { it.gain }
        val avgGain = if (validGains.isNotEmpty()) validGains.average().toInt() else null

        _winsSummary.value = WinsSummary(
            totalGamesTuned = bounded.size,
            averageGainFps = avgGain,
            records = bounded
        )
    }

    fun clearAll() {
        storage.clearDomain(DOMAIN)
        _winsSummary.value = WinsSummary(totalGamesTuned = 0, averageGainFps = null, records = emptyList())
    }
}
