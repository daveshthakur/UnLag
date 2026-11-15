package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.pressScaleEffect
import com.example.util.rememberIsReducedMotion
import kotlinx.coroutines.launch

/**
 * Pure, elements-limited opening page centered strictly on the GPU-animated
 * UnLag controller-pulse emblem. Reads animation states strictly inside
 * graphicsLayer / drawWithCache blocks to eliminate Compose recompositions
 * and keep frame pacing silky smooth.
 */
@Composable
fun LaunchPulseIntro(
    onFinished: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val scope = rememberCoroutineScope()
    val logoInteraction = remember { MutableInteractionSource() }
    val enterInteraction = remember { MutableInteractionSource() }

    var isExiting by remember { mutableStateOf(false) }
    val exitProgress = remember { Animatable(0f) }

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
    val pulseState: State<Float>
    val orbitState: State<Float>
    val heartbeatState: State<Float>

    if (isReducedMotion) {
        pulseState = remember { mutableFloatStateOf(0.45f) }
        orbitState = remember { mutableFloatStateOf(0f) }
        heartbeatState = remember { mutableFloatStateOf(1.0f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "opening_logo_gpu")

        pulseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_wave"
        )
        orbitState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbital_rotation"
        )
        heartbeatState = infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 2000
                    1.0f at 0
                    1.06f at 210 using FastOutSlowInEasing
                    0.99f at 410 using FastOutSlowInEasing
                    1.035f at 580 using FastOutSlowInEasing
                    1.0f at 860 using FastOutSlowInEasing
                    1.0f at 2000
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
        val isCompactPortrait = !isLandscape && maxHeight < 520.dp

        val stageContent: @Composable (Modifier) -> Unit = { stageMod ->
            Box(
                modifier = stageMod
                    .size(if (isShortLandscape) 210.dp else 264.dp)
                    .testTag("opening_logo_stage"),
                contentAlignment = Alignment.Center
            ) {
                // GPU-cached canvas layer for aura, staggered pulse rings & rotating orbital arc
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = size.minDimension / 2f
                            val startRadius = 60.dp.toPx().coerceAtMost(maxRadius * 0.55f)
                            val orbitRadius = 80.dp.toPx().coerceAtMost(maxRadius * 0.72f)
                            val orbitSize = Size(orbitRadius * 2f, orbitRadius * 2f)
                            val orbitTopLeft = Offset(center.x - orbitRadius, center.y - orbitRadius)

                            val auraBrush = Brush.radialGradient(
                                colors = listOf(
                                    limeColor.copy(alpha = 0.20f),
                                    cyanColor.copy(alpha = 0.06f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = maxRadius
                            )
                            val trackStroke = Stroke(width = 1.dp.toPx())
                            val pulseStrokePrimary = Stroke(width = 2.dp.toPx())
                            val pulseStrokeSecondary = Stroke(width = 1.4.dp.toPx())
                            val orbitStrokePrimary = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                            val orbitStrokeSecondary = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)

                            onDrawBehind {
                                // 1. Static cached ambient radial glow
                                drawCircle(
                                    brush = auraBrush,
                                    radius = maxRadius,
                                    center = center
                                )

                                // 2. Dual staggered expanding pulse rings
                                val p1 = pulseState.value
                                val p2 = (p1 + 0.5f) % 1f

                                val r1 = startRadius + (maxRadius - startRadius) * p1
                                drawCircle(
                                    color = limeColor.copy(alpha = ((1f - p1) * 0.60f).coerceIn(0f, 1f)),
                                    radius = r1,
                                    center = center,
                                    style = pulseStrokePrimary
                                )

                                val r2 = startRadius + (maxRadius - startRadius) * p2
                                drawCircle(
                                    color = cyanColor.copy(alpha = ((1f - p2) * 0.42f).coerceIn(0f, 1f)),
                                    radius = r2,
                                    center = center,
                                    style = pulseStrokeSecondary
                                )

                                // 3. Precision rotating orbital ring around exact logo center
                                val angle = orbitState.value
                                drawArc(
                                    color = borderColor.copy(alpha = 0.5f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = orbitTopLeft,
                                    size = orbitSize,
                                    style = trackStroke
                                )
                                drawArc(
                                    color = limeColor,
                                    startAngle = angle,
                                    sweepAngle = 82f,
                                    useCenter = false,
                                    topLeft = orbitTopLeft,
                                    size = orbitSize,
                                    style = orbitStrokePrimary
                                )
                                drawArc(
                                    color = cyanColor,
                                    startAngle = angle + 180f,
                                    sweepAngle = 54f,
                                    useCenter = false,
                                    topLeft = orbitTopLeft,
                                    size = orbitSize,
                                    style = orbitStrokeSecondary
                                )
                            }
                        }
                )

                // Centered Hero UnLag Logo Emblem (GPU scale transform only)
                Box(
                    modifier = Modifier
                        .size(if (isShortLandscape) 96.dp else 116.dp)
                        .testTag("opening_logo_emblem")
                        .graphicsLayer {
                            val s = heartbeatState.value * (1f + exitProgress.value * 0.14f)
                            scaleX = s
                            scaleY = s
                        }
                        .clip(RoundedCornerShape(30.dp))
                        .border(2.2.dp, limeColor, RoundedCornerShape(30.dp))
                        .clickable(
                            interactionSource = logoInteraction,
                            indication = null,
                            onClick = ::triggerEnter
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.unlag_logo_launcher),
                        contentDescription = Localization.t("intro_logo_cd", appLanguage),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.28f
                                scaleY = 1.28f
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
                    fontSize = if (isCompactPortrait) 26.sp else 30.sp
                )

                Text(
                    text = Localization.t("intro_tagline", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(if (isCompactPortrait) 8.dp else 14.dp))

                Button(
                    onClick = ::triggerEnter,
                    interactionSource = enterInteraction,
                    modifier = Modifier
                        .testTag("enter_app_button")
                        .defaultMinSize(minWidth = 204.dp, minHeight = 52.dp)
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
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                stageContent(Modifier)
                ctaChrome(Modifier.padding(horizontal = 16.dp))
            }
        } else {
            // DEAD-CENTER STAGE: Logo + Rings + Orbital Arc share exact (0, 0) center
            stageContent(Modifier.align(Alignment.Center))

            // LOWER MINIMAL CHROME: Anchored independently at bottom so logo remains dead-center
            ctaChrome(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = 24.dp,
                        vertical = if (isCompactPortrait) 14.dp else 34.dp
                    )
            )
        }
    }
}
