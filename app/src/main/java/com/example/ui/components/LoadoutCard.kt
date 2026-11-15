package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RecommendedSetting
import com.example.ui.theme.LocalAppColors
import com.example.util.AppConfig
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing
import com.example.util.rememberIsReducedMotion

@Composable
fun ThreeSegmentImpactMeter(
    impact: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val normalizedImpact = impact.lowercase()
    val filledCount = when (normalizedImpact) {
        "high" -> 3
        "medium" -> 2
        else -> 1
    }
    val meterColor = when (normalizedImpact) {
        "high" -> colors.dangerCoral
        "medium" -> colors.warningAmber
        else -> colors.accentLime
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..3) {
            val isFilled = i <= filledCount
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isFilled) meterColor else colors.border.copy(alpha = 0.5f))
                    .border(0.5.dp, if (isFilled) meterColor else colors.border, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
fun LoadoutSettingRow(
    setting: RecommendedSetting,
    onShowJargonTooltip: (title: String, explanation: String) -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val jargonInfo = remember(setting.label, appLanguage) {
        AppConfig.getJargonExplanation(setting.label, appLanguage)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceElevated.copy(alpha = 0.6f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = setting.label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            // One-line jargon explanation tooltip icon (44dp minimum interactive touch target)
            if (jargonInfo != null) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .clip(CircleShape)
                        .accessibleFocusRing(colors.focusRing, CircleShape)
                        .clickable { onShowJargonTooltip(setting.label, jargonInfo) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Explain ${setting.label}",
                        tint = colors.accentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Recommended Value Pill (subtle 16% opacity with defined border)
            Box(
                modifier = Modifier
                    .widthIn(max = 138.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.accentCyan.copy(alpha = 0.16f))
                    .border(1.dp, colors.accentCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                AnimatedContent(
                    targetState = setting.recommendedValue,
                    transitionSpec = {
                        if (isReducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                        }
                    },
                    label = "loadout_val_anim"
                ) { value ->
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3-Segment FPS Impact Meter (low / medium / high)
            ThreeSegmentImpactMeter(impact = setting.fpsImpact)
        }
    }
}

@Composable
fun LoadoutSlotSection(
    slotName: String,
    settings: List<RecommendedSetting>,
    onShowJargonTooltip: (title: String, explanation: String) -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    slotIndex: Int = 2,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val slotColor = when {
        slotIndex == 1 || slotName.contains("Display", ignoreCase = true) -> colors.accentCyan
        slotIndex == 3 || slotName.contains("Upscal", ignoreCase = true) -> colors.accentLime
        else -> colors.accentViolet
    }

    if (settings.isNotEmpty()) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(3.5.dp))
                            .background(slotColor)
                    )
                    Text(
                        text = slotName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = slotColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                Text(
                    text = "${settings.size} ${Localization.t("settings_count_suffix", appLanguage)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    fontSize = 10.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                settings.forEach { setting ->
                    LoadoutSettingRow(
                        setting = setting,
                        onShowJargonTooltip = onShowJargonTooltip,
                        appLanguage = appLanguage
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JargonTooltipDialog(
    term: String,
    explanation: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = ResponsiveLayout.MaxDialogWidth)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, colors.accentCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            color = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = term,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .accessibleFocusRing(colors.focusRing, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = Localization.t("close", appLanguage),
                            tint = colors.textMuted
                        )
                    }
                }

                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .defaultMinSize(minHeight = 48.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = Localization.t("got_it_btn", appLanguage),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
