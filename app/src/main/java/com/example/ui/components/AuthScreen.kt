package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.util.AppConfig
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.rememberIsLifecycleResumed
import com.example.util.rememberIsReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive "Cockpit Ignition" Google Sign-In / Sign-Up Gate.
 * Users can press-and-hold the central Ignition Reactor ring (~0.75s with progressive haptics
 * and live HUD subsystem ticks) OR tap the accessible "Continue with Google" CTA directly.
 */
@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onContinueWithGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptic = LocalHapticFeedback.current
    val isReducedMotion = rememberIsReducedMotion()
    val isLifecycleResumed = rememberIsLifecycleResumed()
    val scope = rememberCoroutineScope()

    val ignitionProgress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var triggeredByHold by remember { mutableStateOf(false) }

    // Reset reactor cleanly if loading finishes (e.g. cancelled Google sheet or error)
    LaunchedEffect(isLoading) {
        if (!isLoading && triggeredByHold) {
            triggeredByHold = false
            ignitionProgress.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        }
    }

    // Drive smooth ignition spin-up with progressive haptic milestones while holding
    LaunchedEffect(isHolding, isLoading) {
        if (isHolding && !isLoading) {
            var milestone1 = false
            var milestone2 = false
            val targetDuration = if (isReducedMotion) 180 else 720
            ignitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = targetDuration, easing = FastOutSlowInEasing)
            ) {
                if (!milestone1 && value >= 0.28f) {
                    milestone1 = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (!milestone2 && value >= 0.68f) {
                    milestone2 = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            if (ignitionProgress.value >= 0.99f && !isLoading) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                triggeredByHold = true
                isHolding = false
                onContinueWithGoogle()
            }
        } else if (!isHolding && !isLoading && ignitionProgress.value > 0f && !triggeredByHold) {
            ignitionProgress.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        }
    }

    // Ambient idle radar sweep (paused cleanly when backgrounded or reduced motion)
    val idlePulseState = if (isReducedMotion || !isLifecycleResumed) {
        remember { mutableFloatStateOf(0.5f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "cockpit_ignition_idle")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ignition_sweep"
        )
    }

    val effectiveProgress = if (isLoading) 1f else ignitionProgress.value
    val percentInt = (effectiveProgress * 100f).toInt().coerceIn(0, 100)
    val statusBadgeText = when {
        isLoading -> Localization.t("auth_hud_authenticating", appLanguage)
        isHolding -> Localization.t("auth_hud_charging", appLanguage, percentInt)
        !errorMessage.isNullOrBlank() -> Localization.t("auth_hud_retry_ready", appLanguage)
        else -> Localization.t("auth_hud_standby", appLanguage)
    }

    val reactorCd = Localization.t("auth_reactor_cd", appLanguage)

    Box(
        modifier = modifier
            .testTag("auth_screen")
            .fillMaxSize()
            .background(colors.bg)
            .drawWithCache {
                val bgRadial = Brush.radialGradient(
                    colors = listOf(
                        colors.accentLime.copy(alpha = 0.08f),
                        colors.accentCyan.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.28f),
                    radius = size.width * 0.85f
                )
                val gridColor = colors.border.copy(alpha = 0.24f)
                val gridStep = 36.dp.toPx()
                onDrawBehind {
                    drawRect(brush = bgRadial)
                    var x = 0f
                    while (x <= size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7f)
                        x += gridStep
                    }
                    var y = 0f
                    while (y <= size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7f)
                        y += gridStep
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Tactical Telemetry Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface.copy(alpha = 0.92f))
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !errorMessage.isNullOrBlank() -> colors.dangerCoral
                                    isLoading || isHolding -> colors.accentLime
                                    else -> colors.accentCyan
                                }
                            )
                    )
                    Text(
                        text = statusBadgeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isHolding || isLoading) colors.accentLime else colors.accentCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "85+ PC GAMES",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMuted
                )
            }

            // Title & Cockpit Briefing
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = Localization.t("auth_gate_title", appLanguage),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.text,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = Localization.t("auth_gate_subtitle", appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }

            // Interactive Hold-to-Boot Ignition Reactor
            Box(
                modifier = Modifier
                    .testTag("cockpit_ignition_reactor")
                    .size(196.dp)
                    .semantics {
                        contentDescription = reactorCd
                        role = Role.Button
                    }
                    .pointerInput(isLoading) {
                        detectTapGestures(
                            onPress = {
                                if (!isLoading) {
                                    isHolding = true
                                    tryAwaitRelease()
                                    isHolding = false
                                }
                            },
                            onTap = {
                                if (!isLoading) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        ignitionProgress.animateTo(0.22f, tween(90))
                                        ignitionProgress.animateTo(0f, tween(180))
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 1f + (effectiveProgress * 0.045f)
                            scaleX = scale
                            scaleY = scale
                        }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f - 8.dp.toPx()
                    val strokePx = 7.dp.toPx()
                    val arcTopLeft = Offset(center.x - outerR, center.y - outerR)
                    val arcSize = Size(outerR * 2f, outerR * 2f)

                    // Outer ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.accentLime.copy(alpha = 0.14f + effectiveProgress * 0.24f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = outerR + 8.dp.toPx()
                        ),
                        radius = outerR + 8.dp.toPx(),
                        center = center
                    )

                    // 24 tactical perimeter ticks
                    val ticks = 24
                    for (i in 0 until ticks) {
                        val frac = i / ticks.toFloat()
                        val angleRad = (-90.0 + frac * 360.0) * (PI / 180.0)
                        val inner = outerR - 14.dp.toPx()
                        val outer = outerR - 8.dp.toPx()
                        val active = frac <= effectiveProgress
                        drawLine(
                            color = if (active) colors.accentLime else colors.border.copy(alpha = 0.7f),
                            start = Offset(
                                center.x + (inner * cos(angleRad)).toFloat(),
                                center.y + (inner * sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (outer * cos(angleRad)).toFloat(),
                                center.y + (outer * sin(angleRad)).toFloat()
                            ),
                            strokeWidth = if (active) 2.2.dp.toPx() else 1.3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Base ring track
                    drawArc(
                        color = colors.border.copy(alpha = 0.65f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Subtle rotating idle scanner arc when standby
                    if (effectiveProgress < 0.02f && !isReducedMotion) {
                        val sweepStart = -90f + idlePulseState.value * 360f
                        drawArc(
                            color = colors.accentCyan.copy(alpha = 0.55f),
                            startAngle = sweepStart,
                            sweepAngle = 56f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx * 0.75f, cap = StrokeCap.Round)
                        )
                    }

                    // Active Hold-to-Boot Power Arc
                    if (effectiveProgress > 0.01f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    colors.accentCyan,
                                    colors.accentLime,
                                    colors.accentVolt,
                                    colors.accentLime
                                ),
                                center = center
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * effectiveProgress,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                // Inner Core Badge
                Column(
                    modifier = Modifier
                        .size(128.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(
                            1.5.dp,
                            if (isHolding || isLoading) colors.accentLime else colors.border,
                            CircleShape
                        )
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(34.dp),
                            strokeWidth = 3.dp,
                            color = colors.accentLime
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "SYNC",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = colors.accentLime
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.unlag_logo_mark),
                            contentDescription = AppConfig.APP_NAME,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isHolding) "$percentInt%" else Localization.t("auth_hold_to_boot", appLanguage),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (isHolding) 15.sp else 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isHolding) colors.accentLime else colors.accentCyan,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            // Live Subsystem Boot Checklist Card (lights up dynamically while holding)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IgnitionTelemetryRow(
                        label = Localization.t("auth_feat_rig_title", appLanguage),
                        detail = Localization.t("auth_feat_rig_desc", appLanguage),
                        isEngaged = effectiveProgress >= 0.25f || isLoading,
                        accent = colors.accentLime
                    )
                    IgnitionTelemetryRow(
                        label = Localization.t("auth_feat_menus_title", appLanguage),
                        detail = Localization.t("auth_feat_menus_desc", appLanguage),
                        isEngaged = effectiveProgress >= 0.60f || isLoading,
                        accent = colors.accentCyan
                    )
                    IgnitionTelemetryRow(
                        label = Localization.t("auth_feat_sync_title", appLanguage),
                        detail = Localization.t("auth_feat_sync_desc", appLanguage),
                        isEngaged = effectiveProgress >= 0.90f || isLoading,
                        accent = colors.accentViolet
                    )
                }
            }

            // Inline Error Banner (only on non-cancellation failures)
            if (!errorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .testTag("auth_error_banner")
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.dangerCoral.copy(alpha = 0.12f))
                        .border(1.dp, colors.dangerCoral.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = colors.dangerCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text,
                        lineHeight = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Accessible Direct 1-Tap Google Sign-In CTA
            Button(
                onClick = onContinueWithGoogle,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentLime,
                    contentColor = colors.onAccent,
                    disabledContainerColor = colors.accentLime.copy(alpha = 0.55f),
                    disabledContentColor = colors.onAccent.copy(alpha = 0.8f)
                ),
                modifier = Modifier
                    .testTag("google_sign_in_button")
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(14.dp))
            ) {
                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = colors.onAccent
                        )
                        Text(
                            text = Localization.t("auth_signing_in", appLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = Localization.t("auth_continue_google", appLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Security Footnote
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = Localization.t("auth_privacy_note", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun IgnitionTelemetryRow(
    label: String,
    detail: String,
    isEngaged: Boolean,
    accent: Color
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isEngaged) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isEngaged) accent else colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isEngaged) accent else colors.text,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
