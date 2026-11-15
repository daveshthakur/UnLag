package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PresetMode
import com.example.data.model.UserPcConfig
import com.example.engine.RigRank
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.pressScaleEffect
import com.example.util.rememberIsReducedMotion

/**
 * Compact chip used in TopAppBar on GameDetailScreen, plus an optional Telemetry Deck
 * mode when onToggleMode != null.
 */
@Composable
fun MyPcBarChip(
    pc: UserPcConfig,
    onClick: () -> Unit,
    onRankClick: (() -> Unit)? = null,
    onToggleMode: (() -> Unit)? = null,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }

    val compactGpuName = pc.gpuModel.replace("GeForce ", "").replace("NVIDIA ", "")
    val rank = remember(pc) { RigRank.calculateRank(pc) }

    if (onToggleMode == null) {
        // Compact TopAppBar pill (GameDetailScreen)
        Box(
            modifier = modifier
                .testTag("my_pc_chip")
                .widthIn(max = 192.dp)
                .defaultMinSize(minHeight = 44.dp)
                .pressScaleEffect(interactionSource, isReducedMotion, targetScale = 0.97f, durationMs = 100)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(colors.surfaceElevated, colors.surface)
                    )
                )
                .border(
                    1.2.dp,
                    Brush.horizontalGradient(
                        listOf(colors.accentLime.copy(alpha = 0.75f), rank.composeColor.copy(alpha = 0.75f))
                    ),
                    RoundedCornerShape(22.dp)
                )
                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(22.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Computer,
                    contentDescription = "My PC",
                    tint = colors.accentLime,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = compactGpuName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(rank.composeColor.copy(alpha = 0.20f))
                        .border(1.dp, rank.composeColor, RoundedCornerShape(6.dp))
                        .clickable(enabled = onRankClick != null) { onRankClick?.invoke() }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = rank.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = rank.composeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        return
    }

    // Full Asymmetric Telemetry Command Card
    Box(
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(interactionSource, isReducedMotion, targetScale = 0.985f, durationMs = 100)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(colors.surfaceElevated, colors.surface)
                )
            )
            .border(
                1.2.dp,
                Brush.horizontalGradient(
                    listOf(colors.accentLime.copy(alpha = 0.65f), colors.border, rank.composeColor.copy(alpha = 0.55f))
                ),
                RoundedCornerShape(16.dp)
            )
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(104.dp)
                    .background(colors.accentLime)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("my_pc_chip")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = onClick
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.accentLime.copy(alpha = 0.14f))
                                .border(1.dp, colors.accentLime.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Computer,
                                contentDescription = Localization.t("edit_pc_specs", appLanguage),
                                tint = colors.accentLime,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ACTIVE RIG · ${pc.vramGb}GB VRAM",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = compactGpuName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(rank.composeColor.copy(alpha = 0.16f))
                            .border(1.dp, rank.composeColor.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable(enabled = onRankClick != null) { onRankClick?.invoke() }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = "Rig Rank",
                                tint = rank.composeColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = rank.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = rank.composeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.bg.copy(alpha = 0.65f))
                            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable { onClick() }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${pc.resolution} · ${pc.targetFps} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    val isBalanced = pc.presetMode == PresetMode.BALANCED
                    val modeColor = if (isBalanced) colors.accentLime else colors.accentCyan
                    Box(
                        modifier = Modifier
                            .testTag("home_mode_toggle_pill")
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(modeColor.copy(alpha = 0.14f))
                            .border(1.dp, modeColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable { onToggleMode() }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Switch preset mode",
                                tint = modeColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isBalanced) {
                                    Localization.t("mode_balanced_short", appLanguage)
                                } else {
                                    Localization.t("mode_max_fps_short", appLanguage)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = modeColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable { onClick() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = Localization.t("edit_pc_specs", appLanguage),
                            tint = colors.accentLime,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Specs",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentLime,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
