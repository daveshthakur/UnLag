package com.example.feature.tunedial

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.ui.components.TuneDial
import com.example.ui.components.TunePosition
import com.example.util.AppLanguage

/**
 * Throttle helper for Tune Dial position changes and haptic ticks so rapid scrubbing
 * never floods the rule engine or haptic actuator.
 */
class TuneDialThrottle(
    private val minIntervalMs: Long = 60L,
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var lastTriggerMs: Long = 0L

    fun shouldAllow(): Boolean {
        val now = clockMs()
        if (lastTriggerMs == 0L || now - lastTriggerMs >= minIntervalMs) {
            lastTriggerMs = now
            return true
        }
        return false
    }

    fun reset() {
        lastTriggerMs = 0L
    }
}

/**
 * Isolated Tune Dial feature module.
 * Throttles rapid position changes, enforces FeatureFlags.tuneDial, and wraps in FeatureErrorBoundary.
 */
@Composable
fun TuneDialFeatureSlot(
    selectedPosition: TunePosition,
    onPositionSelected: (TunePosition) -> Unit,
    appLanguage: AppLanguage,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.tuneDial) return

    val dispatchThrottle = remember { TuneDialThrottle(minIntervalMs = 55L) }

    FeatureErrorBoundary(
        featureKey = "tune_dial",
        appLanguage = appLanguage,
        modifier = modifier
    ) {
        val guardedSelect = safeAction<TunePosition> { target ->
            if (target != selectedPosition && dispatchThrottle.shouldAllow()) {
                onPositionSelected(target)
            }
        }
        TuneDial(
            selectedPosition = selectedPosition,
            onPositionSelected = guardedSelect,
            appLanguage = appLanguage,
            modifier = modifier
        )
    }
}
