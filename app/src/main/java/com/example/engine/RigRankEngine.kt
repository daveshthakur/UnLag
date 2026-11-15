package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.data.model.GpuDatabase
import com.example.data.model.UserPcConfig

enum class RigRank(
    val title: String,
    val subtitle: String,
    val hexColor: Long,
    val description: String
) {
    BRONZE(
        title = "Bronze",
        subtitle = "Entry Rig",
        hexColor = 0xFFCD7F32,
        description = "Optimized for lightweight competitive esports and indie titles at 1080p."
    ),
    SILVER(
        title = "Silver",
        subtitle = "Mainstream 1080p Rig",
        hexColor = 0xFFC0C0C0,
        description = "Handles modern AAA games at 1080p with targeted setting optimizations."
    ),
    GOLD(
        title = "Gold",
        subtitle = "High 1080p / Balanced 1440p",
        hexColor = 0xFFFFD700,
        description = "Strong mid-range hardware capable of solid 60+ FPS at 1080p or entry 1440p."
    ),
    PLATINUM(
        title = "Platinum",
        subtitle = "High-Refresh 1440p Rig",
        hexColor = 0xFF38BDF8,
        description = "High-performance GPU tier delivering fluid high-refresh framerates at 1440p."
    ),
    DIAMOND(
        title = "Diamond",
        subtitle = "Enthusiast 1440p / 4K Entry",
        hexColor = 0xFFB9F2FF,
        description = "Enthusiast-class rig powering high-fidelity ray tracing and smooth 1440p ultra."
    ),
    MASTER(
        title = "Master",
        subtitle = "Elite 4K Gaming Rig",
        hexColor = 0xFFA855F7,
        description = "Elite tier hardware ready for demanding 4K gaming with max quality settings."
    ),
    LEGEND(
        title = "Legend",
        subtitle = "Flagship Apex Rig",
        hexColor = 0xFFB6FF00,
        description = "The absolute apex of PC hardware. Maximum rasterization and ray tracing power."
    );

    val composeColor: Color get() = Color(hexColor)

    fun localizedSubtitle(language: com.example.util.AppLanguage): String {
        val key = "rank_sub_${name.lowercase()}"
        return com.example.util.Localization.t(key, language)
    }

    fun localizedDescription(language: com.example.util.AppLanguage): String {
        val key = "rank_desc_${name.lowercase()}"
        return com.example.util.Localization.t(key, language)
    }

    companion object {
        const val DISCLAIMER = "Rank reflects your GPU class, not a benchmark."

        fun disclaimer(language: com.example.util.AppLanguage): String =
            com.example.util.Localization.t("rig_rank_disclaimer", language)

        fun calculateRank(pc: UserPcConfig): RigRank {
            val gpu = GpuDatabase.findGpu(pc.gpuModel)
            val baseTier = gpu.tier // 1 to 7

            // Resolution modifier based on hardware tier pairing
            val resAdjustment = when {
                pc.resolution.equals("4k", ignoreCase = true) && baseTier <= 3 -> -1
                pc.resolution.equals("1080p", ignoreCase = true) && baseTier in 2..4 -> 1
                else -> 0
            }

            val finalScore = (baseTier + resAdjustment).coerceIn(1, 7)

            return when (finalScore) {
                1 -> BRONZE
                2 -> SILVER
                3 -> GOLD
                4 -> PLATINUM
                5 -> DIAMOND
                6 -> MASTER
                else -> LEGEND
            }
        }
    }
}
