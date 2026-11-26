package com.example.util

import com.example.data.model.Game
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class GameAuditRow(
    val game: Game,
    val missingFields: List<String>,
    val missingImage: Boolean,
    val emptyStoreLinks: Boolean,
    val steamUrl: String?
) {
    val hasAnyIssue: Boolean
        get() = missingFields.isNotEmpty() || missingImage || emptyStoreLinks
}

object CatalogAuditHelper {
    private const val MILLIS_PER_DAY = 86_400_000L
    const val STALE_THRESHOLD_DAYS = 90L

    fun daysSinceVerified(dateStr: String, referenceMillis: Long = System.currentTimeMillis()): Long? {
        val trimmed = dateStr.trim()
        if (trimmed.isBlank()) return null
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = sdf.parse(trimmed) ?: return null
            (referenceMillis - parsed.time) / MILLIS_PER_DAY
        } catch (_: Exception) {
            null
        }
    }

    fun isOlderThan90Days(dateStr: String, referenceMillis: Long = System.currentTimeMillis()): Boolean {
        val days = daysSinceVerified(dateStr, referenceMillis) ?: return false
        return days > STALE_THRESHOLD_DAYS
    }

    fun auditCatalog(games: List<Game>): List<GameAuditRow> {
        return games.map { game ->
            val missing = mutableListOf<String>()
            if (game.id.isBlank()) missing.add("id")
            if (game.name.isBlank()) missing.add("name")
            if (game.genre.isBlank()) missing.add("genre")
            if (game.gameVersion.isBlank()) missing.add("gameVersion")
            if (game.lastUpdated.isBlank()) missing.add("lastUpdated")
            if (game.settings.isEmpty()) missing.add("settings")
            if (game.presets.isEmpty()) {
                missing.add("presets")
            } else {
                if (game.presets.any { it.lastVerified.isBlank() }) missing.add("preset.lastVerified")
                if (game.presets.any { it.gameVersion.isBlank() }) missing.add("preset.gameVersion")
                if (game.presets.any { !it.source.startsWith("http") }) missing.add("preset.sourceLink")
                val settingsByKey = game.settings.associateBy { it.key }
                val hasMismatchedPresetValues = game.presets.any { preset ->
                    preset.values.any { (k, v) ->
                        val def = settingsByKey[k]
                        def == null || def.options.none { opt -> opt.equals(v, ignoreCase = true) }
                    }
                }
                if (hasMismatchedPresetValues) missing.add("preset.settingMatch")
            }

            val missingImage = game.imageUrl.isBlank()
            val resolvedSteamId = game.stores.steam ?: game.steamAppId.takeIf { it > 0L }
            val hasAnyStore = (resolvedSteamId != null && resolvedSteamId > 0L) ||
                game.stores.epic.isNotBlank() ||
                game.stores.other.isNotBlank() ||
                game.stores.playstation
            val emptyStoreLinks = !hasAnyStore
            val steamUrl = resolvedSteamId?.takeIf { it > 0L }?.let { StoreLinkHelper.steamWebUrl(it) }

            GameAuditRow(
                game = game,
                missingFields = missing,
                missingImage = missingImage,
                emptyStoreLinks = emptyStoreLinks,
                steamUrl = steamUrl
            )
        }
    }
}
