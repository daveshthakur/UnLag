package com.example.feature.mywins

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.ui.components.PostCopyDidItHelpCard
import com.example.util.AppLanguage
import com.example.util.Localization

/**
 * Isolated My Wins feature module.
 * Guards post-copy win logging behind FeatureFlags.myWins and FeatureErrorBoundary.
 */
@Composable
fun MyWinsPostCopyFeatureSlot(
    visible: Boolean,
    gameName: String,
    appLanguage: AppLanguage,
    onLogWin: (before: Int?, after: Int?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.myWins || !visible) return

    FeatureErrorBoundary(
        featureKey = "my_wins",
        appLanguage = appLanguage,
        modifier = modifier
    ) {
        PostCopyDidItHelpCard(
            gameTitle = gameName.ifBlank { Localization.t("this_game", appLanguage) },
            appLanguage = appLanguage,
            onLogWin = { before, after ->
                safeAction { onLogWin(before, after) }.invoke()
            },
            onDismiss = safeAction(onDismiss)
        )
    }
}
