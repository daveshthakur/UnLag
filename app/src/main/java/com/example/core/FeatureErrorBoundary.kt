package com.example.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing

/**
 * Scope passed into every isolated feature so actions and data derivations
 * can be safely guarded and automatically trip the local FeatureErrorBoundary
 * instead of crashing the rest of the app.
 */
@Stable
class FeatureBoundaryScope(
    private val featureKey: String,
    private val onFault: (Throwable) -> Unit
) {
    /**
     * Wraps any user callback/action so an unexpected exception isolates strictly
     * inside this feature boundary and records a sanitized event in DiagnosticsStore.
     */
    fun safeAction(action: () -> Unit): () -> Unit = {
        try {
            action()
        } catch (t: Throwable) {
            DiagnosticsStore.recordThrowable("feature:$featureKey", t)
            onFault(t)
        }
    }

    /**
     * Wraps any typed callback so unexpected runtime errors stay contained.
     */
    fun <T> safeAction(action: (T) -> Unit): (T) -> Unit = { value ->
        try {
            action(value)
        } catch (t: Throwable) {
            DiagnosticsStore.recordThrowable("feature:$featureKey", t)
            onFault(t)
        }
    }

    /**
     * Reports a computation fault directly to this boundary.
     */
    fun reportFault(t: Throwable) {
        DiagnosticsStore.recordThrowable("feature:$featureKey", t)
        onFault(t)
    }
}

/**
 * Isolates a feature behind a recoverable error boundary.
 *
 * - Evaluates `prepareState` inside a guarded try/catch before composing `content`.
 * - Provides `FeatureBoundaryScope` so all interactive handlers inside the feature
 *   catch faults without affecting sibling features.
 * - On any fault (or simulated fault for testing), renders a compact
 *   "This part isn't working, tap to retry" card while the rest of the app stays live.
 */
@Composable
fun <T> FeatureErrorBoundary(
    featureKey: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier,
    prepareState: () -> T,
    content: @Composable FeatureBoundaryScope.(state: T) -> Unit
) {
    var retryGeneration by remember(featureKey) { mutableIntStateOf(0) }
    var caughtFault by remember(featureKey, retryGeneration) { mutableStateOf<Throwable?>(null) }

    val boundaryScope = remember(featureKey, retryGeneration) {
        FeatureBoundaryScope(
            featureKey = featureKey,
            onFault = { fault -> caughtFault = fault }
        )
    }

    if (caughtFault != null) {
        FeatureFaultFallbackCard(
            featureKey = featureKey,
            appLanguage = appLanguage,
            onRetry = {
                caughtFault = null
                retryGeneration += 1
            },
            modifier = modifier
        )
        return
    }

    val preparedResult: Result<T> = remember(featureKey, retryGeneration, prepareState) {
        try {
            Result.success(prepareState())
        } catch (t: Throwable) {
            DiagnosticsStore.recordThrowable("feature:$featureKey", t)
            Result.failure(t)
        }
    }

    preparedResult.fold(
        onSuccess = { state ->
            key(retryGeneration) {
                boundaryScope.content(state)
            }
        },
        onFailure = {
            FeatureFaultFallbackCard(
                featureKey = featureKey,
                appLanguage = appLanguage,
                onRetry = {
                    caughtFault = null
                    retryGeneration += 1
                },
                modifier = modifier
            )
        }
    )
}

/**
 * Convenience overload for features that do not require pre-computed state preparation.
 */
@Composable
fun FeatureErrorBoundary(
    featureKey: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier,
    content: @Composable FeatureBoundaryScope.() -> Unit
) {
    FeatureErrorBoundary(
        featureKey = featureKey,
        appLanguage = appLanguage,
        modifier = modifier,
        prepareState = { Unit },
        content = { _ -> content() }
    )
}

@Composable
fun FeatureFaultFallbackCard(
    featureKey: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .testTag("feature_error_boundary_$featureKey")
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.warningAmber.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onRetry)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = colors.warningAmber,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = Localization.t("feature_error_fallback_title", appLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = Localization.t("retry_btn", appLanguage),
            tint = colors.accentCyan,
            modifier = Modifier.size(18.dp)
        )
    }
}
