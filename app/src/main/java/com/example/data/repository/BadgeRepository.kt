package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.Badge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BadgeRepository(context: Context) {
    companion object {
        private const val PREFS_NAME = "unlag.v1.badges"
        private const val LEGACY_PREFS_NAME = "unlag_badges_prefs"
        private const val KEY_UNLOCKED_IDS = "unlag.v1.badges.unlocked_ids"
        private const val KEY_LOADOUTS_COPIED = "unlag.v1.badges.loadouts_copied"
        private const val LEGACY_KEY_UNLOCKED = "unlocked_badge_ids"
        private const val LEGACY_KEY_COPIED = "loadouts_copied_count"
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val legacyPrefs: SharedPreferences = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateLegacyIfNeeded()
    }

    private val _unlockedBadges = MutableStateFlow(loadUnlockedBadges())
    val unlockedBadges: StateFlow<Set<Badge>> = _unlockedBadges.asStateFlow()

    private fun migrateLegacyIfNeeded() {
        try {
            if (!prefs.contains(KEY_UNLOCKED_IDS) && legacyPrefs.contains(LEGACY_KEY_UNLOCKED)) {
                val legacyIds = legacyPrefs.getStringSet(LEGACY_KEY_UNLOCKED, emptySet()) ?: emptySet()
                prefs.edit().putStringSet(KEY_UNLOCKED_IDS, legacyIds).apply()
            }
            if (!prefs.contains(KEY_LOADOUTS_COPIED) && legacyPrefs.contains(LEGACY_KEY_COPIED)) {
                val legacyCount = legacyPrefs.getInt(LEGACY_KEY_COPIED, 0).coerceAtLeast(0)
                prefs.edit().putInt(KEY_LOADOUTS_COPIED, legacyCount).apply()
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun loadUnlockedBadges(): Set<Badge> {
        return try {
            val saved = prefs.getStringSet(KEY_UNLOCKED_IDS, emptySet()) ?: emptySet()
            Badge.entries.filter { saved.contains(it.id) }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun getLoadoutsCopiedCount(): Int {
        return try {
            prefs.getInt(KEY_LOADOUTS_COPIED, 0).coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    fun incrementLoadoutsCopied(): Int {
        val next = (getLoadoutsCopiedCount() + 1).coerceAtMost(100_000)
        try {
            prefs.edit().putInt(KEY_LOADOUTS_COPIED, next).apply()
        } catch (_: Exception) {
        }
        return next
    }

    fun unlockBadge(badge: Badge) {
        val current = _unlockedBadges.value.toMutableSet()
        if (current.add(badge)) {
            try {
                val ids = current.map { it.id }.toSet()
                prefs.edit().putStringSet(KEY_UNLOCKED_IDS, ids).apply()
            } catch (_: Exception) {
            }
            _unlockedBadges.value = current
        }
    }

    fun clearAll() {
        try {
            prefs.edit().clear().apply()
            legacyPrefs.edit().clear().apply()
        } catch (_: Exception) {
        }
        _unlockedBadges.value = emptySet()
    }
}
