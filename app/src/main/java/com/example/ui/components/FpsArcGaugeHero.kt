package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PresetMode
import com.example.data.model.UserPcConfig
import com.example.engine.CockpitTelemetryEngine
import com.example.engine.RigRank
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.pressScaleEffect
import com.example.util.rememberIsReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FpsArcGaugeHero(
    pc: UserPcConfig,
    onEditSpecs: () -> Unit,
    onRankClick: () -> Unit,
    onToggleMode: () -> Unit,
    onCycleTargetFps: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    isAmbientActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val specsInteraction = remember { MutableInteractionSource() }

    val telemetry = remember(pc) { CockpitTelemetryEngine.computeTelemetry(pc) }
    val rank = remember(pc) { RigRank.calculateRank(pc) }
    val isBalanced = pc.presetMode == PresetMode.BALANCED

    val localizedHeadroom = when (telemetry.headroomStatus) {
        "APEX HEADROOM" -> Localization.t("headroom_apex", appLanguage)
        "TARGET LOCKED" -> Localization.t("headroom_locked", appLanguage)
        else -> Localization.t("headroom_advised", appLanguage)
    }

    val targetAccent = if (isBalanced) colors.accentLime else colors.accentCyan
    val animatedAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = if (isReducedMotion) 0 else 280),
        label = "gauge_accent"
    )

    val initialMountSweep = remember { Animatable(if (isReducedMotion) 1f else 0f) }
    LaunchedEffect(isReducedMotion) {
        if (!isReducedMotion) {
            initialMountSweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = telemetry.gaugeProgress * initialMountSweep.value,
        animationSpec = tween(
            durationMillis = if (isReducedMotion) 0 else 500,
            easing = FastOutSlowInEasing
        ),
        label = "fps_arc_progress"
    )

    val animatedFpsValue by animateIntAsState(
        targetValue = (telemetry.activeProjectedFps * initialMountSweep.value).toInt(),
        animationSpec = tween(
            durationMillis = if (isReducedMotion) 0 else 500,
            easing = FastOutSlowInEasing
        ),
        label = "fps_counter"
    )

    val isLifecycleResumed = com.example.util.rememberIsLifecycleResumed()
    val shouldAnimateGlow = !isReducedMotion && isLifecycleResumed && isAmbientActive
    val glowAlphaState: androidx.compose.runtime.State<Float> = if (!shouldAnimateGlow) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.38f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "gauge_ambient_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.24f,
            targetValue = 0.56f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "gauge_glow_alpha"
        )
    }

    val cardBgBrush = remember(colors.surfaceElevated, colors.surface) {
        Brush.linearGradient(listOf(colors.surfaceElevated, colors.surface))
    }
    val compactGpuName = remember(pc.gpuModel) {
        pc.gpuModel.replace("GeForce ", "").replace("NVIDIA ", "")
    }

    BoxWithConstraints(
        modifier = modifier
            .testTag("fps_arc_gauge_hero")
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBgBrush)
            .border(
                1.2.dp,
                Brush.horizontalGradient(
                    listOf(
                        animatedAccent.copy(alpha = 0.72f),
                        colors.border,
                        rank.composeColor.copy(alpha = 0.55f)
                    )
                ),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        val stackVertically = maxWidth < 300.dp
        val gaugeBoxSize = when {
            maxWidth < 300.dp -> 112.dp
            maxWidth < 350.dp -> 108.dp
            else -> 130.dp
        }

        @Composable
        fun GaugeCircleBlock() {
            Box(
                modifier = Modifier.size(gaugeBoxSize),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val strokePx = 10.dp.toPx()
                            val pad = strokePx / 2f + 6.dp.toPx()
                            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                            val topLeft = Offset(pad, pad)
                            val startAngle = 150f
                            val maxSweep = 240f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerRadius = arcSize.width / 2f
                            val tickInner = outerRadius - 10.dp.toPx()
                            val tickOuter = outerRadius - 6.dp.toPx()
                            val tickStrokeWidth = 1.5.dp.toPx()
                            val tipGlowRadius = 8.dp.toPx()
                            val tipDotRadius = 3.5.dp.toPx()
                            val arcStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                            val sweepBrush = Brush.sweepGradient(
                                colors = listOf(colors.accentCyan, colors.accentLime, animatedAccent),
                                center = center
                            )
                            val radialBaseBrush = Brush.radialGradient(
                                colors = listOf(animatedAccent.copy(alpha = 0.24f), Color.Transparent),
                                center = center,
                                radius = outerRadius
                            )
                            val tickCount = 16
                            val tickPairs = Array(tickCount + 1) { i ->
                                val deg = startAngle + (maxSweep * i / tickCount.toFloat())
                                val rad = deg * (PI / 180.0)
                                val c = cos(rad).toFloat()
                                val s = sin(rad).toFloat()
                                Offset(center.x + tickInner * c, center.y + tickInner * s) to
                                    Offset(center.x + tickOuter * c, center.y + tickOuter * s)
                            }
                            onDrawBehind {
                                val glowAlpha = glowAlphaState.value
                                drawCircle(
                                    brush = radialBaseBrush,
                                    radius = outerRadius,
                                    center = center,
                                    alpha = (glowAlpha * 1.4f).coerceIn(0.25f, 1f)
                                )
                                for (i in 0..tickCount) {
                                    val (p1, p2) = tickPairs[i]
                                    val tickActive = (i / tickCount.toFloat()) <= animatedProgress
                                    drawLine(
                                        color = if (tickActive) animatedAccent.copy(alpha = 0.75f) else colors.border,
                                        start = p1,
                                        end = p2,
                                        strokeWidth = tickStrokeWidth,
                                        cap = StrokeCap.Round
                                    )
                                }
                                drawArc(
                                    color = colors.border.copy(alpha = 0.7f),
                                    startAngle = startAngle,
                                    sweepAngle = maxSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = arcStroke
                                )
                                val activeSweep = (maxSweep * animatedProgress).coerceAtLeast(4f)
                                drawArc(
                                    brush = sweepBrush,
                                    startAngle = startAngle,
                                    sweepAngle = activeSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = arcStroke
                                )
                                val tipRad = (startAngle + activeSweep) * (PI / 180.0)
                                val tipOffset = Offset(
                                    center.x + (outerRadius * cos(tipRad)).toFloat(),
                                    center.y + (outerRadius * sin(tipRad)).toFloat()
                                )
                                drawCircle(
                                    color = animatedAccent.copy(alpha = glowAlpha),
                                    radius = tipGlowRadius,
                                    center = tipOffset
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = tipDotRadius,
                                    center = tipOffset
                                )
                            }
                        }
                )

                // Center Gauge Readout
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        text = "$animatedFpsValue",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = if (gaugeBoxSize < 120.dp) 25.sp else 30.sp,
                        color = colors.text,
                        lineHeight = if (gaugeBoxSize < 120.dp) 27.sp else 32.sp
                    )
                    Text(
                        text = Localization.t("gauge_est_fps", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(animatedAccent.copy(alpha = 0.16f))
                            .border(0.8.dp, animatedAccent, RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+${telemetry.boostPercentDelta}% ${Localization.t("gauge_boost_suffix", appLanguage)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = animatedAccent,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        @Composable
        fun TelemetryControlsBlock(columnModifier: Modifier) {
            Column(
                modifier = columnModifier,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("my_pc_chip")
                            .pressScaleEffect(specsInteraction, isReducedMotion)
                            .clip(RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = specsInteraction,
                                indication = null,
                                onClick = onEditSpecs
                            )
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Computer,
                                contentDescription = "Active Rig",
                                tint = animatedAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = Localization.t("rig_telemetry", appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentCyan,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = compactGpuName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pc.vramGb}GB VRAM · ${pc.resolution}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Rig Rank Crest
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(rank.composeColor.copy(alpha = 0.16f))
                            .border(1.dp, rank.composeColor.copy(alpha = 0.8f), RoundedCornerShape(7.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(7.dp))
                            .clickable(onClick = onRankClick)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = "Rig Rank",
                                tint = rank.composeColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = rank.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = rank.composeColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Headroom status line
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = animatedAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = localizedHeadroom,
                        style = MaterialTheme.typography.labelSmall,
                        color = animatedAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Interactive Control Pills Row (wraps cleanly on 320dp): Mode Toggle + Target FPS Cycle
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("home_mode_toggle_pill")
                            .defaultMinSize(minWidth = 88.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(animatedAccent.copy(alpha = 0.16f))
                            .border(1.dp, animatedAccent, RoundedCornerShape(9.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(9.dp))
                            .clickable(onClick = onToggleMode)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Toggle mode",
                                tint = animatedAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isBalanced) {
                                    Localization.t("mode_balanced_short", appLanguage)
                                } else {
                                    Localization.t("mode_max_fps_short", appLanguage)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = animatedAccent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .testTag("home_target_fps_pill")
                            .defaultMinSize(minWidth = 54.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.bg.copy(alpha = 0.72f))
                            .border(1.dp, colors.border, RoundedCornerShape(9.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(9.dp))
                            .clickable(onClick = onCycleTargetFps)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${pc.targetFps} Hz",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.text,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.bg.copy(alpha = 0.72f))
                            .border(1.dp, colors.border, RoundedCornerShape(9.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(9.dp))
                            .clickable(onClick = onEditSpecs)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = Localization.t("edit_pc_specs", appLanguage),
                            tint = colors.accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GaugeCircleBlock()
                TelemetryControlsBlock(columnModifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (gaugeBoxSize < 120.dp) 10.dp else 14.dp)
            ) {
                GaugeCircleBlock()
                TelemetryControlsBlock(columnModifier = Modifier.weight(1f))
            }
        }
    }
}
