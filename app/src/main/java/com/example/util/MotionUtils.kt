package com.example.util

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Checks system-level animator duration scale to respect prefers-reduced-motion.
 */
@Composable
fun rememberIsReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
            scale == 0f
        } catch (e: Exception) {
            false
        }
    }
}

/**
 * Visible focus indicator for keyboard (Tab) and D-pad navigation.
 */
fun Modifier.accessibleFocusRing(
    focusColor: Color,
    shape: Shape = RoundedCornerShape(10.dp),
    includeFocusable: Boolean = false
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { isFocused = it.isFocused }
        .then(if (includeFocusable) Modifier.focusable() else Modifier)
        .then(
            if (isFocused) {
                Modifier.border(2.dp, focusColor, shape)
            } else {
                Modifier
            }
        )
}

/**
 * Observes Lifecycle RESUMED state with automatic cleanup on dispose so ambient/infinite
 * animations never burn CPU/GPU frames while backgrounded or off-screen.
 */
@Composable
fun rememberIsLifecycleResumed(): Boolean {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        )
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return isResumed
}

/**
 * Opacity-only skeleton pulse respecting reduced motion and active lifecycle visibility.
 */
@Composable
fun rememberSkeletonAlpha(isReducedMotion: Boolean = rememberIsReducedMotion()): Float {
    val isResumed = rememberIsLifecycleResumed()
    if (isReducedMotion || !isResumed) {
        val staticAlpha = remember { mutableFloatStateOf(0.55f) }
        return staticAlpha.floatValue
    }
    val infiniteTransition = rememberInfiniteTransition(label = "skeleton_opacity")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    return alpha
}

/**
 * Button press scale to 0.97 on press (100ms ease-out).
 */
@Composable
fun Modifier.pressScaleEffect(
    interactionSource: MutableInteractionSource,
    isReducedMotion: Boolean = rememberIsReducedMotion(),
    targetScale: Float = 0.97f,
    durationMs: Int = 100
): Modifier {
    if (isReducedMotion) return this

    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) targetScale else 1.0f,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "press_scale"
    )

    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Animated integer count up once over 400ms.
 */
@Composable
fun animateIntCountUp(
    targetValue: Int,
    isReducedMotion: Boolean = rememberIsReducedMotion(),
    durationMs: Int = 400
): Int {
    if (isReducedMotion) return targetValue

    val animatable = remember(targetValue) { Animatable(0f) }

    LaunchedEffect(targetValue) {
        animatable.snapTo(0f)
        animatable.animateTo(
            targetValue = targetValue.toFloat(),
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        )
    }

    return animatable.value.toInt()
}
