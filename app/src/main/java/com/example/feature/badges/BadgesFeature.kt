package com.example.feature.badges

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.store.AppAction
import com.example.store.BadgesSlice
import com.example.ui.components.ProfileBadgesSheet
import com.example.util.AppLanguage

/**
 * Isolated Badges & Rig Profile feature module.
 * Lazy-loaded strictly when `slice.isProfileSheetOpen == true` and wrapped in FeatureErrorBoundary.
 */
@Composable
fun BadgesFeatureOverlay(
    slice: BadgesSlice,
    appLanguage: AppLanguage,
    onAction: (AppAction) -> Unit,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.badges || !slice.isProfileSheetOpen) return

    FeatureErrorBoundary(
        featureKey = "badges",
        appLanguage = appLanguage,
        modifier = modifier
    ) {
        ProfileBadgesSheet(
            pc = slice.pcConfig,
            appLanguage = appLanguage,
            unlockedBadges = slice.unlockedBadges,
            winsSummary = slice.winsSummary,
            accountDisplayName = slice.accountDisplayName,
            accountEmail = slice.accountEmail,
            cloudSyncStatus = slice.cloudSyncStatus,
            onSignOut = onSignOut?.let { signOutFn ->
                safeAction {
                    onAction(AppAction.SetProfileBadgesOpen(false))
                    signOutFn()
                }
            },
            onDismiss = safeAction {
                onAction(AppAction.SetProfileBadgesOpen(false))
            }
        )
    }
}
