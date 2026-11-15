package com.example.util

import com.example.data.model.LagDiagnosisResult
import org.json.JSONArray
import org.json.JSONObject

/**
 * Input validation, link/HTML stripping, prompt-injection leak guard,
 * and strict JSON schema verification for all user text and Gemini output.
 */
object SecuritySanitizer {

    const val MAX_SEARCH_LENGTH = 60
    const val MAX_GAME_TITLE_LENGTH = 80
    const val MAX_ISSUE_LENGTH = 300
    const val MAX_PRESET_NOTE_LENGTH = 240
    const val MAX_GEMINI_ITEM_LENGTH = 260
    const val MAX_UPGRADE_ADVICE_LENGTH = 320
    const val MAX_FPS_INPUT = 999

    private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}&&[^\\r\\n\\t]]")
    private val SINGLE_LINE_CONTROL_REGEX = Regex("[\\p{Cntrl}]")
    private val URL_REGEX = Regex("(?i)\\b(?:https?://|www\\.|steam://|javascript:|data:)\\S+")
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\(([^)]+)\\)")
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val SENSITIVE_LEAK_PATTERNS = listOf(
        Regex("AIza[0-9A-Za-z_-]{20,}"),
        Regex("(?i)gemini_api_key"),
        Regex("(?i)-----BEGIN\\s+[A-Z ]*KEY-----"),
        Regex("(?i)<script\\b"),
        Regex("(?i)\\bsystem\\s*prompt\\b"),
        Regex("(?i)you are an expert pc hardware")
    )

    fun sanitizeSingleLineInput(input: String, maxLen: Int): String {
        val cleaned = input.replace(SINGLE_LINE_CONTROL_REGEX, " ")
        return cleaned.take(maxLen)
    }

    fun sanitizeMultilineInput(input: String, maxLen: Int): String {
        val cleaned = input.replace(CONTROL_CHARS_REGEX, "")
        return cleaned.take(maxLen)
    }

    /**
     * Strips URLs, HTML tags, markdown hyperlinks, and control characters so
     * model output and user notes render strictly as safe plain text.
     */
    fun stripLinksAndHtml(input: String): String {
        var out = input.replace(CONTROL_CHARS_REGEX, " ")
        out = out.replace(MARKDOWN_LINK_REGEX) { match -> match.groupValues[1] }
        out = out.replace(URL_REGEX, "[link removed]")
        out = out.replace(HTML_TAG_REGEX, "")
        return out.replace(Regex("\\s+"), " ").trim()
    }

    fun containsSensitiveLeakPattern(input: String): Boolean {
        return SENSITIVE_LEAK_PATTERNS.any { it.containsMatchIn(input) }
    }

    fun sanitizeFpsInput(raw: String): String {
        val digits = raw.filter { it.isDigit() }.take(3)
        val numeric = digits.toIntOrNull() ?: return ""
        if (numeric <= 0) return ""
        return numeric.coerceAtMost(MAX_FPS_INPUT).toString()
    }

    /**
     * Strictly validates Gemini JSON against { causes[], quickFixes[], whenToUpgrade },
     * strips any embedded links or HTML, and rejects suspicious prompt/key leaks.
     */
    fun validateAndSanitizeGeminiJson(rawJson: String): LagDiagnosisResult? {
        if (rawJson.isBlank() || rawJson.length > 8_192) return null
        if (containsSensitiveLeakPattern(rawJson)) return null

        return try {
            val json = JSONObject(rawJson)
            val causes = extractSanitizedStringList(
                array = json.optJSONArray("causes"),
                maxItems = 5,
                maxItemLen = MAX_GEMINI_ITEM_LENGTH
            )
            val quickFixes = extractSanitizedStringList(
                array = json.optJSONArray("quickFixes"),
                maxItems = 6,
                maxItemLen = MAX_GEMINI_ITEM_LENGTH
            )
            val rawUpgrade = json.opt("whenToUpgrade") as? String ?: return null
            val whenToUpgrade = stripLinksAndHtml(rawUpgrade).take(MAX_UPGRADE_ADVICE_LENGTH)

            if (causes.isEmpty() || quickFixes.isEmpty() || whenToUpgrade.isBlank()) {
                return null
            }
            if (containsSensitiveLeakPattern(whenToUpgrade)) return null

            LagDiagnosisResult(
                causes = causes,
                quickFixes = quickFixes,
                whenToUpgrade = whenToUpgrade
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun extractSanitizedStringList(
        array: JSONArray?,
        maxItems: Int,
        maxItemLen: Int
    ): List<String> {
        if (array == null || array.length() == 0) return emptyList()
        val limit = minOf(array.length(), maxItems)
        val result = mutableListOf<String>()
        for (i in 0 until limit) {
            val raw = array.opt(i) as? String ?: continue
            val sanitized = stripLinksAndHtml(raw).take(maxItemLen)
            if (sanitized.isNotBlank() && !containsSensitiveLeakPattern(sanitized)) {
                result.add(sanitized)
            }
        }
        return result
    }
}
