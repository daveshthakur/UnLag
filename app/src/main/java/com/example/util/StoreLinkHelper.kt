package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.Game

/**
 * Centralized storefront link launcher for UnLag.
 * Safely resolves Steam web pages, Steam app deep links, PlayStation Store search,
 * and third-party PC storefronts with proper URI encoding and graceful fallbacks.
 */
object StoreLinkHelper {

    private fun encodePercent(value: String): String {
        return java.net.URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20")
    }

    fun steamWebUrl(steamId: Long): String = "https://store.steampowered.com/app/$steamId/"

    fun steamAppUri(steamId: Long): String = "steam://store/$steamId"

    fun playStationSearchUrl(gameName: String): String {
        val encoded = encodePercent(gameName)
        return "https://store.playstation.com/search/$encoded"
    }

    fun pcStorefrontUrl(storeName: String, gameName: String): String {
        val encoded = encodePercent(gameName)
        val normalizedStore = storeName.lowercase()
        val normalizedGame = gameName.lowercase()

        return when {
            normalizedStore.contains("epic") ->
                "https://store.epicgames.com/en-US/browse?q=$encoded"
            normalizedStore.contains("riot") && normalizedGame.contains("valorant") ->
                "https://playvalorant.com/"
            normalizedStore.contains("riot") ->
                "https://www.riotgames.com/"
            normalizedStore.contains("battle.net") ->
                "https://shop.battle.net/search?q=$encoded"
            normalizedStore.contains("ubisoft") ->
                "https://store.ubisoft.com/search?q=$encoded"
            normalizedStore.contains("ea") ->
                "https://www.ea.com/games/library/pc-download"
            normalizedStore.contains("xbox") || normalizedStore.contains("microsoft") || normalizedStore.contains("game pass") ->
                "https://www.xbox.com/games/store/search?q=$encoded"
            normalizedStore.contains("gog") ->
                "https://www.gog.com/en/games?query=$encoded"
            else ->
                "https://www.google.com/search?q=${encodePercent("$gameName $storeName PC")}"
        }
    }

    /**
     * Resolves the best storefront badge label for tapping the game title.
     */
    fun getPrimaryStoreLabel(game: Game): String? {
        val stores = game.stores
        val steamId = stores.steam ?: game.steamAppId.takeIf { it > 0 }
        return when {
            game.status != "not_on_pc_yet" && steamId != null && steamId > 0 -> "Buy on Steam ↗"
            game.status != "not_on_pc_yet" && (stores.epic.isNotBlank() || stores.other.isNotBlank()) -> {
                val storeLabel = stores.epic.ifBlank { stores.other }
                "Get on $storeLabel ↗"
            }
            stores.playstation -> "PlayStation Store ↗"
            else -> null
        }
    }

    /**
     * Opens the primary verified storefront when user taps the game title or hero header.
     */
    fun openPrimaryStoreForGame(
        context: Context,
        game: Game,
        onFeedback: (String) -> Unit = {}
    ) {
        val stores = game.stores
        val steamId = stores.steam ?: game.steamAppId.takeIf { it > 0 }
        when {
            game.status != "not_on_pc_yet" && steamId != null && steamId > 0 -> {
                openSteamWeb(context, steamId, onFeedback)
            }
            game.status != "not_on_pc_yet" && (stores.epic.isNotBlank() || stores.other.isNotBlank()) -> {
                val storeName = stores.epic.ifBlank { stores.other }
                openPcStorefront(context, storeName, game.name, onFeedback)
            }
            stores.playstation -> {
                openPlayStationStore(context, game.name, onFeedback)
            }
            else -> {
                onFeedback("Store page is not available for ${game.name} yet.")
            }
        }
    }

    fun openSteamWeb(
        context: Context,
        steamId: Long,
        onFeedback: (String) -> Unit = {}
    ) {
        launchUri(
            context = context,
            uriString = steamWebUrl(steamId),
            errorMessage = "Could not open browser for Steam Store.",
            onFeedback = onFeedback
        )
    }

    fun openSteamAppWithFallback(
        context: Context,
        steamId: Long,
        onFeedback: (String) -> Unit = {}
    ) {
        val launchedApp = try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(steamAppUri(steamId))).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }

        if (!launchedApp) {
            openSteamWeb(context, steamId, onFeedback)
        }
    }

    fun openPlayStationStore(
        context: Context,
        gameName: String,
        onFeedback: (String) -> Unit = {}
    ) {
        launchUri(
            context = context,
            uriString = playStationSearchUrl(gameName),
            errorMessage = "Could not open browser for PlayStation Store.",
            onFeedback = onFeedback
        )
    }

    fun openPcStorefront(
        context: Context,
        storeName: String,
        gameName: String,
        onFeedback: (String) -> Unit = {}
    ) {
        launchUri(
            context = context,
            uriString = pcStorefrontUrl(storeName, gameName),
            errorMessage = "Could not open browser for $storeName.",
            onFeedback = onFeedback
        )
    }

    private fun launchUri(
        context: Context,
        uriString: String,
        errorMessage: String,
        onFeedback: (String) -> Unit
    ) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            onFeedback(errorMessage)
        }
    }
}
