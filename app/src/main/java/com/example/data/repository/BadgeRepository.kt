package com.example.data.repository

import android.content.Context
import com.example.core.SafeStorage
import com.example.data.model.Badge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BadgeRepository(
    context: Context,
    private val storage: SafeStorage = SafeStorage(context.applicationContext)
) {
    companion object {
        private const val DOMAIN = "badges"
        private const val KEY_UNLOCKED_IDS = "unlocked_ids"
        private const val KEY_LOADOUTS_COPIED = "loadouts_copied"
    }

    private val _unlockedBadges = MutableStateFlow(loadUnlockedBadges())
    val unlockedBadges: StateFlow<Set<Badge>> = _unlockedBadges.asStateFlow()

    private fun loadUnlockedBadges(): Set<Badge> {
        val saved = storage.getStringSet(DOMAIN, KEY_UNLOCKED_IDS, emptySet())
        return Badge.entries.filter { saved.contains(it.id) }.toSet()
    }

    fun getLoadoutsCopiedCount(): Int {
        return storage.getInt(DOMAIN, KEY_LOADOUTS_COPIED, 0).coerceAtLeast(0)
    }

    fun incrementLoadoutsCopied(): Int {
        val next = (getLoadoutsCopiedCount() + 1).coerceAtMost(100_000)
        storage.putInt(DOMAIN, KEY_LOADOUTS_COPIED, next)
        return next
    }

    fun unlockBadge(badge: Badge) {
        val current = _unlockedBadges.value.toMutableSet()
        if (current.add(badge)) {
            val ids = current.map { it.id }.toSet()
            storage.putStringSet(DOMAIN, KEY_UNLOCKED_IDS, ids)
            _unlockedBadges.value = current
        }
    }

    fun replaceFromCloud(badges: Set<Badge>, loadoutsCopiedCount: Int) {
        val ids = badges.map { it.id }.toSet()
        storage.putStringSet(DOMAIN, KEY_UNLOCKED_IDS, ids)
        storage.putInt(DOMAIN, KEY_LOADOUTS_COPIED, loadoutsCopiedCount.coerceIn(0, 100_000))
        _unlockedBadges.value = badges
    }

    fun clearAll() {
        storage.clearDomain(DOMAIN)
        _unlockedBadges.value = emptySet()
    }
}
