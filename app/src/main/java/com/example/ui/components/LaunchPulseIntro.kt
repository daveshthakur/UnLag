package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.pressScaleEffect
import com.example.util.rememberIsReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure, balanced opening stage centered on a compact UnLag circular emblem
 * nested proportionally inside concentric telemetry rings, counter-rotating
 * orbital arcs, and interactive 3D touch-tilt + shockwave pulse feedback.
 */
@Composable
fun LaunchPulseIntro(
    onFinished: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val logoInteraction = remember { MutableInteractionSource() }
    val badgeInteraction = remember { MutableInteractionSource() }
    val enterInteraction = remember { MutableInteractionSource() }

    var isExiting by remember { mutableStateOf(false) }
    var pulseTapCount by remember { mutableIntStateOf(0) }
    val exitProgress = remember { Animatable(0f) }

    // Interactive touch-response animatables (read strictly inside graphicsLayer / drawWithCache)
    val tapPopScale = remember { Animatable(1f) }
    val shockwaveProgress = remember { Animatable(0f) }
    val tiltX = remember { Animatable(0f) } // vertical drag -> X-axis pitch
    val tiltY = remember { Animatable(0f) } // horizontal drag -> Y-axis yaw

    val pulseTierHz = remember(pulseTapCount) {
        when (pulseTapCount % 4) {
            1 -> 120
            2 -> 144
            3 -> 240
            else -> 60
        }
    }

    fun triggerLogoPulse() {
        if (isExiting) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        pulseTapCount += 1
        if (isReducedMotion) return
        scope.launch {
            tapPopScale.snapTo(1.16f)
            tapPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        scope.launch {
            shockwaveProgress.snapTo(0.01f)
            shockwaveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
            shockwaveProgress.snapTo(0f)
        }
    }

    fun triggerEnter() {
        if (isExiting) return
        isExiting = true
        if (isReducedMotion) {
            onFinished()
            return
        }
        scope.launch {
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    // Hold State<Float> references WITHOUT `by` delegation in composition scope
    // so animations execute purely in GPU Layer & Draw phases (0 recompositions).
    val isLifecycleResumed = com.example.util.rememberIsLifecycleResumed()
    val pulseState: State<Float>
    val orbitState: State<Float>
    val counterOrbitState: State<Float>
    val heartbeatState: State<Float>

    if (isReducedMotion || !isLifecycleResumed) {
        pulseState = remember { mutableFloatStateOf(0.45f) }
        orbitState = remember { mutableFloatStateOf(0f) }
        counterOrbitState = remember { mutableFloatStateOf(0f) }
        heartbeatState = remember { mutableFloatStateOf(1.0f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "opening_logo_gpu")

        pulseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_wave"
        )
        orbitState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbital_rotation"
        )
        counterOrbitState = infiniteTransition.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "counter_orbital_rotation"
        )
        heartbeatState = infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 2100
                    1.0f at 0
                    1.045f at 220 using FastOutSlowInEasing
                    0.992f at 420 using FastOutSlowInEasing
                    1.028f at 600 using FastOutSlowInEasing
                    1.0f at 900 using FastOutSlowInEasing
                    1.0f at 2100
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "logo_heartbeat"
        )
    }

    val limeColor = colors.accentLime
    val cyanColor = colors.accentCyan
    val borderColor = colors.border

    BoxWithConstraints(
        modifier = modifier
            .testTag("launch_pulse_intro")
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exitProgress.value
            }
            .background(colors.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isLandscape = maxWidth > maxHeight
        val isShortLandscape = isLandscape && maxHeight < 340.dp
        val isCompactPortrait = !isLandscape && maxHeight < 680.dp

        val stageSize = when {
            isShortLandscape -> 208.dp
            isCompactPortrait -> 236.dp
            else -> 272.dp
        }
        val emblemSize = when {
            isShortLandscape -> 60.dp
            isCompactPortrait -> 66.dp
            else -> 74.dp
        }
        val maxTiltPx = with(density) { 48.dp.toPx() }
        val maxFollowPx = with(density) { 8.dp.toPx() }

        val stageContent: @Composable (Modifier) -> Unit = { stageMod ->
            Box(
                modifier = stageMod
                    .size(stageSize)
                    .testTag("opening_logo_stage")
                    .pointerInput(isReducedMotion) {
                        if (isReducedMotion) return@pointerInput
                        detectDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    tiltX.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                                scope.launch {
                                    tiltY.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            },
                            onDragCancel = {
                                scope.launch { tiltX.animateTo(0f, spring()) }
                                scope.launch { tiltY.animateTo(0f, spring()) }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    val nextY = (tiltY.value + dragAmount.x / maxTiltPx).coerceIn(-1f, 1f)
                                    val nextX = (tiltX.value - dragAmount.y / maxTiltPx).coerceIn(-1f, 1f)
                                    tiltY.snapTo(nextY)
                                    tiltX.snapTo(nextX)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // GPU-cached canvas layer: aura, expanding waves, inner telemetry dial,
                // counter-rotating orbital arcs with comet nodes, & tap shockwave burst.
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = size.minDimension / 2f
                            val emblemRadius = (emblemSize.toPx() / 2f)
                            val startRadius = emblemRadius + 3.dp.toPx()

                            val innerOrbitRadius = (emblemRadius + 16.dp.toPx()).coerceAtMost(maxRadius * 0.56f)
                            val innerOrbitSize = Size(innerOrbitRadius * 2f, innerOrbitRadius * 2f)
                            val innerOrbitTopLeft = Offset(center.x - innerOrbitRadius, center.y - innerOrbitRadius)

                            val outerOrbitRadius = (emblemRadius + 35.dp.toPx()).coerceAtMost(maxRadius * 0.75f)
                            val outerOrbitSize = Size(outerOrbitRadius * 2f, outerOrbitRadius * 2f)
                            val outerOrbitTopLeft = Offset(center.x - outerOrbitRadius, center.y - outerOrbitRadius)

                            val tickInnerR = innerOrbitRadius - 3.dp.toPx()
                            val tickOuterR = innerOrbitRadius + 3.dp.toPx()
                            val tickAnglesRad = (0 until 12).map { idx -> Math.toRadians(idx * 30.0) }

                            val auraBrush = Brush.radialGradient(
                                colors = listOf(
                                    limeColor.copy(alpha = 0.22f),
                                    cyanColor.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = maxRadius
                            )
                            val trackStroke = Stroke(width = 1.dp.toPx())
                            val tickStroke = 1.2.dp.toPx()
                            val pulseStrokePrimary = Stroke(width = 1.8.dp.toPx())
                            val pulseStrokeSecondary = Stroke(width = 1.2.dp.toPx())
                            val shockwaveStroke = Stroke(width = 3.dp.toPx())
                            val orbitStrokeInner = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            val orbitStrokeOuter = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                            val nodeRadius = 3.5.dp.toPx()
                            val haloRadius = 7.dp.toPx()

                            onDrawBehind {
                                // 1. Subtle interactive spotlight shift + ambient radial glow
                                val glowShift = Offset(
                                    x = center.x + tiltY.value * maxFollowPx * 1.4f,
                                    y = center.y - tiltX.value * maxFollowPx * 1.4f
                                )
                                drawCircle(
                                    brush = auraBrush,
                                    radius = maxRadius,
                                    center = glowShift
                                )

                                // 2. Dual staggered expanding pulse waves starting cleanly off emblem rim
                                val p1 = pulseState.value
                                val p2 = (p1 + 0.5f) % 1f

                                val r1 = startRadius + (maxRadius - startRadius) * p1
                                drawCircle(
                                    color = limeColor.copy(alpha = ((1f - p1) * 0.52f).coerceIn(0f, 1f)),
                                    radius = r1,
                                    center = center,
                                    style = pulseStrokePrimary
                                )

                                val r2 = startRadius + (maxRadius - startRadius) * p2
                                drawCircle(
                                    color = cyanColor.copy(alpha = ((1f - p2) * 0.36f).coerceIn(0f, 1f)),
                                    radius = r2,
                                    center = center,
                                    style = pulseStrokeSecondary
                                )

                                // 3. Interactive shockwave burst triggered on emblem tap
                                val sw = shockwaveProgress.value
                                if (sw > 0f) {
                                    val swRadius = startRadius + (maxRadius - startRadius) * sw
                                    val swAlpha = ((1f - sw) * 0.90f).coerceIn(0f, 1f)
                                    drawCircle(
                                        color = if (pulseTapCount % 2 == 0) limeColor.copy(alpha = swAlpha)
                                        else cyanColor.copy(alpha = swAlpha),
                                        radius = swRadius,
                                        center = center,
                                        style = shockwaveStroke
                                    )
                                }

                                // 4. Inner precision telemetry ring + 12 radial ticks (counter-rotating)
                                val innerAngle = counterOrbitState.value
                                drawArc(
                                    color = borderColor.copy(alpha = 0.38f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = innerOrbitTopLeft,
                                    size = innerOrbitSize,
                                    style = trackStroke
                                )
                                tickAnglesRad.forEach { baseRad ->
                                    val rad = baseRad + Math.toRadians(innerAngle.toDouble() * 0.35)
                                    val cosA = cos(rad).toFloat()
                                    val sinA = sin(rad).toFloat()
                                    drawLine(
                                        color = cyanColor.copy(alpha = 0.35f),
                                        start = Offset(center.x + tickInnerR * cosA, center.y + tickInnerR * sinA),
                                        end = Offset(center.x + tickOuterR * cosA, center.y + tickOuterR * sinA),
                                        strokeWidth = tickStroke
                                    )
                                }
                                drawArc(
                                    color = cyanColor.copy(alpha = 0.85f),
                                    startAngle = innerAngle,
                                    sweepAngle = 64f,
                                    useCenter = false,
                                    topLeft = innerOrbitTopLeft,
                                    size = innerOrbitSize,
                                    style = orbitStrokeInner
                                )
                                drawArc(
                                    color = limeColor.copy(alpha = 0.72f),
                                    startAngle = innerAngle + 180f,
                                    sweepAngle = 42f,
                                    useCenter = false,
                                    topLeft = innerOrbitTopLeft,
                                    size = innerOrbitSize,
                                    style = orbitStrokeInner
                                )

                                // 5. Outer orbital track + glowing arcs & orbiting comet nodes
                                val outerAngle = orbitState.value + (tiltY.value * 24f)
                                drawArc(
                                    color = borderColor.copy(alpha = 0.45f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = outerOrbitTopLeft,
                                    size = outerOrbitSize,
                                    style = trackStroke
                                )
                                drawArc(
                                    color = limeColor,
                                    startAngle = outerAngle,
                                    sweepAngle = 86f,
                                    useCenter = false,
                                    topLeft = outerOrbitTopLeft,
                                    size = outerOrbitSize,
                                    style = orbitStrokeOuter
                                )
                                drawArc(
                                    color = cyanColor,
                                    startAngle = outerAngle + 180f,
                                    sweepAngle = 58f,
                                    useCenter = false,
                                    topLeft = outerOrbitTopLeft,
                                    size = outerOrbitSize,
                                    style = orbitStrokeInner
                                )

                                // Glowing comet nodes riding the leading tips of the outer arcs
                                val limeTipRad = Math.toRadians((outerAngle + 86f).toDouble())
                                val limeTip = Offset(
                                    x = center.x + outerOrbitRadius * cos(limeTipRad).toFloat(),
                                    y = center.y + outerOrbitRadius * sin(limeTipRad).toFloat()
                                )
                                drawCircle(color = limeColor.copy(alpha = 0.28f), radius = haloRadius, center = limeTip)
                                drawCircle(color = limeColor, radius = nodeRadius, center = limeTip)

                                val cyanTipRad = Math.toRadians((outerAngle + 238f).toDouble())
                                val cyanTip = Offset(
                                    x = center.x + outerOrbitRadius * cos(cyanTipRad).toFloat(),
                                    y = center.y + outerOrbitRadius * sin(cyanTipRad).toFloat()
                                )
                                drawCircle(color = cyanColor.copy(alpha = 0.28f), radius = haloRadius, center = cyanTip)
                                drawCircle(color = cyanColor, radius = nodeRadius * 0.85f, center = cyanTip)
                            }
                        }
                )

                // Compact, balanced Circular UnLag Emblem (concentric with every ring + interactive 3D tilt)
                val emblemBorderBrush = remember(limeColor, cyanColor) {
                    Brush.sweepGradient(listOf(limeColor, cyanColor, limeColor))
                }
                Box(
                    modifier = Modifier
                        .size(emblemSize)
                        .testTag("opening_logo_emblem")
                        .graphicsLayer {
                            val s = heartbeatState.value * tapPopScale.value * (1f + exitProgress.value * 0.14f)
                            scaleX = s
                            scaleY = s
                            rotationX = tiltX.value * 16f
                            rotationY = tiltY.value * 16f
                            translationX = tiltY.value * maxFollowPx
                            translationY = -tiltX.value * maxFollowPx
                            cameraDistance = 14f * density.density
                        }
                        .clip(CircleShape)
                        .border(1.8.dp, emblemBorderBrush, CircleShape)
                        .accessibleFocusRing(colors.focusRing, CircleShape)
                        .clickable(
                            interactionSource = logoInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = ::triggerLogoPulse
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.unlag_logo_launcher),
                        contentDescription = Localization.t("intro_logo_cd", appLanguage),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.12f
                                scaleY = 1.12f
                            },
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        val ctaChrome: @Composable (Modifier) -> Unit = { colMod ->
            Column(
                modifier = colMod,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 4.dp else 6.dp)
            ) {
                Text(
                    text = "UNLAG",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.text,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 5.sp,
                    fontSize = if (isCompactPortrait) 25.sp else 29.sp
                )

                Text(
                    text = Localization.t("intro_tagline", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    fontSize = 11.sp
                )

                // Interactive live telemetry badge reflecting emblem taps & tilt
                val activeBoostColor = if (pulseTapCount == 0) colors.textMuted else if (pulseTapCount % 2 == 1) limeColor else cyanColor
                Box(
                    modifier = Modifier
                        .testTag("intro_pulse_telemetry_badge")
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (pulseTapCount == 0) colors.surfaceElevated.copy(alpha = 0.72f)
                            else activeBoostColor.copy(alpha = 0.14f)
                        )
                        .border(
                            1.dp,
                            if (pulseTapCount == 0) colors.border else activeBoostColor.copy(alpha = 0.55f),
                            RoundedCornerShape(50)
                        )
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(50))
                        .clickable(
                            interactionSource = badgeInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = ::triggerLogoPulse
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    AnimatedContent(
                        targetState = pulseTapCount,
                        transitionSpec = {
                            if (isReducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                            }
                        },
                        label = "intro_pulse_telemetry"
                    ) { taps ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = activeBoostColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (taps == 0) {
                                    Localization.t("intro_tap_pulse_hint", appLanguage)
                                } else {
                                    Localization.t("intro_pulse_active_fmt", appLanguage, pulseTierHz, taps)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = activeBoostColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactPortrait) 6.dp else 10.dp))

                Button(
                    onClick = ::triggerEnter,
                    interactionSource = enterInteraction,
                    modifier = Modifier
                        .testTag("enter_app_button")
                        .defaultMinSize(minWidth = 204.dp, minHeight = 52.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(26.dp))
                        .pressScaleEffect(enterInteraction, isReducedMotion, targetScale = 0.96f, durationMs = 100),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = Localization.t("intro_enter", appLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                stageContent(Modifier)
                ctaChrome(Modifier.padding(horizontal = 16.dp))
            }
        } else {
            // DEAD-CENTER STAGE: Logo + Concentric Telemetry Rings share exact (0, 0) center
            stageContent(Modifier.align(Alignment.Center))

            // LOWER MINIMAL CHROME: Anchored independently at bottom so logo remains dead-center
            ctaChrome(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = 24.dp,
                        vertical = if (isCompactPortrait) 12.dp else 28.dp
                    )
            )
        }
    }
}

