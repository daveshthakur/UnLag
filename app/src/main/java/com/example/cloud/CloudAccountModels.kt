package com.example.cloud

import androidx.annotation.Keep
import com.example.data.model.Badge
import com.example.data.model.CpuTier
import com.example.data.model.PresetMode
import com.example.data.model.UserPcConfig
import com.example.data.repository.UserWinRecord
import com.example.ui.theme.AppThemeMode
import com.example.util.AppLanguage
import com.example.util.SecuritySanitizer
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface CloudSyncStatus {
    data object LocalOnly : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data object Synced : CloudSyncStatus
    data object OfflineCached : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

@Keep
@IgnoreExtraProperties
data class UserAccountProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val gpuSeries: String = "RTX 30 Series",
    val gpuModel: String = "GeForce RTX 3060",
    val vramGb: Int = 12,
    val cpuTier: String = "MID",
    val ramGb: Int = 16,
    val resolution: String = "1080p",
    val targetFps: Int = 60,
    val presetMode: String = "BALANCED",
    val themeMode: String = "DARK",
    val appLanguage: String = "ENGLISH",
    val calibrationCompleted: Boolean = false,
    val disclaimerDismissed: Boolean = false,
    val shortcutPromptDismissed: Boolean = false,
    val unlockedBadgeIds: List<String> = emptyList(),
    val loadoutsCopiedCount: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toUserPcConfig(): UserPcConfig {
        val safeSeries = SecuritySanitizer.sanitizeSingleLineInput(gpuSeries, 40)
            .ifBlank { "RTX 30 Series" }
        val safeModel = SecuritySanitizer.sanitizeSingleLineInput(gpuModel, 64)
            .ifBlank { "GeForce RTX 3060" }
        val safeCpu = try {
            CpuTier.valueOf(cpuTier)
        } catch (_: IllegalArgumentException) {
            CpuTier.MID
        }
        val safeRes = if (resolution in listOf("1080p", "1440p", "4K")) resolution else "1080p"
        val safePreset = try {
            PresetMode.valueOf(presetMode)
        } catch (_: IllegalArgumentException) {
            PresetMode.BALANCED
        }

        return UserPcConfig(
            gpuSeries = safeSeries,
            gpuModel = safeModel,
            vramGb = vramGb.coerceIn(2, 64),
            cpuTier = safeCpu,
            ramGb = ramGb.coerceIn(4, 256),
            resolution = safeRes,
            targetFps = targetFps.coerceIn(30, 360),
            presetMode = safePreset
        )
    }

    fun toAppThemeMode(): AppThemeMode = try {
        AppThemeMode.valueOf(themeMode)
    } catch (_: IllegalArgumentException) {
        AppThemeMode.DARK
    }

    fun toAppLanguage(): AppLanguage = try {
        AppLanguage.valueOf(appLanguage)
    } catch (_: IllegalArgumentException) {
        AppLanguage.ENGLISH
    }

    fun toBadges(): Set<Badge> {
        val allowed = unlockedBadgeIds.toSet()
        return Badge.entries.filter { allowed.contains(it.id) }.toSet()
    }
}

@Keep
@IgnoreExtraProperties
data class CloudWinRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameTitle: String = "",
    val fpsBefore: Int? = null,
    val fpsAfter: Int? = null,
    val createdAt: Timestamp? = null
) {
    fun toUserWinRecord(): UserWinRecord {
        val safeTitle = SecuritySanitizer.sanitizeSingleLineInput(
            gameTitle,
            SecuritySanitizer.MAX_GAME_TITLE_LENGTH
        ).ifBlank { "Unknown Game" }
        val safeBefore = fpsBefore?.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }
        val safeAfter = fpsAfter?.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }
        val tsMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        return UserWinRecord(
            gameTitle = safeTitle,
            fpsBefore = safeBefore,
            fpsAfter = safeAfter,
            timestamp = tsMillis
        )
    }
}
