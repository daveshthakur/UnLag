package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.rememberIsReducedMotion
import kotlin.math.roundToInt

enum class TunePosition(
    val index: Int,
    val label: String,
    val subtitle: String,
    val tierOffset: Int,
    val labelKey: String,
    val subtitleKey: String
) {
    MAX_PERFORMANCE(0, "Max Performance", "Maximum FPS, reduced visuals", -2, "tune_max_perf", "tune_max_perf_sub"),
    PERFORMANCE(1, "Performance", "High FPS priority", -1, "tune_perf", "tune_perf_sub"),
    BALANCED(2, "Balanced", "Recommended fidelity & FPS", 0, "tune_balanced", "tune_balanced_sub"),
    QUALITY(3, "Quality", "Enhanced graphics fidelity", 1, "tune_quality", "tune_quality_sub"),
    MAX_QUALITY(4, "Max Quality", "Ultra textures & effects", 2, "tune_max_quality", "tune_max_quality_sub");

    fun localizedLabel(language: AppLanguage): String = Localization.t(labelKey, language)
    fun localizedSubtitle(language: AppLanguage): String = Localization.t(subtitleKey, language)
}

@Composable
fun TuneDial(
    selectedPosition: TunePosition,
    onPositionSelected: (TunePosition) -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val isReducedMotion = rememberIsReducedMotion()
    val positions = TunePosition.entries

    val activeColor = when (selectedPosition) {
        TunePosition.MAX_PERFORMANCE, TunePosition.PERFORMANCE -> colors.accentLime
        TunePosition.BALANCED -> colors.accentCyan
        else -> colors.accentViolet
    }

    val hapticThrottle = remember { com.example.feature.tunedial.TuneDialThrottle(minIntervalMs = 60L) }
    val detentThrottle = remember { com.example.feature.tunedial.TuneDialThrottle(minIntervalMs = 55L) }

    fun selectDetent(target: TunePosition) {
        if (target != selectedPosition && detentThrottle.shouldAllow()) {
            if (hapticThrottle.shouldAllow()) {
                try {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } catch (_: Exception) {
                }
            }
            onPositionSelected(target)
        }
    }

    Box(
        modifier = modifier
            .testTag("tune_dial_container")
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header Row: Title and current active mode pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = Localization.t("tune_dial_header", appLanguage),
                        tint = colors.accentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = Localization.t("tune_dial_header", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Active Mode Pill with smooth crossfade transition
                AnimatedContent(
                    targetState = selectedPosition,
                    transitionSpec = {
                        if (isReducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "tune_mode_pill"
                ) { pos ->
                    val pillColor = when (pos) {
                        TunePosition.MAX_PERFORMANCE, TunePosition.PERFORMANCE -> colors.accentLime
                        TunePosition.BALANCED -> colors.accentCyan
                        else -> colors.accentViolet
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pillColor.copy(alpha = 0.15f))
                            .border(0.5.dp, pillColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = pos.localizedLabel(appLanguage).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = pillColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 5-Detent Continuous/Stepped Slider (steps = 3 -> 5 detents: 0, 1, 2, 3, 4)
            Slider(
                value = selectedPosition.index.toFloat(),
                onValueChange = { rawValue ->
                    val snappedIdx = rawValue.roundToInt().coerceIn(0, positions.lastIndex)
                    selectDetent(positions[snappedIdx])
                },
                valueRange = 0f..4f,
                steps = 3,
                colors = SliderDefaults.colors(
                    thumbColor = activeColor,
                    activeTrackColor = activeColor,
                    inactiveTrackColor = colors.surfaceElevated,
                    activeTickColor = colors.onAccent,
                    inactiveTickColor = colors.border
                ),
                modifier = Modifier
                    .testTag("tune_dial_slider")
                    .fillMaxWidth()
                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
            )

            // 5-Detent Direct Tap Targets & Indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                positions.forEach { pos ->
                    val isSelected = pos == selectedPosition
                    val targetColor = when (pos) {
                        TunePosition.MAX_PERFORMANCE, TunePosition.PERFORMANCE -> colors.accentLime
                        TunePosition.BALANCED -> colors.accentCyan
                        else -> colors.accentViolet
                    }
                    val detentColor = if (isSelected) targetColor else colors.border

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .testTag("tune_detent_${pos.index}")
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                selectDetent(pos)
                            },
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 16.dp else 11.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) targetColor else colors.surfaceElevated)
                                .border(1.5.dp, detentColor, CircleShape)
                        )
                    }
                }
            }

            // Subtitle Description Line (balanced center weight so ends never collide on 320dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Localization.t("tune_left_end", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = selectedPosition.localizedSubtitle(appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                Text(
                    text = Localization.t("tune_right_end", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
