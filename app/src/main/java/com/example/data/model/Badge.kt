package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.graphics.vector.ImageVector

enum class Badge(
    val id: String,
    val title: String,
    val description: String
) {
    FIRST_TUNE(
        id = "first_tune",
        title = "First Tune",
        description = "Applied and copied your first game graphics loadout."
    ),
    FIVE_LOADOUTS(
        id = "five_loadouts",
        title = "5 Loadouts",
        description = "Explored and tuned 5 different game loadouts."
    ),
    LAG_DETECTIVE(
        id = "lag_detective",
        title = "Lag Detective",
        description = "Opened a diagnostic case file to troubleshoot stutter."
    ),
    SHARED(
        id = "shared",
        title = "Shared",
        description = "Generated and shared a Loadout Card with your rig rank."
    );

    val icon: ImageVector
        get() = when (this) {
            FIRST_TUNE -> Icons.Default.AutoAwesome
            FIVE_LOADOUTS -> Icons.Default.MilitaryTech
            LAG_DETECTIVE -> Icons.Default.Search
            SHARED -> Icons.Default.Share
        }

    fun localizedTitle(language: com.example.util.AppLanguage): String = when (this) {
        FIRST_TUNE -> com.example.util.Localization.t("badge_first_tune", language)
        FIVE_LOADOUTS -> com.example.util.Localization.t("badge_five_loadouts", language)
        LAG_DETECTIVE -> com.example.util.Localization.t("badge_lag_detective", language)
        SHARED -> com.example.util.Localization.t("badge_shared", language)
    }

    fun localizedDescription(language: com.example.util.AppLanguage): String = when (this) {
        FIRST_TUNE -> com.example.util.Localization.t("badge_first_tune_desc", language)
        FIVE_LOADOUTS -> com.example.util.Localization.t("badge_five_loadouts_desc", language)
        LAG_DETECTIVE -> com.example.util.Localization.t("badge_lag_detective_desc", language)
        SHARED -> com.example.util.Localization.t("badge_shared_desc", language)
    }
}
