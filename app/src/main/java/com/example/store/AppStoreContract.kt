package com.example.store

import com.example.core.DiagnosticEvent
import com.example.data.model.Badge
import com.example.data.model.CommunityFeedback
import com.example.data.model.Game
import com.example.data.model.RecommendedPresetResult
import com.example.data.model.UserPcConfig
import com.example.data.repository.AiQuotaStatus
import com.example.data.repository.WinsSummary
import com.example.engine.RigRank
import com.example.ui.DiagnosisUiState
import com.example.ui.components.TunePosition
import com.example.ui.theme.AppThemeMode
import com.example.util.AppLanguage

/**
 * Single shared immutable store shape through which all isolated feature modules communicate.
 * No feature module reads or writes another feature's repository/storage directly.
 */
data class RigRankSlice(
    val pcConfig: UserPcConfig,
    val revealedRank: RigRank? = null
)

data class LoadoutSlice(
    val gameName: String = "",
    val presetResult: RecommendedPresetResult? = null,
    val targetFps: Int = 60,
    val communityFeedback: CommunityFeedback = CommunityFeedback()
)

data class TuneDialSlice(
    val position: TunePosition = TunePosition.BALANCED
)

data class ShareCardSlice(
    val isOpen: Boolean = false,
    val game: Game? = null,
    val pcConfig: UserPcConfig,
    val presetResult: RecommendedPresetResult? = null
)

data class MyWinsSlice(
    val showPostCopyPrompt: Boolean = false,
    val summary: WinsSummary = WinsSummary(0, null, emptyList())
)

data class LagDetectiveSlice(
    val isOpen: Boolean = false,
    val game: Game? = null,
    val pcConfig: UserPcConfig,
    val diagnosisState: DiagnosisUiState = DiagnosisUiState.Idle,
    val selectedSymptoms: Set<String> = emptySet(),
    val aiQuotaStatus: AiQuotaStatus
)

data class BadgesSlice(
    val isProfileSheetOpen: Boolean = false,
    val pcConfig: UserPcConfig,
    val unlockedBadges: Set<Badge> = emptySet(),
    val winsSummary: WinsSummary = WinsSummary(0, null, emptyList()),
    val accountDisplayName: String = "",
    val accountEmail: String = "",
    val cloudSyncStatus: com.example.cloud.CloudSyncStatus = com.example.cloud.CloudSyncStatus.LocalOnly
)

data class LanguageSlice(
    val currentLanguage: AppLanguage = AppLanguage.ENGLISH
)

data class DiagnosticsSlice(
    val isDiagnosticsOpen: Boolean = false,
    val isSelfTestOpen: Boolean = false,
    val events: List<DiagnosticEvent> = emptyList()
)

data class AppStoreState(
    val isOnline: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val rigRank: RigRankSlice,
    val loadout: LoadoutSlice,
    val tuneDial: TuneDialSlice,
    val shareCard: ShareCardSlice,
    val myWins: MyWinsSlice,
    val lagDetective: LagDetectiveSlice,
    val badges: BadgesSlice,
    val language: LanguageSlice,
    val diagnostics: DiagnosticsSlice
)

/**
 * Typed intents dispatched by isolated feature modules into the single shared store.
 */
sealed interface AppAction {
    // Rig Rank
    data object DismissRankReveal : AppAction

    // Loadout Card
    data object CopyLoadout : AppAction
    data class VoteFeedback(val worked: Boolean) : AppAction
    data object OpenHowWeTest : AppAction
    data object OpenReportPreset : AppAction

    // Tune Dial
    data class SelectTunePosition(val position: TunePosition) : AppAction

    // Share Card
    data class SetShareCardOpen(val open: Boolean) : AppAction
    data class CompleteShareCard(val toastMessage: String?) : AppAction

    // My Wins
    data class LogWin(val gameTitle: String, val fpsBefore: Int?, val fpsAfter: Int?) : AppAction
    data object DismissPostCopyWinPrompt : AppAction

    // Lag Detective
    data class SetLagDetectiveOpen(val open: Boolean) : AppAction
    data class ToggleSymptom(val symptom: String) : AppAction
    data class RunDiagnosis(val followUps: List<String> = emptyList()) : AppAction
    data class RunOfflineDiagnosis(val followUps: List<String> = emptyList()) : AppAction
    data object CancelActiveDiagnosis : AppAction

    // Badges
    data class SetProfileBadgesOpen(val open: Boolean) : AppAction

    // Language
    data class SelectLanguage(val language: AppLanguage) : AppAction

    // Diagnostics & Hidden Self-Test
    data class SetDiagnosticsOpen(val open: Boolean) : AppAction
    data object ClearDiagnostics : AppAction
    data class SetSelfTestOpen(val open: Boolean) : AppAction
}
