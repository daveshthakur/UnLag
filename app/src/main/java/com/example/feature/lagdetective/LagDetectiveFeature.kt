package com.example.feature.lagdetective

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.store.AppAction
import com.example.store.LagDetectiveSlice
import com.example.ui.components.LagDiagnosisSheet
import com.example.util.AppLanguage

/**
 * Isolated Lag Detective feature module.
 * - Lazy-loaded strictly when `slice.isOpen == true`.
 * - Automatically aborts any in-flight Gemini request when the sheet closes or unmounts.
 * - Wrapped in FeatureErrorBoundary and gated by FeatureFlags.lagDetective.
 */
@Composable
fun LagDetectiveFeatureOverlay(
    slice: LagDetectiveSlice,
    appLanguage: AppLanguage,
    onAction: (AppAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.lagDetective || !slice.isOpen) return
    val game = slice.game ?: return

    DisposableEffect(game.id) {
        onDispose {
            onAction(AppAction.CancelActiveDiagnosis)
        }
    }

    FeatureErrorBoundary(
        featureKey = "lag_detective",
        appLanguage = appLanguage,
        modifier = modifier
    ) {
        LagDiagnosisSheet(
            game = game,
            pc = slice.pcConfig,
            appLanguage = appLanguage,
            diagnosisState = slice.diagnosisState,
            selectedSymptoms = slice.selectedSymptoms,
            onToggleSymptom = safeAction { symptom ->
                onAction(AppAction.ToggleSymptom(symptom))
            },
            onRunDiagnosis = safeAction { followUps ->
                onAction(AppAction.RunDiagnosis(followUps))
            },
            onRunOfflineFallback = safeAction { followUps ->
                onAction(AppAction.RunOfflineDiagnosis(followUps))
            },
            aiQuotaStatus = slice.aiQuotaStatus,
            onDismiss = safeAction {
                onAction(AppAction.CancelActiveDiagnosis)
                onAction(AppAction.SetLagDetectiveOpen(false))
            }
        )
    }
}
