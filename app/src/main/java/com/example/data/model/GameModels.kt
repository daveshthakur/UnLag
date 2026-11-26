package com.example.data.model

data class GameStores(
    val steam: Long? = null,
    val epic: String = "",
    val playstation: Boolean = false,
    val other: String = ""
)

data class PatchAlert(
    val patchVersion: String,
    val title: String,
    val performanceImpact: String,
    val releaseDate: String
)

data class Game(
    val id: String,
    val name: String,
    val genre: String,
    val platform: String,
    val steamAppId: Long,
    val imageUrl: String,
    val antiCheat: Boolean,
    val lastUpdated: String,
    val gameVersion: String,
    val settings: List<GameSettingDef>,
    val presets: List<GamePresetDef>,
    val status: String = "available", // "available" | "not_on_pc_yet" | "early_access"
    val trending: Boolean = false,
    val storeVerified: Boolean = false,
    val stores: GameStores = GameStores(),
    val patchAlert: PatchAlert? = null,
    val supportedUpscalers: List<String>? = null,
    val supportsFrameGen: Boolean = false
)

data class GameSettingDef(
    val key: String,
    val label: String,
    val options: List<String>,
    val fpsImpact: String // "low", "medium", "high"
)

data class GamePresetDef(
    val tier: Int,
    val resolution: String,
    val targetFps: Int,
    val values: Map<String, String>,
    val upscaler: String,
    val confidence: String,
    val source: String,
    val note: String,
    val testedOn: String = "",
    val gameVersion: String = "",
    val lastVerified: String = ""
)

enum class CpuTier(val label: String) {
    BUDGET("Budget (e.g. i3 / Ryzen 3)"),
    MID("Mid-tier (e.g. i5 / Ryzen 5)"),
    HIGH("High-end (e.g. i7/i9 / Ryzen 7/9)")
}

enum class PresetMode(val label: String) {
    BALANCED("Balanced Quality"),
    MAX_FPS("Max FPS")
}

data class UserPcConfig(
    val gpuSeries: String = "RTX 30 Series",
    val gpuModel: String = "GeForce RTX 3060",
    val vramGb: Int = 12,
    val cpuTier: CpuTier = CpuTier.MID,
    val ramGb: Int = 16,
    val resolution: String = "1080p",
    val targetFps: Int = 60,
    val presetMode: PresetMode = PresetMode.BALANCED
)

data class RecommendedSetting(
    val key: String,
    val label: String,
    val recommendedValue: String,
    val why: String,
    val fpsImpact: String, // "low", "medium", "high"
    val simpleDescription: String = "",
    val fpsGainEstimate: String = "",
    val hardwarePriority: String = "GPU Heavy", // "GPU Heavy", "VRAM Heavy", "CPU Heavy", "Balanced"
    val tweakPriority: Int = 2 // 1 = Top Priority (Must Tweak), 2 = Moderate, 3 = Minor
)

data class RecommendedPresetResult(
    val basePresetTierName: String,
    val settings: List<RecommendedSetting>,
    val upscalerRecommendation: String,
    val frameGenRecommendation: String?,
    val antiCheatNote: String?,
    val confidence: String,
    val note: String,
    val estimatedTotalFpsBoost: String = "+25% - 45% FPS Uplift",
    val expectedFpsRange: String = "likely 50-70 FPS, estimated",
    val source: String = "https://unlag.app/methodology#estimated",
    val testedOn: String = "",
    val gameVersion: String = "",
    val lastVerified: String = "",
    val hasInGameUpscaler: Boolean = true
)

data class LagDiagnosisResult(
    val causes: List<String>,
    val quickFixes: List<String>,
    val whenToUpgrade: String
)

data class CommunityFeedback(
    val workedCount: Int = 0,
    val didntWorkCount: Int = 0,
    val userVote: Int? = null // 1 for worked, -1 for didn't work, null for none
)

data class UserFeedbackSubmission(
    val id: String,
    val timestamp: Long,
    val gameTitle: String,
    val pcSpecs: String,
    val issueDescription: String
)

data class PresetReport(
    val id: String,
    val timestamp: Long,
    val gameId: String,
    val gameName: String,
    val gpuModel: String,
    val presetSummary: String,
    val note: String
)

