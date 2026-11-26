package com.example.core

/**
 * Single centralized code-only configuration object for toggling isolated UnLag features.
 * Setting any flag to false cleanly disables and hides that module without breaking any other feature.
 */
data class FeatureFlagsConfig(
    val rigRank: Boolean = true,
    val loadoutCard: Boolean = true,
    val tuneDial: Boolean = true,
    val shareCard: Boolean = true,
    val myWins: Boolean = true,
    val lagDetective: Boolean = true,
    val badges: Boolean = true,
    val language: Boolean = true
)

object FeatureFlags {
    @Volatile
    var current: FeatureFlagsConfig = FeatureFlagsConfig()
        private set

    val rigRank: Boolean get() = current.rigRank
    val loadoutCard: Boolean get() = current.loadoutCard
    val tuneDial: Boolean get() = current.tuneDial
    val shareCard: Boolean get() = current.shareCard
    val myWins: Boolean get() = current.myWins
    val lagDetective: Boolean get() = current.lagDetective
    val badges: Boolean get() = current.badges
    val language: Boolean get() = current.language

    /**
     * Allows deterministic overrides in automated verification/self-tests;
     * production UI reads flags strictly as a code config object with zero UI toggles.
     */
    internal fun overrideForTesting(config: FeatureFlagsConfig) {
        current = config
    }

    internal fun resetToDefaults() {
        current = FeatureFlagsConfig()
    }
}
