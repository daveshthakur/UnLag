package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.util.rememberIsReducedMotion

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

data class AppThemeColors(
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentCyan: Color,
    val accentLime: Color,
    val accentViolet: Color,
    val accentPink: Color,
    val accentVolt: Color,
    val onAccent: Color,
    val warningAmber: Color,
    val dangerCoral: Color,
    val isDark: Boolean,
    val confTested: Color = ConfidenceTested,
    val confCommunity: Color = ConfidenceCommunity,
    val confEstimated: Color = ConfidenceEstimated,
    val focusRing: Color = DarkAccentCyan,
    // Backward-compatibility aliases
    val accentGreen: Color = accentLime,
    val infoCyan: Color = accentCyan
)

val LocalAppColors = staticCompositionLocalOf {
    AppThemeColors(
        bg = DarkBg,
        surface = DarkSurface,
        surfaceElevated = DarkSurfaceElevated,
        border = DarkBorder,
        text = DarkText,
        textSecondary = DarkTextSecondary,
        textMuted = DarkTextMuted,
        accentCyan = DarkAccentCyan,
        accentLime = DarkAccentLime,
        accentViolet = DarkAccentViolet,
        accentPink = DarkAccentPink,
        accentVolt = DarkAccentVolt,
        onAccent = DarkBg,
        warningAmber = DarkWarningAmber,
        dangerCoral = DarkDangerCoral,
        isDark = true,
        confTested = ConfidenceTested,
        confCommunity = ConfidenceCommunity,
        confEstimated = ConfidenceEstimated,
        focusRing = DarkAccentCyan
    )
}

val DarkScheme = darkColorScheme(
    primary = DarkAccentLime,
    onPrimary = DarkBg,
    primaryContainer = DarkAccentLimeContainer,
    onPrimaryContainer = DarkAccentLime,
    secondary = DarkAccentCyan,
    onSecondary = DarkBg,
    tertiary = DarkAccentViolet,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkBorder,
    error = DarkDangerCoral,
    onError = DarkBg
)

val LightScheme = lightColorScheme(
    primary = LightAccentLime,
    onPrimary = Color.White,
    primaryContainer = LightAccentLimeContainer,
    onPrimaryContainer = LightAccentLime,
    secondary = LightAccentCyan,
    onSecondary = Color.White,
    tertiary = LightAccentViolet,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextMuted,
    outline = LightBorder,
    error = LightDangerCoral,
    onError = Color.White
)

@Composable
fun FpsFixerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isReducedMotion = rememberIsReducedMotion()
    val transitionDuration = if (isReducedMotion) 0 else 200
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemInDark
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    // 200ms crossfade between colors when switching themes (0ms when reduced motion enabled)
    val animatedBg = animateColorAsState(if (isDark) DarkBg else LightBg, tween(transitionDuration), label = "bg")
    val animatedSurface = animateColorAsState(if (isDark) DarkSurface else LightSurface, tween(transitionDuration), label = "surface")
    val animatedElevated = animateColorAsState(if (isDark) DarkSurfaceElevated else LightSurfaceElevated, tween(transitionDuration), label = "elevated")
    val animatedBorder = animateColorAsState(if (isDark) DarkBorder else LightBorder, tween(transitionDuration), label = "border")
    val animatedText = animateColorAsState(if (isDark) DarkText else LightText, tween(transitionDuration), label = "text")
    val animatedTextSecondary = animateColorAsState(if (isDark) DarkTextSecondary else Color(0xFF1E293B), tween(transitionDuration), label = "textSecondary")
    val animatedMuted = animateColorAsState(if (isDark) DarkTextMuted else LightTextMuted, tween(transitionDuration), label = "muted")
    val animatedCyan = animateColorAsState(if (isDark) DarkAccentCyan else LightAccentCyan, tween(transitionDuration), label = "cyan")
    val animatedLime = animateColorAsState(if (isDark) DarkAccentLime else LightAccentLime, tween(transitionDuration), label = "lime")
    val animatedViolet = animateColorAsState(if (isDark) DarkAccentViolet else LightAccentViolet, tween(transitionDuration), label = "violet")
    val animatedPink = animateColorAsState(if (isDark) DarkAccentPink else LightAccentPink, tween(transitionDuration), label = "pink")
    val animatedVolt = animateColorAsState(if (isDark) DarkAccentVolt else LightAccentVolt, tween(transitionDuration), label = "volt")
    val animatedOnAccent = animateColorAsState(if (isDark) DarkBg else Color.White, tween(transitionDuration), label = "onAccent")
    val animatedAmber = animateColorAsState(if (isDark) DarkWarningAmber else LightWarningAmber, tween(transitionDuration), label = "amber")
    val animatedCoral = animateColorAsState(if (isDark) DarkDangerCoral else LightDangerCoral, tween(transitionDuration), label = "coral")

    val customColors = AppThemeColors(
        bg = animatedBg.value,
        surface = animatedSurface.value,
        surfaceElevated = animatedElevated.value,
        border = animatedBorder.value,
        text = animatedText.value,
        textSecondary = animatedTextSecondary.value,
        textMuted = animatedMuted.value,
        accentCyan = animatedCyan.value,
        accentLime = animatedLime.value,
        accentViolet = animatedViolet.value,
        accentPink = animatedPink.value,
        accentVolt = animatedVolt.value,
        onAccent = animatedOnAccent.value,
        warningAmber = animatedAmber.value,
        dangerCoral = animatedCoral.value,
        isDark = isDark,
        confTested = if (isDark) ConfidenceTested else LightConfidenceTested,
        confCommunity = if (isDark) ConfidenceCommunity else LightConfidenceCommunity,
        confEstimated = if (isDark) ConfidenceEstimated else LightConfidenceEstimated,
        focusRing = if (isDark) DarkAccentCyan else LightAccentCyan
    )

    val colorScheme = if (isDark) DarkScheme else LightScheme

    CompositionLocalProvider(LocalAppColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
