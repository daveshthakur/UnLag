package com.example.feature.rigrank

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.store.AppAction
import com.example.store.RigRankSlice
import com.example.ui.components.RigRankRevealDialog
import com.example.util.AppLanguage

/**
 * Isolated Rig Rank feature module.
 * Reads only RigRankSlice from the shared store and dispatches typed AppAction intents.
 */
@Composable
fun RigRankFeatureOverlay(
    slice: RigRankSlice,
    appLanguage: AppLanguage,
    onAction: (AppAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.rigRank) return
    val rank = slice.revealedRank ?: return

    FeatureErrorBoundary(
        featureKey = "rig_rank",
        appLanguage = appLanguage,
        modifier = modifier
    ) {
        RigRankRevealDialog(
            rank = rank,
            pc = slice.pcConfig,
            appLanguage = appLanguage,
            onDismiss = safeAction { onAction(AppAction.DismissRankReveal) }
        )
    }
}
