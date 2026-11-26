package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.ui.FpsFixerViewModel
import com.example.ui.GameDetailScreen
import com.example.ui.HomeScreen
import com.example.ui.components.ChangelogSheet
import com.example.ui.components.DataCheckScreen
import com.example.ui.components.FeedbackDialog
import com.example.ui.components.HowWeTestSheet
import com.example.ui.components.MyDataScreen
import com.example.ui.components.MyPcDialog
import com.example.ui.components.PrivacyScreen
import com.example.ui.components.ReportWrongPresetDialog
import com.example.ui.components.SettingsMenuDialog
import com.example.ui.components.TermsScreen
import com.example.ui.theme.FpsFixerTheme
import com.example.util.Localization
import com.example.util.PinShortcutHelper
import com.example.util.configureAppCheck
import com.example.util.rememberIsReducedMotion

class MainActivity : ComponentActivity() {

    private val viewModel: FpsFixerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 0: Install zero-PII global uncaught exception handler
        com.example.core.DiagnosticsStore.installGlobalHandler(applicationContext)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        // STEP 1.5: Handle hidden #selftest deep link (unlag://selftest or URI with #selftest)
        handleIncomingDeepLink(intent)

        // STEP 2: Edge-to-Edge display
        enableEdgeToEdge()

        // STEP 3: Render Compose UI
        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            FpsFixerTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = com.example.ui.theme.LocalAppColors.current.bg
                ) {
                    FpsFixerApp(
                        viewModel = viewModel,
                        onCopyToClipboard = { text ->
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("UnLag Settings", text)
                            clipboard.setPrimaryClip(clip)
                            viewModel.showCopiedToast(
                                com.example.util.Localization.t("toast_copied", viewModel.appLanguage.value)
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingDeepLink(intent)
    }

    private fun handleIncomingDeepLink(intent: android.content.Intent?) {
        try {
            val uri = intent?.data ?: return
            val isSelfTestUri = (uri.scheme.equals("unlag", ignoreCase = true) && uri.host.equals("selftest", ignoreCase = true)) ||
                uri.fragment.equals("selftest", ignoreCase = true) ||
                uri.toString().contains("#selftest", ignoreCase = true)
            if (isSelfTestUri) {
                viewModel.showSelfTest(true)
            }
        } catch (_: Throwable) {
            // Never allow malformed launch intents to block app startup
        }
    }
}

@Composable
fun FpsFixerApp(
    viewModel: FpsFixerViewModel,
    onCopyToClipboard: (String) -> Unit
) {
    val filteredGames by viewModel.filteredGames.collectAsState()
    val trendingGames by viewModel.trendingGames.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val pcConfig by viewModel.pcConfig.collectAsState()
    val selectedGame by viewModel.selectedGame.collectAsState()
    val currentPreset by viewModel.currentPresetResult.collectAsState()
    val feedback by viewModel.communityFeedback.collectAsState()
    val diagnosisState by viewModel.diagnosisState.collectAsState()
    val selectedSymptoms by viewModel.selectedSymptoms.collectAsState()
    val isPcDialogOpen by viewModel.isPcDialogOpen.collectAsState()
    val isDiagnosisSheetOpen by viewModel.isDiagnosisSheetOpen.collectAsState()
    val isSettingsDialogOpen by viewModel.isSettingsDialogOpen.collectAsState()
    val isFeedbackDialogOpen by viewModel.isFeedbackDialogOpen.collectAsState()
    val isDisclaimerBannerVisible by viewModel.isDisclaimerBannerVisible.collectAsState()
    val feedbackCount by viewModel.feedbackCount.collectAsState()
    val presetReportCount by viewModel.presetReportCount.collectAsState()
    val isHowWeTestOpen by viewModel.isHowWeTestOpen.collectAsState()
    val isReportPresetDialogOpen by viewModel.isReportPresetDialogOpen.collectAsState()
    val isDataCheckOpen by viewModel.isDataCheckOpen.collectAsState()
    val isMyDataOpen by viewModel.isMyDataOpen.collectAsState()
    val isPrivacyOpen by viewModel.isPrivacyOpen.collectAsState()
    val isTermsOpen by viewModel.isTermsOpen.collectAsState()
    val isChangelogOpen by viewModel.isChangelogOpen.collectAsState()
    val isDiagnosticsOpen by viewModel.isDiagnosticsOpen.collectAsState()
    val isSelfTestOpen by viewModel.isSelfTestOpen.collectAsState()
    val diagnosticEvents by viewModel.diagnosticEvents.collectAsState()
    val requestedGames by viewModel.requestedGames.collectAsState()
    val analyticsSummary by viewModel.analyticsSummary.collectAsState()
    val aiQuotaStatus by viewModel.aiQuotaStatus.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val allGames by viewModel.games.collectAsState()
    val copyMessage by viewModel.copyMessage.collectAsState()

    // Priority 1 States
    val revealedRank by viewModel.revealedRank.collectAsState()
    val tunePosition by viewModel.tunePosition.collectAsState()
    val showPostCopyWinPrompt by viewModel.showPostCopyWinPrompt.collectAsState()
    val isProfileSheetOpen by viewModel.isProfileSheetOpen.collectAsState()
    val isShareDialogOpen by viewModel.isShareDialogOpen.collectAsState()
    val soundEffectsEnabled by viewModel.soundEffectsEnabled.collectAsState()
    val winsSummary by viewModel.winsSummary.collectAsState()
    val unlockedBadges by viewModel.unlockedBadges.collectAsState()
    val context = LocalContext.current
    val isReducedMotion = rememberIsReducedMotion()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val isCalibrationVisible by viewModel.isCalibrationVisible.collectAsState()
    val isGamesLoading by viewModel.isGamesLoading.collectAsState()
    val catalogLoadError by viewModel.catalogLoadError.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val showPinShortcutPrompt by viewModel.shouldShowPinShortcutPrompt.collectAsState()
    var hasFinishedLaunchIntro by rememberSaveable { mutableStateOf(false) }

    val handlePinShortcutClick: () -> Unit = {
        val launched = PinShortcutHelper.requestPinUnLagShortcut(context)
        viewModel.dismissPinShortcutPrompt()
        viewModel.showCopiedToast(
            Localization.t(if (launched) "pwa_pin_launched" else "pwa_pin_unsupported", appLanguage)
        )
    }

    // Item 1: Keep grid scroll position when returning from game page
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()

    // Unified auto-dismiss for feedback/copy/export toast across all screens
    LaunchedEffect(copyMessage) {
        if (copyMessage != null) {
            delay(2500)
            viewModel.clearCopiedToast()
        }
    }

    val currentGame = selectedGame
    val stage = when {
        isSelfTestOpen -> "SELF_TEST"
        !hasFinishedLaunchIntro -> "OPENING"
        isMyDataOpen -> "MY_DATA"
        isPrivacyOpen -> "PRIVACY"
        isTermsOpen -> "TERMS"
        isDataCheckOpen -> "DATA_CHECK"
        isCalibrationVisible && currentGame == null -> "CALIBRATION"
        currentGame == null -> "HOME"
        else -> "DETAIL"
    }

    val colors = com.example.ui.theme.LocalAppColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = stage,
            animationSpec = tween(durationMillis = if (isReducedMotion) 0 else 220),
            label = "root_stage_crossfade"
        ) { activeStage ->
            when (activeStage) {
                "SELF_TEST" -> {
                    com.example.ui.components.SelfTestScreen(
                        diagnosticsCount = diagnosticEvents.size,
                        appLanguage = appLanguage,
                        onCopyReport = { reportText ->
                            onCopyToClipboard(reportText)
                            viewModel.showCopiedToast(
                                Localization.t("toast_selftest_copied", appLanguage)
                            )
                        },
                        onOpenDiagnostics = { viewModel.showDiagnostics(true) },
                        onBack = { viewModel.showSelfTest(false) }
                    )
                }
                "OPENING" -> {
                    com.example.ui.components.LaunchPulseIntro(
                        appLanguage = appLanguage,
                        onFinished = { hasFinishedLaunchIntro = true }
                    )
                }
                "DATA_CHECK" -> {
                    DataCheckScreen(
                        games = allGames,
                        appLanguage = appLanguage,
                        onBack = { viewModel.showDataCheck(false) }
                    )
                }
                "MY_DATA" -> {
                    MyDataScreen(
                        pcConfig = pcConfig,
                        appLanguage = appLanguage,
                        themeModeName = themeMode.name,
                        winsSummary = winsSummary,
                        unlockedBadges = unlockedBadges,
                        feedbackCount = feedbackCount,
                        presetReportCount = presetReportCount,
                        requestedGamesCount = requestedGames.size,
                        analyticsSummary = analyticsSummary,
                        onExportJson = { viewModel.exportAllDataAsJson() },
                        onCopyJson = { jsonText ->
                            onCopyToClipboard(jsonText)
                            viewModel.showCopiedToast(
                                com.example.util.Localization.t("toast_my_data_exported", appLanguage)
                            )
                        },
                        onDeleteEverything = {
                            viewModel.resetAllData()
                            viewModel.showMyData(false)
                            viewModel.showCopiedToast(
                                com.example.util.Localization.t("toast_everything_deleted", appLanguage)
                            )
                        },
                        onBack = { viewModel.showMyData(false) }
                    )
                }
                "PRIVACY" -> {
                    PrivacyScreen(
                        appLanguage = appLanguage,
                        onBack = { viewModel.showPrivacy(false) }
                    )
                }
                "TERMS" -> {
                    TermsScreen(
                        appLanguage = appLanguage,
                        onBack = { viewModel.showTerms(false) }
                    )
                }
                "CALIBRATION" -> {
                    com.example.ui.components.RigCalibrationScreen(
                        initialConfig = pcConfig,
                        appLanguage = appLanguage,
                        onComplete = viewModel::completeCalibration,
                        onSkip = viewModel::skipCalibration
                    )
                }
                "HOME" -> {
                    HomeScreen(
                        games = filteredGames,
                        trendingGames = trendingGames,
                        pcConfig = pcConfig,
                        searchQuery = searchQuery,
                        selectedGenre = selectedGenre,
                        sortOption = sortOption,
                        appLanguage = appLanguage,
                        isDisclaimerBannerVisible = isDisclaimerBannerVisible,
                        isGamesLoading = isGamesLoading,
                        catalogLoadError = catalogLoadError,
                        isOnline = isOnline,
                        showPinShortcutPrompt = showPinShortcutPrompt,
                        gridState = gridState,
                        onSearchQueryChanged = viewModel::onSearchQueryChanged,
                        onGenreSelected = viewModel::onGenreSelected,
                        onSortOptionChanged = viewModel::onSortOptionChanged,
                        onTogglePresetMode = { viewModel.togglePresetMode(revealRank = false) },
                        onCycleTargetFps = viewModel::cycleTargetFps,
                        onDismissDisclaimer = viewModel::dismissDisclaimerBanner,
                        onRetryLoad = viewModel::retryLoadGames,
                        onResetFilters = viewModel::resetFilters,
                        onPinShortcutClick = handlePinShortcutClick,
                        onDismissPinShortcut = viewModel::dismissPinShortcutPrompt,
                        onRequestGame = viewModel::requestGame,
                        onOpenSettingsDialog = { viewModel.showSettingsDialog(true) },
                        onOpenFeedbackDialog = { viewModel.showFeedbackDialog(true) },
                        onGameSelected = viewModel::selectGame,
                        onOpenPcDialog = { viewModel.showPcDialog(true) },
                        onOpenProfileSheet = { viewModel.showProfileSheet(true) },
                        onOpenPrivacy = { viewModel.showPrivacy(true) },
                        onOpenTerms = { viewModel.showTerms(true) },
                        onOpenChangelog = { viewModel.showChangelog(true) }
                    )
                }
                else -> {
                    if (currentGame != null) {
                        GameDetailScreen(
                            game = currentGame,
                            pcConfig = pcConfig,
                            presetResult = currentPreset,
                            communityFeedback = feedback,
                            copyMessage = copyMessage,
                            appLanguage = appLanguage,
                            tunePosition = tunePosition,
                            showPostCopyWinPrompt = showPostCopyWinPrompt,
                            isOnline = isOnline,
                            showPinShortcutPrompt = showPinShortcutPrompt,
                            onBack = viewModel::clearSelectedGame,
                            onTogglePresetMode = { viewModel.togglePresetMode(revealRank = false) },
                            onTunePositionSelected = viewModel::setTunePosition,
                            onCopySettings = {
                                val formatted = viewModel.buildCopyableSettingsString()
                                onCopyToClipboard(formatted)
                                viewModel.onCopyLoadoutTriggered()
                            },
                            onOpenShareCard = { viewModel.showShareDialog(true) },
                            onVoteFeedback = viewModel::voteFeedback,
                            onOpenLagDiagnosis = { viewModel.showDiagnosisSheet(true) },
                            onOpenHowWeTest = { viewModel.showHowWeTest(true) },
                            onOpenReportPreset = { viewModel.showReportPresetDialog(true) },
                            onOpenPcDialog = { viewModel.showPcDialog(true) },
                            onDismissPostCopyWinPrompt = viewModel::dismissPostCopyWinPrompt,
                            onLogWin = { before, after ->
                                viewModel.logWin(currentGame.name, before, after)
                                viewModel.showCopiedToast(
                                    Localization.t("toast_win_logged", appLanguage)
                                )
                            },
                            onClearCopyToast = viewModel::clearCopiedToast,
                            onRetryConnectivity = viewModel::refreshConnectivity,
                            onPinShortcutClick = handlePinShortcutClick,
                            onDismissPinShortcut = viewModel::dismissPinShortcutPrompt,
                            onOpenPrivacy = { viewModel.showPrivacy(true) },
                            onOpenTerms = { viewModel.showTerms(true) }
                        )
                    }
                }
            }
        }

        // Modal PC Setup Dialog
        if (isPcDialogOpen) {
            MyPcDialog(
                currentConfig = pcConfig,
                appLanguage = appLanguage,
                onDismiss = { viewModel.showPcDialog(false) },
                onSave = { updated ->
                    viewModel.showPcDialog(false)
                    viewModel.updatePcConfig(updated)
                }
            )
        }

        // Lazy-loaded Isolated Lag Detective Feature Module (aborts on close + FeatureErrorBoundary)
        com.example.feature.lagdetective.LagDetectiveFeatureOverlay(
            slice = com.example.store.LagDetectiveSlice(
                isOpen = isDiagnosisSheetOpen,
                game = currentGame,
                pcConfig = pcConfig,
                diagnosisState = diagnosisState,
                selectedSymptoms = selectedSymptoms,
                aiQuotaStatus = aiQuotaStatus
            ),
            appLanguage = appLanguage,
            onAction = viewModel::dispatch
        )

        // Settings Menu Dialog
        if (isSettingsDialogOpen) {
            SettingsMenuDialog(
                feedbackCount = feedbackCount,
                presetReportCount = presetReportCount,
                currentLanguage = appLanguage,
                onSelectLanguage = viewModel::setAppLanguage,
                currentThemeMode = themeMode,
                onSelectThemeMode = viewModel::setThemeMode,
                soundEffectsEnabled = soundEffectsEnabled,
                onToggleSoundEffects = viewModel::setSoundEffectsEnabled,
                aiExplainerEnabled = aiQuotaStatus.isExplainerEnabled,
                onToggleAiExplainer = viewModel::setAiExplainerEnabled,
                onDismiss = { viewModel.showSettingsDialog(false) },
                onEditPc = { viewModel.showPcDialog(true) },
                onReopenCalibration = {
                    viewModel.clearSelectedGame()
                    viewModel.reopenCalibration()
                },
                onOpenProfileBadges = { viewModel.showProfileSheet(true) },
                onResetAllData = { viewModel.resetAllData() },
                onCopyFeedback = {
                    val feedbackText = viewModel.buildFeedbackExportString()
                    onCopyToClipboard(feedbackText)
                    viewModel.showCopiedToast(
                        com.example.util.Localization.t("toast_feedback_copied", appLanguage)
                    )
                },
                onCopyPresetReports = {
                    val reportsText = viewModel.buildPresetReportsExportString()
                    onCopyToClipboard(reportsText)
                    viewModel.showCopiedToast(
                        com.example.util.Localization.t("toast_preset_reports_copied", appLanguage)
                    )
                },
                onOpenDataCheck = { viewModel.showDataCheck(true) },
                onOpenMyData = { viewModel.showMyData(true) },
                onOpenPrivacy = { viewModel.showPrivacy(true) },
                onOpenTerms = { viewModel.showTerms(true) },
                onOpenChangelog = { viewModel.showChangelog(true) },
                diagnosticsCount = diagnosticEvents.size,
                onOpenDiagnostics = { viewModel.showDiagnostics(true) },
                onViewDisclaimer = {
                    viewModel.showDisclaimerBanner()
                    viewModel.showSettingsDialog(false)
                    viewModel.showCopiedToast(
                        com.example.util.Localization.t("toast_disclaimer_shown", appLanguage)
                    )
                }
            )
        }

        // Local Zero-PII Diagnostics Sheet (reachable from Settings and #selftest)
        if (isDiagnosticsOpen) {
            com.example.ui.components.DiagnosticsSheet(
                events = diagnosticEvents,
                appLanguage = appLanguage,
                onCopyDiagnostics = {
                    onCopyToClipboard(viewModel.buildDiagnosticsExportString())
                    viewModel.showCopiedToast(
                        Localization.t("toast_diagnostics_copied", appLanguage)
                    )
                },
                onClearDiagnostics = { viewModel.clearDiagnostics() },
                onDismiss = { viewModel.showDiagnostics(false) }
            )
        }

        // Floating "Send feedback" dialog form
        if (isFeedbackDialogOpen) {
            FeedbackDialog(
                initialGameTitle = currentGame?.name ?: "",
                pc = pcConfig,
                appLanguage = appLanguage,
                onDismiss = { viewModel.showFeedbackDialog(false) },
                onSubmit = { gameTitle, pcSpecs, issue ->
                    viewModel.submitFeedback(gameTitle, pcSpecs, issue)
                }
            )
        }

        // Isolated Rig Rank Reveal Module
        com.example.feature.rigrank.RigRankFeatureOverlay(
            slice = com.example.store.RigRankSlice(
                pcConfig = pcConfig,
                revealedRank = revealedRank
            ),
            appLanguage = appLanguage,
            onAction = viewModel::dispatch
        )

        // Lazy-loaded Isolated Profile & Badges Module
        com.example.feature.badges.BadgesFeatureOverlay(
            slice = com.example.store.BadgesSlice(
                isProfileSheetOpen = isProfileSheetOpen,
                pcConfig = pcConfig,
                unlockedBadges = unlockedBadges,
                winsSummary = winsSummary
            ),
            appLanguage = appLanguage,
            onAction = viewModel::dispatch
        )

        // Lazy-loaded Isolated Share Card Module
        com.example.feature.sharecard.ShareCardFeatureOverlay(
            slice = com.example.store.ShareCardSlice(
                isOpen = isShareDialogOpen,
                game = currentGame,
                pcConfig = pcConfig,
                presetResult = currentPreset
            ),
            appLanguage = appLanguage,
            onAction = viewModel::dispatch
        )

        // Stage 2 Item 4: "How we test" info sheet
        if (isHowWeTestOpen) {
            HowWeTestSheet(
                appLanguage = appLanguage,
                onDismiss = { viewModel.showHowWeTest(false) }
            )
        }

        // Stage 5 Item 4: Changelog modal sheet
        if (isChangelogOpen) {
            ChangelogSheet(
                appLanguage = appLanguage,
                onDismiss = { viewModel.showChangelog(false) }
            )
        }

        // Stage 2 Item 5: "Report a wrong preset" dialog
        if (isReportPresetDialogOpen && currentGame != null) {
            ReportWrongPresetDialog(
                game = currentGame,
                pc = pcConfig,
                presetResult = currentPreset,
                presetReportCount = presetReportCount,
                appLanguage = appLanguage,
                onDismiss = { viewModel.showReportPresetDialog(false) },
                onSubmitReport = viewModel::submitPresetReport,
                onCopyAllReports = {
                    val reportsText = viewModel.buildPresetReportsExportString()
                    onCopyToClipboard(reportsText)
                    viewModel.showCopiedToast(
                        com.example.util.Localization.t("toast_preset_reports_copied", appLanguage)
                    )
                }
            )
        }

        // Unified floating feedback / copy toast across all screens
        AnimatedVisibility(
            visible = copyMessage != null,
            enter = if (isReducedMotion) fadeIn(tween(0)) else slideInVertically(initialOffsetY = { it }) + fadeIn(tween(150)),
            exit = if (isReducedMotion) fadeOut(tween(0)) else slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = if (stage == "HOME") 72.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceElevated)
                    .border(1.5.dp, colors.accentLime, RoundedCornerShape(24.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = copyMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
