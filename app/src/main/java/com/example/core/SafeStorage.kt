package com.example.core

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single centralized storage gateway used across the entire app.
 *
 * Guarantees:
 * - Namespaced, versioned keys (`unlag.v2.<domain>.<key>`)
 * - try/catch safety on every read, write, parse, remove, and clear
 * - Strict JSON object/array validation with safe recovery on corrupt payloads
 * - Idempotent schema migration pipeline (v0 legacy -> v1 -> v2)
 * - No other feature/repository code touches SharedPreferences directly
 */
class SafeStorage(
    private val context: Context,
    private val storeName: String = DEFAULT_STORE_NAME,
    private val keyNamespace: String = DEFAULT_NAMESPACE,
    private val runMigrations: Boolean = true
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
        const val DEFAULT_STORE_NAME = "unlag.v2.storage"
        const val DEFAULT_NAMESPACE = "unlag.v2"

        private const val SCHEMA_VERSION_KEY = "unlag.meta.schema_version"

        // Legacy v0 / v1 SharedPreferences file names migrated once into unified v2 storage
        const val LEGACY_V0_PREFS = "fps_fixer_prefs"
        const val LEGACY_V0_WINS = "unlag_wins_prefs"
        const val LEGACY_V0_BADGES = "unlag_badges_prefs"

        const val LEGACY_V1_PREFS = "unlag.v1.prefs"
        const val LEGACY_V1_WINS = "unlag.v1.wins"
        const val LEGACY_V1_BADGES = "unlag.v1.badges"

        @Volatile
        private var sharedInstance: SafeStorage? = null
        private val globalLock = Any()

        fun getInstance(context: Context): SafeStorage {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: SafeStorage(context.applicationContext).also {
                    sharedInstance = it
                }
            }
        }
    }

    private val lock: Any get() = globalLock
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        storeName,
        Context.MODE_PRIVATE
    )

    init {
        if (runMigrations) {
            migrateIfNeeded()
        }
    }

    fun namespacedKey(domain: String, key: String): String {
        val cleanDomain = domain.lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "general" }
        val cleanKey = key.filter { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' }.ifBlank { "value" }
        return "$keyNamespace.$cleanDomain.$cleanKey"
    }

    fun getSchemaVersion(): Int = synchronized(lock) {
        try {
            prefs.getInt(SCHEMA_VERSION_KEY, 0)
        } catch (_: Exception) {
            0
        }
    }

    fun contains(domain: String, key: String): Boolean = synchronized(lock) {
        try {
            prefs.contains(namespacedKey(domain, key))
        } catch (_: Exception) {
            false
        }
    }

    fun getString(domain: String, key: String, defaultValue: String = ""): String = synchronized(lock) {
        try {
            prefs.getString(namespacedKey(domain, key), defaultValue) ?: defaultValue
        } catch (_: Exception) {
            defaultValue
        }
    }

    fun putString(domain: String, key: String, value: String): Boolean = synchronized(lock) {
        try {
            prefs.edit().putString(namespacedKey(domain, key), value).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getInt(domain: String, key: String, defaultValue: Int = 0): Int = synchronized(lock) {
        try {
            prefs.getInt(namespacedKey(domain, key), defaultValue)
        } catch (_: Exception) {
            defaultValue
        }
    }

    fun putInt(domain: String, key: String, value: Int): Boolean = synchronized(lock) {
        try {
            prefs.edit().putInt(namespacedKey(domain, key), value).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getBoolean(domain: String, key: String, defaultValue: Boolean = false): Boolean = synchronized(lock) {
        try {
            prefs.getBoolean(namespacedKey(domain, key), defaultValue)
        } catch (_: Exception) {
            defaultValue
        }
    }

    fun putBoolean(domain: String, key: String, value: Boolean): Boolean = synchronized(lock) {
        try {
            prefs.edit().putBoolean(namespacedKey(domain, key), value).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getStringSet(domain: String, key: String, defaultValue: Set<String> = emptySet()): Set<String> = synchronized(lock) {
        try {
            prefs.getStringSet(namespacedKey(domain, key), defaultValue)?.toSet() ?: defaultValue
        } catch (_: Exception) {
            defaultValue
        }
    }

    fun putStringSet(domain: String, key: String, value: Set<String>): Boolean = synchronized(lock) {
        try {
            prefs.edit().putStringSet(namespacedKey(domain, key), value.toSet()).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Reads and validates a JSONArray. If the stored payload is missing, truncated, or corrupt,
     * repairs the key back to an empty JSON array and returns an empty JSONArray safely.
     */
    fun getValidatedJsonArray(
        domain: String,
        key: String,
        itemValidator: (JSONObject) -> Boolean = { true }
    ): JSONArray = synchronized(lock) {
        val fullKey = namespacedKey(domain, key)
        try {
            val raw = prefs.getString(fullKey, null) ?: return@synchronized JSONArray()
            val parsed = JSONArray(raw)
            val valid = JSONArray()
            for (i in 0 until parsed.length()) {
                val obj = parsed.optJSONObject(i) ?: continue
                if (itemValidator(obj)) {
                    valid.put(obj)
                }
            }
            valid
        } catch (_: Exception) {
            // Corrupt JSON recovered safely to empty array
            try {
                prefs.edit().putString(fullKey, "[]").apply()
            } catch (_: Exception) {
            }
            JSONArray()
        }
    }

    fun putJsonArray(domain: String, key: String, array: JSONArray): Boolean = synchronized(lock) {
        try {
            prefs.edit().putString(namespacedKey(domain, key), array.toString()).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Reads and validates a JSONObject. Returns null cleanly if missing or corrupt.
     */
    fun getValidatedJsonObject(
        domain: String,
        key: String,
        validator: (JSONObject) -> Boolean = { true }
    ): JSONObject? = synchronized(lock) {
        val fullKey = namespacedKey(domain, key)
        try {
            val raw = prefs.getString(fullKey, null) ?: return@synchronized null
            val obj = JSONObject(raw)
            if (validator(obj)) obj else null
        } catch (_: Exception) {
            try {
                prefs.edit().remove(fullKey).apply()
            } catch (_: Exception) {
            }
            null
        }
    }

    fun putJsonObject(domain: String, key: String, obj: JSONObject): Boolean = synchronized(lock) {
        try {
            prefs.edit().putString(namespacedKey(domain, key), obj.toString()).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun remove(domain: String, key: String): Boolean = synchronized(lock) {
        try {
            prefs.edit().remove(namespacedKey(domain, key)).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clearDomain(domain: String): Boolean = synchronized(lock) {
        try {
            val prefix = namespacedKey(domain, "")
            val edit = prefs.edit()
            prefs.all.keys.filter { it.startsWith(prefix) }.forEach { edit.remove(it) }
            edit.apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clearAll(includeLegacyStores: Boolean = false): Boolean = synchronized(lock) {
        try {
            prefs.edit().clear().putInt(SCHEMA_VERSION_KEY, CURRENT_SCHEMA_VERSION).apply()
            if (includeLegacyStores) {
                listOf(
                    LEGACY_V0_PREFS, LEGACY_V0_WINS, LEGACY_V0_BADGES,
                    LEGACY_V1_PREFS, LEGACY_V1_WINS, LEGACY_V1_BADGES
                ).forEach { legacyName ->
                    try {
                        context.applicationContext
                            .getSharedPreferences(legacyName, Context.MODE_PRIVATE)
                            .edit()
                            .clear()
                            .apply()
                    } catch (_: Exception) {
                    }
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Runs idempotent migration from legacy v0 / v1 stores into v2 unified storage.
     * Also supports custom source store names so #selftest can verify migration in isolation.
     */
    fun migrateIfNeeded(
        v0PrefsName: String = LEGACY_V0_PREFS,
        v0WinsName: String = LEGACY_V0_WINS,
        v0BadgesName: String = LEGACY_V0_BADGES,
        v1PrefsName: String = LEGACY_V1_PREFS,
        v1WinsName: String = LEGACY_V1_WINS,
        v1BadgesName: String = LEGACY_V1_BADGES
    ): Boolean = synchronized(lock) {
        val currentVersion = getSchemaVersion()
        if (currentVersion >= CURRENT_SCHEMA_VERSION) return@synchronized true

        return@synchronized try {
            val edit = prefs.edit()
            val v0Prefs = context.applicationContext.getSharedPreferences(v0PrefsName, Context.MODE_PRIVATE)
            val v0Wins = context.applicationContext.getSharedPreferences(v0WinsName, Context.MODE_PRIVATE)
            val v0Badges = context.applicationContext.getSharedPreferences(v0BadgesName, Context.MODE_PRIVATE)

            val v1Prefs = context.applicationContext.getSharedPreferences(v1PrefsName, Context.MODE_PRIVATE)
            val v1Wins = context.applicationContext.getSharedPreferences(v1WinsName, Context.MODE_PRIVATE)
            val v1Badges = context.applicationContext.getSharedPreferences(v1BadgesName, Context.MODE_PRIVATE)

            // Step 1: Migrate v0 -> v2 if not overridden by v1
            fun copyStr(src: SharedPreferences, srcKey: String, domain: String, dstKey: String) {
                try {
                    if (src.contains(srcKey)) {
                        src.getString(srcKey, null)?.let { edit.putString(namespacedKey(domain, dstKey), it) }
                    }
                } catch (_: Exception) {
                }
            }

            fun copyInt(src: SharedPreferences, srcKey: String, domain: String, dstKey: String) {
                try {
                    if (src.contains(srcKey)) {
                        edit.putInt(namespacedKey(domain, dstKey), src.getInt(srcKey, 0))
                    }
                } catch (_: Exception) {
                }
            }

            fun copyBool(src: SharedPreferences, srcKey: String, domain: String, dstKey: String) {
                try {
                    if (src.contains(srcKey)) {
                        edit.putBoolean(namespacedKey(domain, dstKey), src.getBoolean(srcKey, false))
                    }
                } catch (_: Exception) {
                }
            }

            fun copyStringSet(src: SharedPreferences, srcKey: String, domain: String, dstKey: String) {
                try {
                    if (src.contains(srcKey)) {
                        src.getStringSet(srcKey, null)?.let {
                            edit.putStringSet(namespacedKey(domain, dstKey), it.toSet())
                        }
                    }
                } catch (_: Exception) {
                }
            }

            fun copyValidatedJsonArray(src: SharedPreferences, srcKey: String, domain: String, dstKey: String) {
                try {
                    if (src.contains(srcKey)) {
                        val raw = src.getString(srcKey, null) ?: return
                        val parsed = JSONArray(raw) // Validates JSON before copying
                        edit.putString(namespacedKey(domain, dstKey), parsed.toString())
                    }
                } catch (_: Exception) {
                    // Drop corrupt legacy JSON cleanly into empty array
                    edit.putString(namespacedKey(domain, dstKey), "[]")
                }
            }

            if (currentVersion < 1) {
                copyStr(v0Prefs, "gpu_series", "pc_config", "gpu_series")
                copyStr(v0Prefs, "gpu_model", "pc_config", "gpu_model")
                copyInt(v0Prefs, "vram_gb", "pc_config", "vram_gb")
                copyInt(v0Prefs, "cpu_tier", "pc_config", "cpu_tier")
                copyInt(v0Prefs, "ram_gb", "pc_config", "ram_gb")
                copyStr(v0Prefs, "resolution", "pc_config", "resolution")
                copyInt(v0Prefs, "target_fps", "pc_config", "target_fps")
                copyInt(v0Prefs, "preset_mode", "pc_config", "preset_mode")
                copyBool(v0Prefs, "has_completed_first_launch", "prefs", "first_launch_done")
                copyBool(v0Prefs, "disclaimer_banner_dismissed", "prefs", "disclaimer_dismissed")
                copyStr(v0Prefs, "app_theme_mode", "prefs", "theme_mode")
                copyStr(v0Prefs, "app_ui_language", "prefs", "ui_language")
                copyStringSet(v0Prefs, "requested_games", "reports", "requested_games")
                copyValidatedJsonArray(v0Prefs, "user_feedback_submissions_json", "reports", "feedback_json")
                copyValidatedJsonArray(v0Prefs, "wrong_preset_reports_json", "reports", "wrong_preset_json")
                copyValidatedJsonArray(v0Wins, "user_wins_records", "wins", "records")
                copyStringSet(v0Badges, "unlocked_badge_ids", "badges", "unlocked_ids")
                copyInt(v0Badges, "loadouts_copied_count", "badges", "loadouts_copied")
            }

            // Step 2: Migrate v1 -> v2 (supersedes v0 if both exist)
            if (currentVersion < 2) {
                copyStr(v1Prefs, "unlag.v1.pc_config.gpu_series", "pc_config", "gpu_series")
                copyStr(v1Prefs, "unlag.v1.pc_config.gpu_model", "pc_config", "gpu_model")
                copyInt(v1Prefs, "unlag.v1.pc_config.vram_gb", "pc_config", "vram_gb")
                copyInt(v1Prefs, "unlag.v1.pc_config.cpu_tier", "pc_config", "cpu_tier")
                copyInt(v1Prefs, "unlag.v1.pc_config.ram_gb", "pc_config", "ram_gb")
                copyStr(v1Prefs, "unlag.v1.pc_config.resolution", "pc_config", "resolution")
                copyInt(v1Prefs, "unlag.v1.pc_config.target_fps", "pc_config", "target_fps")
                copyInt(v1Prefs, "unlag.v1.pc_config.preset_mode", "pc_config", "preset_mode")

                copyBool(v1Prefs, "unlag.v1.prefs.first_launch_done", "prefs", "first_launch_done")
                copyBool(v1Prefs, "unlag.v1.prefs.disclaimer_dismissed", "prefs", "disclaimer_dismissed")
                copyBool(v1Prefs, "unlag.v1.prefs.shortcut_prompt_dismissed", "prefs", "shortcut_prompt_dismissed")
                copyStr(v1Prefs, "unlag.v1.prefs.theme_mode", "prefs", "theme_mode")
                copyStr(v1Prefs, "unlag.v1.prefs.ui_language", "prefs", "ui_language")
                copyBool(v1Prefs, "unlag.v1.prefs.ai_explainer_override", "prefs", "ai_explainer_override")

                copyStringSet(v1Prefs, "unlag.v1.reports.requested_games", "reports", "requested_games")
                copyValidatedJsonArray(v1Prefs, "unlag.v1.reports.feedback_json", "reports", "feedback_json")
                copyValidatedJsonArray(v1Prefs, "unlag.v1.reports.wrong_preset_json", "reports", "wrong_preset_json")

                copyStr(v1Prefs, "unlag.v1.ai_quota.utc_date", "ai_quota", "utc_date")
                copyInt(v1Prefs, "unlag.v1.ai_quota.count", "ai_quota", "count")

                listOf(
                    "pc_saved", "game_opened", "loadout_copied",
                    "share_clicked", "helped_yes", "helped_no"
                ).forEach { metric ->
                    copyInt(v1Prefs, "unlag.v1.analytics.$metric", "analytics", metric)
                }

                // Copy any v1 game vote entries
                try {
                    v1Prefs.all.forEach { (k, v) ->
                        if (k.startsWith("unlag.v1.votes.") && v is Int) {
                            val suffix = k.removePrefix("unlag.v1.votes.")
                            edit.putInt(namespacedKey("votes", suffix), v)
                        }
                    }
                } catch (_: Exception) {
                }

                copyValidatedJsonArray(v1Wins, "unlag.v1.wins.records", "wins", "records")
                copyStringSet(v1Badges, "unlag.v1.badges.unlocked_ids", "badges", "unlocked_ids")
                copyInt(v1Badges, "unlag.v1.badges.loadouts_copied", "badges", "loadouts_copied")
            }

            edit.putInt(SCHEMA_VERSION_KEY, CURRENT_SCHEMA_VERSION).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Used strictly by #selftest to inject raw corrupt payloads into an isolated scratch store.
     */
    internal fun writeRawUnvalidatedForSelfTest(domain: String, key: String, rawValue: String) {
        synchronized(lock) {
            try {
                prefs.edit().putString(namespacedKey(domain, key), rawValue).apply()
            } catch (_: Exception) {
            }
        }
    }
}
