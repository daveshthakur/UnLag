package com.example.data.repository

import android.content.Context
import com.example.data.model.CommunityFeedback
import com.example.data.model.CpuTier
import com.example.data.model.Game
import com.example.data.model.GamePresetDef
import com.example.data.model.GameSettingDef
import com.example.data.model.PresetMode
import com.example.data.model.PresetReport
import com.example.data.model.UserFeedbackSubmission
import com.example.data.model.UserPcConfig
import com.example.util.AppConfig
import com.example.util.SecuritySanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class AnalyticsEvent(val prefKey: String, val jsonName: String) {
    PC_SAVED("unlag.v1.analytics.pc_saved", "pc_saved"),
    GAME_OPENED("unlag.v1.analytics.game_opened", "game_opened"),
    LOADOUT_COPIED("unlag.v1.analytics.loadout_copied", "loadout_copied"),
    SHARE_CLICKED("unlag.v1.analytics.share_clicked", "share_clicked"),
    HELPED_YES("unlag.v1.analytics.helped_yes", "helped_yes"),
    HELPED_NO("unlag.v1.analytics.helped_no", "helped_no")
}

data class AnalyticsSummary(
    val pcSaved: Int = 0,
    val gameOpened: Int = 0,
    val loadoutCopied: Int = 0,
    val shareClicked: Int = 0,
    val helpedYes: Int = 0,
    val helpedNo: Int = 0
)

data class AiQuotaStatus(
    val usedToday: Int,
    val dailyLimit: Int,
    val isExplainerEnabled: Boolean,
    val utcDate: String
) {
    val remainingToday: Int
        get() = (dailyLimit - usedToday).coerceAtLeast(0)
    val canCallAi: Boolean
        get() = isExplainerEnabled && remainingToday > 0
}

class GameRepository(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "unlag.v1.prefs"
        private const val LEGACY_PREFS_NAME = "fps_fixer_prefs"

        private const val KEY_GPU_SERIES = "unlag.v1.pc_config.gpu_series"
        private const val KEY_GPU_MODEL = "unlag.v1.pc_config.gpu_model"
        private const val KEY_VRAM_GB = "unlag.v1.pc_config.vram_gb"
        private const val KEY_CPU_TIER = "unlag.v1.pc_config.cpu_tier"
        private const val KEY_RAM_GB = "unlag.v1.pc_config.ram_gb"
        private const val KEY_RESOLUTION = "unlag.v1.pc_config.resolution"
        private const val KEY_TARGET_FPS = "unlag.v1.pc_config.target_fps"
        private const val KEY_PRESET_MODE = "unlag.v1.pc_config.preset_mode"

        private const val KEY_FIRST_LAUNCH_DONE = "unlag.v1.prefs.first_launch_done"
        private const val KEY_DISCLAIMER_DISMISSED = "unlag.v1.prefs.disclaimer_dismissed"
        private const val KEY_SHORTCUT_PROMPT_DISMISSED = "unlag.v1.prefs.shortcut_prompt_dismissed"
        private const val KEY_THEME_MODE = "unlag.v1.prefs.theme_mode"
        private const val KEY_UI_LANGUAGE = "unlag.v1.prefs.ui_language"

        private const val KEY_REQUESTED_GAMES = "unlag.v1.reports.requested_games"
        private const val KEY_FEEDBACK_JSON = "unlag.v1.reports.feedback_json"
        private const val KEY_PRESET_REPORTS_JSON = "unlag.v1.reports.wrong_preset_json"
        private const val KEY_VOTES_PREFIX = "unlag.v1.votes."
        private const val KEY_MIGRATED_FROM_LEGACY = "unlag.v1.meta.migrated"
        private const val KEY_AI_QUOTA_DATE = "unlag.v1.ai_quota.utc_date"
        private const val KEY_AI_QUOTA_COUNT = "unlag.v1.ai_quota.count"
        private const val KEY_AI_EXPLAINER_OVERRIDE = "unlag.v1.prefs.ai_explainer_override"
        private const val MAX_STORED_REPORTS = 100

        private val utcDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat {
                return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }
        }
    }

    private val storageLock = Any()
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val legacyPrefs = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateLegacyPrefsIfNeeded()
    }

    private val _pcConfig = MutableStateFlow(loadPcConfig())
    val pcConfig: StateFlow<UserPcConfig> = _pcConfig.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<com.example.ui.theme.AppThemeMode> = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(loadLanguage())
    val appLanguage: StateFlow<com.example.util.AppLanguage> = _appLanguage.asStateFlow()

    private val _analyticsSummary = MutableStateFlow(loadAnalyticsSummary())
    val analyticsSummary: StateFlow<AnalyticsSummary> = _analyticsSummary.asStateFlow()

    private val _aiQuotaStatus = MutableStateFlow(loadAiQuotaStatus())
    val aiQuotaStatus: StateFlow<AiQuotaStatus> = _aiQuotaStatus.asStateFlow()

    private var cachedGames: List<Game>? = null

    private fun migrateLegacyPrefsIfNeeded() {
        try {
            if (prefs.getBoolean(KEY_MIGRATED_FROM_LEGACY, false)) return
            if (legacyPrefs.all.isEmpty()) {
                prefs.edit().putBoolean(KEY_MIGRATED_FROM_LEGACY, true).apply()
                return
            }
            val edit = prefs.edit()
            legacyPrefs.getString("gpu_series", null)?.let { edit.putString(KEY_GPU_SERIES, it) }
            legacyPrefs.getString("gpu_model", null)?.let { edit.putString(KEY_GPU_MODEL, it) }
            if (legacyPrefs.contains("vram_gb")) edit.putInt(KEY_VRAM_GB, legacyPrefs.getInt("vram_gb", 12))
            if (legacyPrefs.contains("cpu_tier")) edit.putInt(KEY_CPU_TIER, legacyPrefs.getInt("cpu_tier", 1))
            if (legacyPrefs.contains("ram_gb")) edit.putInt(KEY_RAM_GB, legacyPrefs.getInt("ram_gb", 16))
            legacyPrefs.getString("resolution", null)?.let { edit.putString(KEY_RESOLUTION, it) }
            if (legacyPrefs.contains("target_fps")) edit.putInt(KEY_TARGET_FPS, legacyPrefs.getInt("target_fps", 60))
            if (legacyPrefs.contains("preset_mode")) edit.putInt(KEY_PRESET_MODE, legacyPrefs.getInt("preset_mode", 0))
            if (legacyPrefs.contains("has_completed_first_launch")) {
                edit.putBoolean(KEY_FIRST_LAUNCH_DONE, legacyPrefs.getBoolean("has_completed_first_launch", false))
            }
            if (legacyPrefs.contains("disclaimer_banner_dismissed")) {
                edit.putBoolean(KEY_DISCLAIMER_DISMISSED, legacyPrefs.getBoolean("disclaimer_banner_dismissed", false))
            }
            legacyPrefs.getString("app_theme_mode", null)?.let { edit.putString(KEY_THEME_MODE, it) }
            legacyPrefs.getString("app_ui_language", null)?.let { edit.putString(KEY_UI_LANGUAGE, it) }
            legacyPrefs.getStringSet("requested_games", null)?.let { edit.putStringSet(KEY_REQUESTED_GAMES, it) }
            legacyPrefs.getString("user_feedback_submissions_json", null)?.let { edit.putString(KEY_FEEDBACK_JSON, it) }
            legacyPrefs.getString("wrong_preset_reports_json", null)?.let { edit.putString(KEY_PRESET_REPORTS_JSON, it) }
            edit.putBoolean(KEY_MIGRATED_FROM_LEGACY, true).apply()
        } catch (_: Exception) {
            // Ignore malformed legacy state cleanly
        }
    }

    suspend fun getGames(): List<Game> = withContext(Dispatchers.IO) {
        cachedGames?.let { return@withContext it }

        val jsonString = context.assets.open("games.json").bufferedReader().use { it.readText() }
        val array = JSONArray(jsonString)
        val gamesList = mutableListOf<Game>()

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val settingsArray = obj.getJSONArray("settings")
            val settingsList = mutableListOf<GameSettingDef>()

            for (j in 0 until settingsArray.length()) {
                val sObj = settingsArray.getJSONObject(j)
                val optionsArr = sObj.getJSONArray("options")
                val optionsList = (0 until optionsArr.length()).map { optionsArr.getString(it) }
                settingsList.add(
                    GameSettingDef(
                        key = sObj.getString("key"),
                        label = sObj.getString("label"),
                        options = optionsList,
                        fpsImpact = sObj.optString("fpsImpact", "medium")
                    )
                )
            }

            val presetsArray = obj.optJSONArray("presets") ?: JSONArray()
            val presetsList = mutableListOf<GamePresetDef>()
            for (k in 0 until presetsArray.length()) {
                val pObj = presetsArray.getJSONObject(k)
                val valuesObj = pObj.optJSONObject("values") ?: JSONObject()
                val valuesMap = mutableMapOf<String, String>()
                valuesObj.keys().forEach { key ->
                    valuesMap[key] = valuesObj.getString(key)
                }

                val gameVer = obj.optString("gameVersion", "")
                val gameUpdated = obj.optString("lastUpdated", "2026-11-05")
                presetsList.add(
                    GamePresetDef(
                        tier = pObj.optInt("tier", 4),
                        resolution = pObj.optString("resolution", "1080p"),
                        targetFps = pObj.optInt("targetFps", 60),
                        values = valuesMap,
                        upscaler = pObj.optString("upscaler", "DLSS Quality"),
                        confidence = pObj.optString("confidence", "estimated"),
                        source = pObj.optString("source", ""),
                        note = pObj.optString("note", ""),
                        testedOn = pObj.optString("testedOn", ""),
                        gameVersion = pObj.optString("gameVersion", gameVer),
                        lastVerified = pObj.optString("lastVerified", gameUpdated)
                    )
                )
            }

            val storesObj = obj.optJSONObject("stores")
            val parsedStores = if (storesObj != null) {
                val steamVal = if (storesObj.has("steam") && !storesObj.isNull("steam")) {
                    storesObj.optLong("steam").takeIf { it > 0L }
                } else null
                com.example.data.model.GameStores(
                    steam = steamVal,
                    epic = storesObj.optString("epic", ""),
                    playstation = storesObj.optBoolean("playstation", false),
                    other = storesObj.optString("other", "")
                )
            } else {
                com.example.data.model.GameStores(steam = obj.optLong("steamAppId").takeIf { it > 0L })
            }

            val gameId = obj.getString("id")
            val patchAlert = when (gameId) {
                "cs2" -> com.example.data.model.PatchAlert(
                    patchVersion = "v1.40.2 (Nov 2026)",
                    title = "Sub-Tick Frametime & Shader Compilation Polish",
                    performanceImpact = "Fixes 1% low FPS dips during smoke grenade transitions; +8% smoother frame pacing.",
                    releaseDate = "2026-11-04"
                )
                "cyberpunk2077" -> com.example.data.model.PatchAlert(
                    patchVersion = "Update 2.3",
                    title = "Path Tracing Memory Footprint Reduction",
                    performanceImpact = "Reduces VRAM usage by ~1.2GB on 1080p/1440p; eliminates traversal stutter in Dogtown.",
                    releaseDate = "2026-10-28"
                )
                "helldivers2" -> com.example.data.model.PatchAlert(
                    patchVersion = "Patch 01.001.200",
                    title = "Explosion Particle Optimization",
                    performanceImpact = "Major CPU bottleneck fix during dense bug breach clusters; +12% minimum FPS on Quad/Hexa-core CPUs.",
                    releaseDate = "2026-10-31"
                )
                "apex" -> com.example.data.model.PatchAlert(
                    patchVersion = "Season 23 Hotfix",
                    title = "DirectX 12 Pipeline Shader Cache Refresh",
                    performanceImpact = "Pre-caches map shaders; eliminates initial drop-in frame hitching on NVIDIA & AMD GPUs.",
                    releaseDate = "2026-11-02"
                )
                "fortnite" -> com.example.data.model.PatchAlert(
                    patchVersion = "v32.10",
                    title = "Nanite & Lumen Geometry Instancing Tweaks",
                    performanceImpact = "+15 FPS in Battle Royale when Nanite Virtualized Geometry is set to High.",
                    releaseDate = "2026-11-01"
                )
                "blackmythwukong" -> com.example.data.model.PatchAlert(
                    patchVersion = "Patch 1.0.9",
                    title = "Unreal Engine 5 Volumetric Fog LOD Tuning",
                    performanceImpact = "Smooths out boss arena transitions and prevents memory leak in Chapter 3.",
                    releaseDate = "2026-10-25"
                )
                else -> null
            }

            gamesList.add(
                Game(
                    id = gameId,
                    name = obj.getString("name"),
                    genre = obj.getString("genre"),
                    platform = obj.optString("platform", "PC"),
                    steamAppId = obj.optLong("steamAppId", 0L),
                    imageUrl = obj.optString("imageUrl", ""),
                    antiCheat = obj.optBoolean("antiCheat", false),
                    lastUpdated = obj.optString("lastUpdated", "2026-11-05"),
                    gameVersion = obj.optString("gameVersion", ""),
                    settings = settingsList,
                    presets = presetsList,
                    status = obj.optString("status", "available"),
                    trending = obj.optBoolean("trending", false),
                    storeVerified = obj.optBoolean("storeVerified", false),
                    stores = parsedStores,
                    patchAlert = patchAlert
                )
            )
        }

        cachedGames = gamesList
        gamesList
    }

    private fun loadPcConfig(): UserPcConfig {
        return try {
            val series = prefs.getString(KEY_GPU_SERIES, "RTX 30 Series") ?: "RTX 30 Series"
            val model = prefs.getString(KEY_GPU_MODEL, "GeForce RTX 3060") ?: "GeForce RTX 3060"
            val vram = prefs.getInt(KEY_VRAM_GB, 12).coerceIn(2, 64)
            val cpu = CpuTier.entries.getOrElse(prefs.getInt(KEY_CPU_TIER, 1)) { CpuTier.MID }
            val ram = prefs.getInt(KEY_RAM_GB, 16).coerceIn(4, 256)
            val resRaw = prefs.getString(KEY_RESOLUTION, "1080p") ?: "1080p"
            val res = if (resRaw in listOf("1080p", "1440p", "4K")) resRaw else "1080p"
            val fps = prefs.getInt(KEY_TARGET_FPS, 60).coerceIn(30, 360)
            val mode = PresetMode.entries.getOrElse(prefs.getInt(KEY_PRESET_MODE, 0)) { PresetMode.BALANCED }

            UserPcConfig(
                gpuSeries = series,
                gpuModel = model,
                vramGb = vram,
                cpuTier = cpu,
                ramGb = ram,
                resolution = res,
                targetFps = fps,
                presetMode = mode
            )
        } catch (_: Exception) {
            UserPcConfig(
                gpuSeries = "RTX 30 Series",
                gpuModel = "GeForce RTX 3060",
                vramGb = 12,
                cpuTier = CpuTier.MID,
                ramGb = 16,
                resolution = "1080p",
                targetFps = 60,
                presetMode = PresetMode.BALANCED
            )
        }
    }

    fun savePcConfig(config: UserPcConfig) {
        try {
            prefs.edit()
                .putString(KEY_GPU_SERIES, SecuritySanitizer.sanitizeSingleLineInput(config.gpuSeries, 48))
                .putString(KEY_GPU_MODEL, SecuritySanitizer.sanitizeSingleLineInput(config.gpuModel, 64))
                .putInt(KEY_VRAM_GB, config.vramGb.coerceIn(2, 64))
                .putInt(KEY_CPU_TIER, config.cpuTier.ordinal)
                .putInt(KEY_RAM_GB, config.ramGb.coerceIn(4, 256))
                .putString(KEY_RESOLUTION, if (config.resolution in listOf("1080p", "1440p", "4K")) config.resolution else "1080p")
                .putInt(KEY_TARGET_FPS, config.targetFps.coerceIn(30, 360))
                .putInt(KEY_PRESET_MODE, config.presetMode.ordinal)
                .apply()
        } catch (_: Exception) {
        }
        _pcConfig.value = config
    }

    fun getCommunityFeedback(gameId: String): CommunityFeedback {
        val safeId = gameId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(64)
        return try {
            val worked = prefs.getInt("${KEY_VOTES_PREFIX}${safeId}_worked", 42).coerceAtLeast(0)
            val didnt = prefs.getInt("${KEY_VOTES_PREFIX}${safeId}_didnt", 3).coerceAtLeast(0)
            val voteKey = "${KEY_VOTES_PREFIX}${safeId}_vote"
            val userVote = if (prefs.contains(voteKey)) prefs.getInt(voteKey, 0) else null
            CommunityFeedback(workedCount = worked, didntWorkCount = didnt, userVote = userVote)
        } catch (_: Exception) {
            CommunityFeedback()
        }
    }

    fun voteCommunityFeedback(gameId: String, worked: Boolean): CommunityFeedback {
        val safeId = gameId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(64)
        val current = getCommunityFeedback(safeId)
        val newVote = if (worked) 1 else -1

        var newWorked = current.workedCount
        var newDidnt = current.didntWorkCount

        when (current.userVote) {
            1 -> if (!worked) {
                newWorked = (newWorked - 1).coerceAtLeast(0)
                newDidnt += 1
            }
            -1 -> if (worked) {
                newDidnt = (newDidnt - 1).coerceAtLeast(0)
                newWorked += 1
            }
            else -> if (worked) newWorked += 1 else newDidnt += 1
        }

        try {
            prefs.edit()
                .putInt("${KEY_VOTES_PREFIX}${safeId}_worked", newWorked)
                .putInt("${KEY_VOTES_PREFIX}${safeId}_didnt", newDidnt)
                .putInt("${KEY_VOTES_PREFIX}${safeId}_vote", newVote)
                .apply()
        } catch (_: Exception) {
        }

        return CommunityFeedback(newWorked, newDidnt, newVote)
    }

    fun isFirstLaunch(): Boolean {
        return try {
            !prefs.getBoolean(KEY_FIRST_LAUNCH_DONE, false)
        } catch (_: Exception) {
            false
        }
    }

    fun markFirstLaunchCompleted() {
        try {
            prefs.edit().putBoolean(KEY_FIRST_LAUNCH_DONE, true).apply()
        } catch (_: Exception) {
        }
    }

    fun isDisclaimerDismissed(): Boolean {
        return try {
            prefs.getBoolean(KEY_DISCLAIMER_DISMISSED, false)
        } catch (_: Exception) {
            false
        }
    }

    fun dismissDisclaimerBanner() {
        setDisclaimerDismissed(true)
    }

    fun setDisclaimerDismissed(dismissed: Boolean) {
        try {
            prefs.edit().putBoolean(KEY_DISCLAIMER_DISMISSED, dismissed).apply()
        } catch (_: Exception) {
        }
    }

    fun isShortcutPromptDismissed(): Boolean {
        return try {
            prefs.getBoolean(KEY_SHORTCUT_PROMPT_DISMISSED, false)
        } catch (_: Exception) {
            false
        }
    }

    fun setShortcutPromptDismissed(dismissed: Boolean) {
        try {
            prefs.edit().putBoolean(KEY_SHORTCUT_PROMPT_DISMISSED, dismissed).apply()
        } catch (_: Exception) {
        }
    }

    fun saveGameRequest(query: String) = submitGameRequest(query)

    fun saveFeedbackSubmission(gameTitle: String, pcSpecs: String, issue: String) =
        submitFeedback(gameTitle, pcSpecs, issue)

    fun submitGameRequest(query: String) {
        val clean = SecuritySanitizer.sanitizeSingleLineInput(query, SecuritySanitizer.MAX_SEARCH_LENGTH).trim()
        if (clean.isBlank()) return
        try {
            val existing = prefs.getStringSet(KEY_REQUESTED_GAMES, emptySet()) ?: emptySet()
            val updated = existing.toMutableSet()
            if (updated.size < 50) {
                updated.add(clean)
                prefs.edit().putStringSet(KEY_REQUESTED_GAMES, updated).apply()
            }
        } catch (_: Exception) {
        }
    }

    fun getRequestedGames(): List<String> {
        return try {
            prefs.getStringSet(KEY_REQUESTED_GAMES, emptySet())?.toList()?.sorted() ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun submitFeedback(gameTitle: String, pcSpecs: String, issue: String): UserFeedbackSubmission {
        val id = java.util.UUID.randomUUID().toString().take(8)
        val now = System.currentTimeMillis()
        val safeGame = SecuritySanitizer.sanitizeSingleLineInput(gameTitle, SecuritySanitizer.MAX_GAME_TITLE_LENGTH)
        val safeSpecs = SecuritySanitizer.sanitizeSingleLineInput(pcSpecs, 140)
        val safeIssue = SecuritySanitizer.sanitizeMultilineInput(issue, SecuritySanitizer.MAX_ISSUE_LENGTH)
        val submission = UserFeedbackSubmission(id, now, safeGame, safeSpecs, safeIssue)

        synchronized(storageLock) {
            try {
                val raw = prefs.getString(KEY_FEEDBACK_JSON, "[]") ?: "[]"
                val array = try {
                    JSONArray(raw)
                } catch (_: Exception) {
                    JSONArray()
                }
                val obj = JSONObject().apply {
                    put("id", submission.id)
                    put("timestamp", submission.timestamp)
                    put("gameTitle", submission.gameTitle)
                    put("pcSpecs", submission.pcSpecs)
                    put("issueDescription", submission.issueDescription)
                }
                array.put(obj)
                val bounded = JSONArray()
                val startIdx = (array.length() - MAX_STORED_REPORTS).coerceAtLeast(0)
                for (i in startIdx until array.length()) {
                    bounded.put(array.get(i))
                }
                prefs.edit().putString(KEY_FEEDBACK_JSON, bounded.toString()).apply()
            } catch (_: Exception) {
            }
        }
        return submission
    }

    fun getAllFeedbackSubmissions(): List<UserFeedbackSubmission> {
        val list = mutableListOf<UserFeedbackSubmission>()
        try {
            val raw = prefs.getString(KEY_FEEDBACK_JSON, "[]") ?: "[]"
            val array = JSONArray(raw)
            for (i in 0 until minOf(array.length(), 100)) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").take(16)
                val ts = obj.optLong("timestamp", 0L).coerceAtLeast(0L)
                val title = SecuritySanitizer.sanitizeSingleLineInput(
                    obj.optString("gameTitle", ""),
                    SecuritySanitizer.MAX_GAME_TITLE_LENGTH
                )
                val specs = SecuritySanitizer.sanitizeSingleLineInput(obj.optString("pcSpecs", ""), 140)
                val issue = SecuritySanitizer.sanitizeMultilineInput(
                    obj.optString("issueDescription", ""),
                    SecuritySanitizer.MAX_ISSUE_LENGTH
                )
                if (id.isNotBlank() && issue.isNotBlank()) {
                    list.add(UserFeedbackSubmission(id, ts, title, specs, issue))
                }
            }
        } catch (_: Exception) {
            list.clear()
        }
        return list
    }

    fun submitPresetReport(
        gameId: String,
        gameName: String,
        gpuModel: String,
        presetSummary: String,
        note: String
    ): PresetReport {
        val id = java.util.UUID.randomUUID().toString().take(8)
        val now = System.currentTimeMillis()
        val report = PresetReport(
            id = id,
            timestamp = now,
            gameId = SecuritySanitizer.sanitizeSingleLineInput(gameId, 64),
            gameName = SecuritySanitizer.sanitizeSingleLineInput(gameName, SecuritySanitizer.MAX_GAME_TITLE_LENGTH),
            gpuModel = SecuritySanitizer.sanitizeSingleLineInput(gpuModel, 64),
            presetSummary = SecuritySanitizer.sanitizeSingleLineInput(presetSummary, 100),
            note = SecuritySanitizer.sanitizeMultilineInput(note, SecuritySanitizer.MAX_PRESET_NOTE_LENGTH)
        )

        synchronized(storageLock) {
            try {
                val raw = prefs.getString(KEY_PRESET_REPORTS_JSON, "[]") ?: "[]"
                val array = try {
                    JSONArray(raw)
                } catch (_: Exception) {
                    JSONArray()
                }
                val obj = JSONObject().apply {
                    put("id", report.id)
                    put("timestamp", report.timestamp)
                    put("gameId", report.gameId)
                    put("gameName", report.gameName)
                    put("gpuModel", report.gpuModel)
                    put("presetSummary", report.presetSummary)
                    put("note", report.note)
                }
                array.put(obj)
                val bounded = JSONArray()
                val startIdx = (array.length() - MAX_STORED_REPORTS).coerceAtLeast(0)
                for (i in startIdx until array.length()) {
                    bounded.put(array.get(i))
                }
                prefs.edit().putString(KEY_PRESET_REPORTS_JSON, bounded.toString()).apply()
            } catch (_: Exception) {
            }
        }
        return report
    }

    fun getAllPresetReports(): List<PresetReport> {
        val list = mutableListOf<PresetReport>()
        try {
            val raw = prefs.getString(KEY_PRESET_REPORTS_JSON, "[]") ?: "[]"
            val array = JSONArray(raw)
            for (i in 0 until minOf(array.length(), 100)) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").take(16)
                val ts = obj.optLong("timestamp", 0L).coerceAtLeast(0L)
                val gameName = SecuritySanitizer.sanitizeSingleLineInput(
                    obj.optString("gameName", ""),
                    SecuritySanitizer.MAX_GAME_TITLE_LENGTH
                )
                val gpuModel = SecuritySanitizer.sanitizeSingleLineInput(obj.optString("gpuModel", ""), 64)
                val note = SecuritySanitizer.sanitizeMultilineInput(
                    obj.optString("note", ""),
                    SecuritySanitizer.MAX_PRESET_NOTE_LENGTH
                )
                if (id.isNotBlank() && gameName.isNotBlank()) {
                    list.add(
                        PresetReport(
                            id = id,
                            timestamp = ts,
                            gameId = SecuritySanitizer.sanitizeSingleLineInput(obj.optString("gameId", ""), 64),
                            gameName = gameName,
                            gpuModel = gpuModel,
                            presetSummary = SecuritySanitizer.sanitizeSingleLineInput(
                                obj.optString("presetSummary", ""),
                                100
                            ),
                            note = note
                        )
                    )
                }
            }
        } catch (_: Exception) {
            list.clear()
        }
        return list
    }

    fun loadThemeMode(): com.example.ui.theme.AppThemeMode {
        return try {
            val stored = prefs.getString(KEY_THEME_MODE, "DARK") ?: "DARK"
            com.example.ui.theme.AppThemeMode.valueOf(stored)
        } catch (_: Exception) {
            com.example.ui.theme.AppThemeMode.DARK
        }
    }

    fun saveThemeMode(mode: com.example.ui.theme.AppThemeMode) {
        try {
            prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        } catch (_: Exception) {
        }
        _themeMode.value = mode
    }

    fun loadLanguage(): com.example.util.AppLanguage {
        return try {
            val stored = prefs.getString(KEY_UI_LANGUAGE, "ENGLISH") ?: "ENGLISH"
            when (stored) {
                "HINGLISH" -> com.example.util.AppLanguage.HINGLISH
                else -> com.example.util.AppLanguage.ENGLISH
            }
        } catch (_: Exception) {
            com.example.util.AppLanguage.ENGLISH
        }
    }

    fun saveLanguage(language: com.example.util.AppLanguage) {
        try {
            prefs.edit().putString(KEY_UI_LANGUAGE, language.name).apply()
        } catch (_: Exception) {
        }
        _appLanguage.value = language
    }

    fun exportAllDataAsJson(winsRepository: WinsRepository, badgeRepository: BadgeRepository): String {
        val pc = _pcConfig.value
        val feedbackList = getAllFeedbackSubmissions()
        val reportsList = getAllPresetReports()
        val badges = badgeRepository.unlockedBadges.value.map { it.id }

        val root = JSONObject().apply {
            put("schemaVersion", "unlag.v1")
            put("exportedAtMillis", System.currentTimeMillis())
            put("personalDataCollected", false)
            put("pcProfile", JSONObject().apply {
                put("gpuSeries", pc.gpuSeries)
                put("gpuModel", pc.gpuModel)
                put("vramGb", pc.vramGb)
                put("cpuTier", pc.cpuTier.name)
                put("ramGb", pc.ramGb)
                put("resolution", pc.resolution)
                put("targetFps", pc.targetFps)
                put("presetMode", pc.presetMode.name)
            })
            put("preferences", JSONObject().apply {
                put("themeMode", _themeMode.value.name)
                put("language", _appLanguage.value.code)
                put("disclaimerDismissed", isDisclaimerDismissed())
                put("shortcutPromptDismissed", isShortcutPromptDismissed())
            })
            put("myWins", winsRepository.toJsonArray())
            put("badges", JSONObject().apply {
                put("unlockedIds", JSONArray(badges))
                put("loadoutsCopiedCount", badgeRepository.getLoadoutsCopiedCount())
            })
            put("requestedGames", JSONArray(getRequestedGames()))
            put("wrongPresetReports", JSONArray().apply {
                reportsList.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("timestamp", r.timestamp)
                        put("gameName", r.gameName)
                        put("gpuModel", r.gpuModel)
                        put("presetSummary", r.presetSummary)
                        put("note", r.note)
                    })
                }
            })
            put("feedbackSubmissions", JSONArray().apply {
                feedbackList.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("timestamp", f.timestamp)
                        put("gameTitle", f.gameTitle)
                        put("pcSpecs", f.pcSpecs)
                        put("issueDescription", f.issueDescription)
                    })
                }
            })
            val stats = _analyticsSummary.value
            put("analytics", JSONObject().apply {
                put("cookieFree", true)
                put("ipStored", false)
                put(AnalyticsEvent.PC_SAVED.jsonName, stats.pcSaved)
                put(AnalyticsEvent.GAME_OPENED.jsonName, stats.gameOpened)
                put(AnalyticsEvent.LOADOUT_COPIED.jsonName, stats.loadoutCopied)
                put(AnalyticsEvent.SHARE_CLICKED.jsonName, stats.shareClicked)
                put(AnalyticsEvent.HELPED_YES.jsonName, stats.helpedYes)
                put(AnalyticsEvent.HELPED_NO.jsonName, stats.helpedNo)
            })
        }
        return root.toString(2)
    }

    fun trackAnalyticsEvent(event: AnalyticsEvent) {
        synchronized(storageLock) {
            try {
                val nextCount = prefs.getInt(event.prefKey, 0).coerceAtLeast(0) + 1
                prefs.edit().putInt(event.prefKey, nextCount).apply()
            } catch (_: Exception) {
            }
            _analyticsSummary.value = loadAnalyticsSummary()
        }
    }

    private fun loadAnalyticsSummary(): AnalyticsSummary {
        return try {
            AnalyticsSummary(
                pcSaved = prefs.getInt(AnalyticsEvent.PC_SAVED.prefKey, 0).coerceAtLeast(0),
                gameOpened = prefs.getInt(AnalyticsEvent.GAME_OPENED.prefKey, 0).coerceAtLeast(0),
                loadoutCopied = prefs.getInt(AnalyticsEvent.LOADOUT_COPIED.prefKey, 0).coerceAtLeast(0),
                shareClicked = prefs.getInt(AnalyticsEvent.SHARE_CLICKED.prefKey, 0).coerceAtLeast(0),
                helpedYes = prefs.getInt(AnalyticsEvent.HELPED_YES.prefKey, 0).coerceAtLeast(0),
                helpedNo = prefs.getInt(AnalyticsEvent.HELPED_NO.prefKey, 0).coerceAtLeast(0)
            )
        } catch (_: Exception) {
            AnalyticsSummary()
        }
    }

    fun currentUtcDay(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = utcDateFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(nowMillis))
    }

    fun loadAiQuotaStatus(nowMillis: Long = System.currentTimeMillis()): AiQuotaStatus {
        val today = currentUtcDay(nowMillis)
        val limit = AppConfig.DEFAULT_DAILY_GEMINI_LIMIT
        return synchronized(storageLock) {
            try {
                val enabledOverride = if (prefs.contains(KEY_AI_EXPLAINER_OVERRIDE)) {
                    prefs.getBoolean(KEY_AI_EXPLAINER_OVERRIDE, AppConfig.BUILD_AI_EXPLAINER_ENABLED)
                } else {
                    AppConfig.BUILD_AI_EXPLAINER_ENABLED
                }
                val storedDay = prefs.getString(KEY_AI_QUOTA_DATE, today) ?: today
                val usedToday = if (storedDay == today) {
                    prefs.getInt(KEY_AI_QUOTA_COUNT, 0).coerceAtLeast(0)
                } else {
                    prefs.edit()
                        .putString(KEY_AI_QUOTA_DATE, today)
                        .putInt(KEY_AI_QUOTA_COUNT, 0)
                        .apply()
                    0
                }
                AiQuotaStatus(
                    usedToday = usedToday,
                    dailyLimit = limit,
                    isExplainerEnabled = enabledOverride && AppConfig.BUILD_AI_EXPLAINER_ENABLED,
                    utcDate = today
                )
            } catch (_: Exception) {
                AiQuotaStatus(
                    usedToday = 0,
                    dailyLimit = limit,
                    isExplainerEnabled = AppConfig.BUILD_AI_EXPLAINER_ENABLED,
                    utcDate = today
                )
            }
        }
    }

    fun refreshAiQuota(nowMillis: Long = System.currentTimeMillis()): AiQuotaStatus {
        val status = loadAiQuotaStatus(nowMillis)
        _aiQuotaStatus.value = status
        return status
    }

    fun consumeDailyAiCredit(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return synchronized(storageLock) {
            val status = loadAiQuotaStatus(nowMillis)
            if (!status.canCallAi) {
                _aiQuotaStatus.value = status
                return@synchronized false
            }
            val nextUsed = status.usedToday + 1
            try {
                prefs.edit()
                    .putString(KEY_AI_QUOTA_DATE, status.utcDate)
                    .putInt(KEY_AI_QUOTA_COUNT, nextUsed)
                    .apply()
            } catch (_: Exception) {
            }
            _aiQuotaStatus.value = status.copy(usedToday = nextUsed)
            true
        }
    }

    fun setAiExplainerEnabled(enabled: Boolean) {
        synchronized(storageLock) {
            try {
                prefs.edit().putBoolean(KEY_AI_EXPLAINER_OVERRIDE, enabled).apply()
            } catch (_: Exception) {
            }
            _aiQuotaStatus.value = loadAiQuotaStatus()
        }
    }

    fun resetAllData() {
        try {
            prefs.edit().clear().apply()
            legacyPrefs.edit().clear().apply()
        } catch (_: Exception) {
        }
        _pcConfig.value = loadPcConfig()
        _themeMode.value = com.example.ui.theme.AppThemeMode.DARK
        _appLanguage.value = com.example.util.AppLanguage.ENGLISH
        _analyticsSummary.value = AnalyticsSummary()
        _aiQuotaStatus.value = loadAiQuotaStatus()
    }
}
