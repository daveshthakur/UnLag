package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// =========================================================================
// UnLag Option 1: Volt Overclock Gaming Theme (Unified with #B6FF00 Logo)
// Background & Surfaces: Deep Midnight Navy (#040814 / #091326 / #102042)
// Primary Brand Accent: Volt Lime (#B6FF00) - Matches finalized logo, CTAs & active UI
// Secondary Info Accent: Ice Sky (#38BDF8) - Hardware tags, links & secondary cues
// Diagnostic Accent: Cyber Violet (#A855F7) - Lag Detective & AI diagnostics
// Text: Pure Crisp White (#FFFFFF) & Ice White (#F1F5F9) for maximum contrast
// =========================================================================

// DISTINCTIVE VOLT OVERCLOCK GAMING PALETTE
val DarkBg = Color(0xFF040814)                  // Deep Void Midnight Blue Canvas
val DarkSurface = Color(0xFF091326)             // Stealth Cyber Navy Card Container
val DarkSurfaceElevated = Color(0xFF102042)     // Elevated Tech Module Surface
val DarkBorder = Color(0xFF1E3A70)              // Structured Cyber Cobalt Border
val DarkBorderHighlight = Color(0xFFB6FF00)     // Luminous Logo Volt Lime HUD Line
val DarkBorderGlow = Color(0x66B6FF00)          // Volt Lime Aura

// MAXIMUM READABILITY CRISP WHITE TEXT HIERARCHY
val DarkText = Color(0xFFFFFFFF)                // Pure crisp bright white (headers, titles, primary labels)
val DarkTextSecondary = Color(0xFFF1F5F9)       // Bright ice-white (descriptions, explanations)
val DarkTextMuted = Color(0xFFCBD5E1)           // High-visibility light silver (metadata, captions, notes)

// UNIFIED GAMING ACCENTS (VOLT LIME HERO + ICE SKY SUPPORT)
val DarkAccentCyan = Color(0xFF38BDF8)          // Clean Ice Sky Blue (secondary badges, links, telemetry)
val DarkAccentCyanContainer = Color(0xFF082F49) // Deep sky navy container background
val DarkAccentLime = Color(0xFFB6FF00)          // Logo Volt Lime (Primary brand, CTAs, active chips, FPS gains)
val DarkAccentLimeContainer = Color(0xFF1A2E05) // Deep volt container background
val DarkAccentViolet = Color(0xFFA855F7)        // Neon Ultraviolet (Lag Detective & AI diagnostics)
val DarkAccentVioletContainer = Color(0xFF281347) // Ultraviolet pill/container background
val DarkAccentPink = Color(0xFFFF2A85)          // Hot Cyber Pink
val DarkAccentVolt = Color(0xFFFFB800)          // Plasma Cyber Gold (Rig Rank, trophy & warnings)
val DarkAccentVoltContainer = Color(0xFF382500) // Amber pill container
val DarkWarningAmber = Color(0xFFFFB800)        // Warning Amber
val DarkDangerCoral = Color(0xFFFF3366)         // Crimson Alert

// LIGHT THEME PALETTE (Symmetric high-contrast daytime mode — WCAG AA >= 4.5:1)
val LightBg = Color(0xFFF1F5F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFE2E8F0)
val LightBorder = Color(0xFF94A3B8)
val LightText = Color(0xFF0F172A)
val LightTextMuted = Color(0xFF475569)
val LightAccentCyan = Color(0xFF0369A1)
val LightAccentCyanContainer = Color(0xFFE0F2FE)
val LightAccentLime = Color(0xFF3F6212)
val LightAccentLimeContainer = Color(0xFFECFCCB)
val LightAccentViolet = Color(0xFF6D28D9)
val LightAccentPink = Color(0xFFBE185D)
val LightAccentVolt = Color(0xFF92400E)
val LightWarningAmber = Color(0xFF92400E)
val LightDangerCoral = Color(0xFFB91C1C)

// Semantic backward-compatible delegates
val NeonGreen = DarkAccentLime
val NeonGreenDark = DarkAccentLimeContainer
val HelperCyan = DarkAccentCyan
val HelperCyanDark = DarkAccentCyanContainer
val WarningAmber = DarkWarningAmber
val WarningAmberDark = Color(0xFF382600)
val ImpactHighCoral = DarkDangerCoral
val ImpactMediumAmber = DarkWarningAmber
val ImpactLowGreen = DarkAccentLime
val TextSoftWhite = DarkText
val TextMutedGray = DarkTextMuted
val ObsidianBlack = DarkBg
val GunmetalDark = DarkSurface
val SurfaceCard = DarkSurface
val SurfaceCardElevated = DarkSurfaceElevated
val BorderSubtle = DarkBorder
val BorderHighlight = Color(0x99B6FF00)
val BorderSoftGreen = Color(0x99B6FF00)
val ConfidenceTested = Color(0xFFB6FF00)
val ConfidenceCommunity = Color(0xFF38BDF8)
val ConfidenceEstimated = Color(0xFFFFB703)
val LightConfidenceTested = Color(0xFF3F6212)
val LightConfidenceCommunity = Color(0xFF0369A1)
val LightConfidenceEstimated = Color(0xFF92400E)
val TextDim = Color(0xFF8A99AD)

// Harmonious Focused Gradients
object CyberGradients {
    val CyanToGreen = Brush.horizontalGradient(listOf(DarkAccentLime, DarkAccentCyan))
    val CyanGlow = Brush.horizontalGradient(listOf(DarkAccentLime.copy(alpha = 0.85f), DarkAccentLime))
    val CardSurface = Brush.verticalGradient(listOf(DarkSurfaceElevated, DarkSurface))
    val TopBarAccent = Brush.horizontalGradient(listOf(DarkAccentLime, DarkAccentCyan))
}
