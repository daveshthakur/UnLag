package com.example.feature.sharecard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.engine.RigRank
import com.example.store.AppAction
import com.example.store.ShareCardSlice
import com.example.ui.components.ShareCardDialog
import com.example.util.AppLanguage

/**
 * Isolated Share Card feature module.
 * Lazy-loaded strictly when `slice.isOpen == true` so canvas/bitmap work never allocates offscreen.
 */
@Composable
fun ShareCardFeatureOverlay(
    slice: ShareCardSlice,
    appLanguage: AppLanguage,
    onAction: (AppAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.shareCard || !slice.isOpen) return
    val game = slice.game ?: return
    val preset = slice.presetResult ?: return

    val prepareRank = remember(slice.pcConfig) {
        { RigRank.calculateRank(slice.pcConfig) }
    }

    FeatureErrorBoundary(
        featureKey = "share_card",
        appLanguage = appLanguage,
        modifier = modifier,
        prepareState = prepareRank
    ) { rank ->
        ShareCardDialog(
            game = game,
            pc = slice.pcConfig,
            preset = preset,
            rank = rank,
            appLanguage = appLanguage,
            onShareOrSaveCompleted = safeAction { message ->
                onAction(AppAction.CompleteShareCard(message))
            },
            onDismiss = safeAction {
                onAction(AppAction.SetShareCardOpen(false))
            }
        )
    }
}
