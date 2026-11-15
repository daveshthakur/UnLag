package com.example.util

import com.example.BuildConfig

/**
 * Central configuration and brand constants for UnLag.
 * Single source of truth for app branding, release versioning, guard defaults, and jargon tooltips.
 */
object AppConfig {
    const val APP_NAME = "UnLag"
    const val APP_TAGLINE = "PC game settings tuned to your GPU."

    val APP_VERSION_NAME: String get() = BuildConfig.VERSION_NAME
    val APP_VERSION_CODE: Int get() = BuildConfig.VERSION_CODE
    val VERSION_DISPLAY: String get() = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
    val BUILD_AI_EXPLAINER_ENABLED: Boolean get() = BuildConfig.ENABLE_AI_EXPLAINER
    val DEFAULT_DAILY_GEMINI_LIMIT: Int get() = BuildConfig.DAILY_GEMINI_LIMIT.coerceIn(1, 50)

    // One-line plain English tooltips for PC gaming jargon
    val JARGON_TOOLTIPS = mapOf(
        "DLSS" to "NVIDIA AI upscaler that boosts FPS by rendering at a lower resolution and reconstructing frames.",
        "FSR" to "AMD spatial/temporal upscaler that boosts FPS across almost all modern graphics cards.",
        "XeSS" to "Intel AI-enhanced upscaler that increases frame rate while preserving sharp image details.",
        "VRAM" to "Video Memory on your GPU that stores high-resolution textures, meshes, and frame buffers.",
        "Ray Tracing" to "Simulates realistic physical light rays and reflections; delivers high realism but heavily cuts FPS.",
        "Frame Generation" to "AI generates interpolated extra frames; best used when already getting 60+ FPS baseline.",
        "Anti-Cheat" to "Kernel or memory protection; change settings only from within the in-game menu.",
        "Ping" to "Network latency to the multiplayer server in milliseconds, independent of PC graphics FPS.",
        "V-Sync" to "Locks game frame rate to your monitor refresh rate to eliminate horizontal screen tearing.",
        "Volumetrics" to "Fog, smoke, and light shafts; one of the highest GPU-demanding graphics settings."
    )

    fun getJargonExplanation(
        term: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ): String? {
        Localization.getJargonTooltip(term, language)?.let { return it }
        val normalized = term.uppercase().trim()
        return JARGON_TOOLTIPS.entries.firstOrNull {
            normalized.contains(it.key.uppercase())
        }?.value
    }
}
