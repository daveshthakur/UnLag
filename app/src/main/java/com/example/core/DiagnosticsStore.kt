package com.example.core

import android.content.Context
import com.example.util.AppConfig
import com.example.util.SecuritySanitizer
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class DiagnosticEvent(
    val id: String,
    val timestampUtc: String,
    val source: String,
    val errorType: String,
    val message: String,
    val appVersion: String
)

/**
 * Global zero-PII local error recorder for uncaught exceptions, coroutine rejections,
 * and contained feature-boundary faults. Backed strictly by SafeStorage.
 */
object DiagnosticsStore {
    private const val DOMAIN = "diagnostics"
    private const val KEY_EVENTS = "events_json"
    private const val MAX_EVENTS = 40

    private val lock = Any()
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val pathRegex = Regex("""(/[A-Za-z0-9._-]+){3,}""")
    private val keyRegex = Regex("""AIza[0-9A-Za-z\-_]{16,}""")

    @Volatile
    private var storage: SafeStorage? = null

    @Volatile
    private var handlerInstalled = false

    private val _events = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val events: StateFlow<List<DiagnosticEvent>> = _events.asStateFlow()

    val coroutineExceptionHandler: CoroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        recordThrowable("coroutine", throwable)
    }

    fun initialize(context: Context) {
        synchronized(lock) {
            if (storage == null) {
                storage = SafeStorage.getInstance(context.applicationContext)
                _events.value = loadEventsLocked()
            }
        }
    }

    fun installGlobalHandler(context: Context) {
        initialize(context)
        synchronized(lock) {
            if (handlerInstalled) return
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    recordThrowable("uncaught:${thread.name.take(24)}", throwable)
                } catch (_: Exception) {
                    // Never mask original uncaught exception
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            handlerInstalled = true
        }
    }

    fun recordThrowable(source: String, throwable: Throwable) {
        val type = throwable.javaClass.simpleName.ifBlank { "Throwable" }
        val rawMsg = throwable.message ?: "Unexpected runtime error"
        recordError(source = source, errorType = type, rawMessage = rawMsg)
    }

    fun recordError(source: String, errorType: String, rawMessage: String) {
        val cleanSource = SecuritySanitizer.sanitizeSingleLineInput(source, 40).ifBlank { "app" }
        val cleanType = SecuritySanitizer.sanitizeSingleLineInput(errorType, 48).ifBlank { "Error" }
        val cleanMsg = scrubSensitiveFragments(rawMessage)

        val event = DiagnosticEvent(
            id = UUID.randomUUID().toString().take(8),
            timestampUtc = formatUtcNow(),
            source = cleanSource,
            errorType = cleanType,
            message = cleanMsg,
            appVersion = AppConfig.VERSION_DISPLAY
        )

        synchronized(lock) {
            val updated = (_events.value + event).takeLast(MAX_EVENTS)
            _events.value = updated
            persistEventsLocked(updated)
        }
    }

    fun clear() {
        synchronized(lock) {
            _events.value = emptyList()
            storage?.putJsonArray(DOMAIN, KEY_EVENTS, JSONArray())
        }
    }

    fun buildCopyableReport(): String {
        val snapshot = _events.value
        val sb = StringBuilder()
        sb.append("=== UNLAG LOCAL DIAGNOSTICS (ZERO PERSONAL DATA) ===\n")
        sb.append("Version: ${AppConfig.VERSION_DISPLAY}\n")
        sb.append("Storage Schema: v${SafeStorage.CURRENT_SCHEMA_VERSION}\n")
        sb.append("Recorded Events: ${snapshot.size}\n\n")
        if (snapshot.isEmpty()) {
            sb.append("No uncaught errors or feature faults recorded.\n")
        } else {
            snapshot.asReversed().forEachIndexed { idx, ev ->
                sb.append("#${idx + 1} [${ev.timestampUtc}] (${ev.source})\n")
                sb.append("Type: ${ev.errorType}\n")
                sb.append("Detail: ${ev.message}\n")
                sb.append("Build: ${ev.appVersion}\n")
                sb.append("----------------------------------------\n")
            }
        }
        return sb.toString()
    }

    private fun scrubSensitiveFragments(input: String): String {
        var clean = SecuritySanitizer.sanitizeSingleLineInput(input, 220)
        clean = SecuritySanitizer.stripLinksAndHtml(clean)
        clean = emailRegex.replace(clean, "[redacted-email]")
        clean = keyRegex.replace(clean, "[redacted-key]")
        clean = pathRegex.replace(clean, "[redacted-path]")
        return clean.ifBlank { "Sanitized runtime error" }
    }

    private fun loadEventsLocked(): List<DiagnosticEvent> {
        val store = storage ?: return emptyList()
        val arr = store.getValidatedJsonArray(DOMAIN, KEY_EVENTS) { obj ->
            obj.optString("id", "").isNotBlank() && obj.optString("errorType", "").isNotBlank()
        }
        val out = mutableListOf<DiagnosticEvent>()
        for (i in 0 until minOf(arr.length(), MAX_EVENTS)) {
            val obj = arr.optJSONObject(i) ?: continue
            out.add(
                DiagnosticEvent(
                    id = obj.optString("id", "").take(16),
                    timestampUtc = obj.optString("timestampUtc", ""),
                    source = obj.optString("source", "app"),
                    errorType = obj.optString("errorType", "Error"),
                    message = scrubSensitiveFragments(obj.optString("message", "")),
                    appVersion = obj.optString("appVersion", AppConfig.VERSION_DISPLAY)
                )
            )
        }
        return out
    }

    private fun persistEventsLocked(list: List<DiagnosticEvent>) {
        val store = storage ?: return
        val arr = JSONArray()
        list.takeLast(MAX_EVENTS).forEach { ev ->
            arr.put(JSONObject().apply {
                put("id", ev.id)
                put("timestampUtc", ev.timestampUtc)
                put("source", ev.source)
                put("errorType", ev.errorType)
                put("message", ev.message)
                put("appVersion", ev.appVersion)
            })
        }
        store.putJsonArray(DOMAIN, KEY_EVENTS, arr)
    }

    private fun formatUtcNow(): String {
        return try {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())
        } catch (_: Exception) {
            "UTC"
        }
    }
}
