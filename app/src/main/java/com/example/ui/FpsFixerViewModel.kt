package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LagDiagnosticEngine
import com.example.data.model.Badge
import com.example.data.model.CommunityFeedback
import com.example.data.model.Game
import com.example.data.model.LagDiagnosisResult
import com.example.data.model.PresetMode
import com.example.data.model.RecommendedPresetResult
import com.example.data.model.UserPcConfig
import com.example.data.repository.AiQuotaStatus
import com.example.data.repository.AnalyticsEvent
import com.example.data.repository.AnalyticsSummary
import com.example.data.repository.BadgeRepository
import com.example.data.repository.GameRepository
import com.example.data.repository.WinsRepository
import com.example.data.repository.WinsSummary
import com.example.engine.FpsRuleEngine
import com.example.engine.RigRank
import com.example.ui.components.TunePosition
import com.example.util.AppConfig
import com.example.util.ConnectivityHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DiagnosisUiState {
    data object Idle : DiagnosisUiState
    data object Loading : DiagnosisUiState
    data class Success(val result: LagDiagnosisResult) : DiagnosisUiState
    data class Error(val message: String) : DiagnosisUiState
}

@OptIn(FlowPreview::class)
class FpsFixerViewModel @JvmOverloads constructor(
    application: Application,
    private val userId: String? = null,
    val accountDisplayName: String = "",
    val accountEmail: String = "",
    private val cloudRepo: com.example.cloud.CloudAccountRepository? = null
) : AndroidViewModel(application) {

    class Factory(
        private val application: Application,
        private val userId: String,
        private val accountDisplayName: String,
        private val accountEmail: String,
        private val cloudRepo: com.example.cloud.CloudAccountRepository
    ) : androidx.lifecycle.ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FpsFixerViewModel::class.java)) {
                return FpsFixerViewModel(
                    application = application,
                    userId = userId,
                    accountDisplayName = accountDisplayName,
                    accountEmail = accountEmail,
                    cloudRepo = cloudRepo
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    private val safeStorage = com.example.core.SafeStorage.getInstance(application)
    private val repository = GameRepository(application, safeStorage)
    private val winsRepository = WinsRepository(application, safeStorage)
    private val badgeRepository = BadgeRepository(application, safeStorage)
    private val connectivityHelper = ConnectivityHelper(application)

    private val _cloudSyncStatus = MutableStateFlow<com.example.cloud.CloudSyncStatus>(
        if (cloudRepo != null && !userId.isNullOrBlank()) {
            com.example.cloud.CloudSyncStatus.Syncing
        } else {
            com.example.cloud.CloudSyncStatus.LocalOnly
        }
    )
    val cloudSyncStatus: StateFlow<com.example.cloud.CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    private var profileSyncJob: Job? = null
    private var winsSyncJob: Job? = null
    private var hasMigratedLocalWinsToCloud = false
    private var isApplyingCloudSnapshot = false

    val isOnline: StateFlow<Boolean> = connectivityHelper.isOnline

    fun refreshConnectivity() {
        connectivityHelper.refresh()
    }

    private val _games = MutableStateFlow<List<Game>>(emptyList())
    val games: StateFlow<List<Game>> = _games.asStateFlow()

    private val _isGamesLoading = MutableStateFlow(true)
    val isGamesLoading: StateFlow<Boolean> = _isGamesLoading.asStateFlow()

    private val _catalogLoadError = MutableStateFlow(false)
    val catalogLoadError: StateFlow<Boolean> = _catalogLoadError.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val debouncedSearchQuery = _searchQuery
        .debounce(150L)
        .distinctUntilChanged()

    private val _selectedGenre = MutableStateFlow("All")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _sortOption = MutableStateFlow("Trending") // "Trending", "A-Z", "Most Demanding"
    val sortOption: StateFlow<String> = _sortOption.asStateFlow()

    val pcConfig: StateFlow<UserPcConfig> = repository.pcConfig
    val themeMode: StateFlow<com.example.ui.theme.AppThemeMode> = repository.themeMode
    val appLanguage: StateFlow<com.example.util.AppLanguage> = repository.appLanguage
    val winsSummary: StateFlow<WinsSummary> = winsRepository.winsSummary
    val unlockedBadges: StateFlow<Set<Badge>> = badgeRepository.unlockedBadges
    val analyticsSummary: StateFlow<AnalyticsSummary> = repository.analyticsSummary
    val aiQuotaStatus: StateFlow<AiQuotaStatus> = repository.aiQuotaStatus

    fun setAppLanguage(language: com.example.util.AppLanguage) {
        repository.saveLanguage(language)
        syncProfileToCloud()
    }

    // Sound effects toggle (Mandatory: Default OFF)
    private val _soundEffectsEnabled = MutableStateFlow(false)
    val soundEffectsEnabled: StateFlow<Boolean> = _soundEffectsEnabled.asStateFlow()

    fun setSoundEffectsEnabled(enabled: Boolean) {
        _soundEffectsEnabled.value = enabled
    }

    // Rig Rank Reveal Dialog State
    private val _revealedRank = MutableStateFlow<RigRank?>(null)
    val revealedRank: StateFlow<RigRank?> = _revealedRank.asStateFlow()

    fun dismissRankReveal() {
        _revealedRank.value = null
    }

    fun showRankReveal(rank: RigRank) {
        _revealedRank.value = rank
    }

    // Tune Dial position
    private val _tunePosition = MutableStateFlow(TunePosition.BALANCED)
    val tunePosition: StateFlow<TunePosition> = _tunePosition.asStateFlow()

    fun setTunePosition(position: TunePosition) {
        _tunePosition.value = position
        _selectedGame.value?.let { computePreset(it, pcConfig.value, position) }
    }

    // Post-copy win prompt state
    private val _showPostCopyWinPrompt = MutableStateFlow(false)
    val showPostCopyWinPrompt: StateFlow<Boolean> = _showPostCopyWinPrompt.asStateFlow()

    fun dismissPostCopyWinPrompt() {
        _showPostCopyWinPrompt.value = false
    }

    fun logWin(gameTitle: String, before: Int?, after: Int?) {
        winsRepository.recordWin(gameTitle, before, after)
        _showPostCopyWinPrompt.value = false
        val repo = cloudRepo ?: return
        viewModelScope.launch {
            _cloudSyncStatus.value = com.example.cloud.CloudSyncStatus.Syncing
            val res = repo.addWin(gameTitle, before, after)
            _cloudSyncStatus.value = if (res.isSuccess) {
                com.example.cloud.CloudSyncStatus.Synced
            } else {
                com.example.cloud.CloudSyncStatus.OfflineCached
            }
        }
    }

    // Profile & Badges Sheet state
    private val _isProfileSheetOpen = MutableStateFlow(false)
    val isProfileSheetOpen: StateFlow<Boolean> = _isProfileSheetOpen.asStateFlow()

    fun showProfileSheet(show: Boolean) {
        if (show) dismissAllOverlays()
        _isProfileSheetOpen.value = show
    }

    // Share Card dialog state
    private val _isShareDialogOpen = MutableStateFlow(false)
    val isShareDialogOpen: StateFlow<Boolean> = _isShareDialogOpen.asStateFlow()

    fun showShareDialog(show: Boolean) {
        if (show) {
            dismissAllOverlays()
            repository.trackAnalyticsEvent(AnalyticsEvent.SHARE_CLICKED)
        }
        _isShareDialogOpen.value = show
    }

    fun onShareCardCompleted() {
        badgeRepository.unlockBadge(Badge.SHARED)
        syncProfileToCloud()
    }

    fun onCopyLoadoutTriggered() {
        repository.trackAnalyticsEvent(AnalyticsEvent.LOADOUT_COPIED)
        val totalCopied = badgeRepository.incrementLoadoutsCopied()
        badgeRepository.unlockBadge(Badge.FIRST_TUNE)
        if (totalCopied >= 5) {
            badgeRepository.unlockBadge(Badge.FIVE_LOADOUTS)
        }
        _showPostCopyWinPrompt.value = true
        syncProfileToCloud()
    }

    private val _shortcutPromptDismissed = MutableStateFlow(repository.isShortcutPromptDismissed())

    val shouldShowPinShortcutPrompt: StateFlow<Boolean> = combine(
        badgeRepository.unlockedBadges,
        _shortcutPromptDismissed
    ) { badges, dismissed ->
        Badge.FIRST_TUNE in badges && !dismissed
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun dismissPinShortcutPrompt() {
        repository.setShortcutPromptDismissed(true)
        _shortcutPromptDismissed.value = true
        syncProfileToCloud()
    }

    fun setThemeMode(mode: com.example.ui.theme.AppThemeMode) {
        repository.saveThemeMode(mode)
        syncProfileToCloud()
    }

    val trendingGames: StateFlow<List<Game>> = _games.combine(debouncedSearchQuery) { list, query ->
        if (query.isNotBlank()) emptyList()
        else list.filter { it.trending }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredGames: StateFlow<List<Game>> = combine(_games, debouncedSearchQuery, _selectedGenre, _sortOption) { list, query, genre, sort ->
        val filtered = list.filter { game ->
            val matchesQuery = if (query.isBlank()) true
            else game.name.contains(query, ignoreCase = true) || game.genre.contains(query, ignoreCase = true)

            val matchesGenre = when {
                genre.equals("All", ignoreCase = true) || genre.equals("Sabhi", ignoreCase = true) -> true
                genre.contains("Patch", ignoreCase = true) -> game.patchAlert != null
                else -> game.genre.contains(genre, ignoreCase = true)
            }

            matchesQuery && matchesGenre
        }

        when (sort) {
            "A-Z" -> filtered.sortedBy { it.name.lowercase() }
            "Most Demanding" -> filtered.sortedByDescending { game ->
                val hasRayTracing = game.settings.any { it.label.contains("Ray Tracing", ignoreCase = true) || it.label.contains("Lumen", ignoreCase = true) }
                val highImpactCount = game.settings.count { it.fpsImpact.equals("high", ignoreCase = true) }
                (if (hasRayTracing) 10 else 0) + highImpactCount
            }
            else -> filtered.sortedByDescending { it.trending }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGame = MutableStateFlow<Game?>(null)
    val selectedGame: StateFlow<Game?> = _selectedGame.asStateFlow()

    private val _currentPresetResult = MutableStateFlow<RecommendedPresetResult?>(null)
    val currentPresetResult: StateFlow<RecommendedPresetResult?> = _currentPresetResult.asStateFlow()

    private val _communityFeedback = MutableStateFlow(CommunityFeedback())
    val communityFeedback: StateFlow<CommunityFeedback> = _communityFeedback.asStateFlow()

    private val _diagnosisState = MutableStateFlow<DiagnosisUiState>(DiagnosisUiState.Idle)
    val diagnosisState: StateFlow<DiagnosisUiState> = _diagnosisState.asStateFlow()

    private val _selectedSymptoms = MutableStateFlow<Set<String>>(emptySet())
    val selectedSymptoms: StateFlow<Set<String>> = _selectedSymptoms.asStateFlow()

    private val _isPcDialogOpen = MutableStateFlow(false)
    val isPcDialogOpen: StateFlow<Boolean> = _isPcDialogOpen.asStateFlow()

    private val _isDiagnosisSheetOpen = MutableStateFlow(false)
    val isDiagnosisSheetOpen: StateFlow<Boolean> = _isDiagnosisSheetOpen.asStateFlow()

    private val _isSettingsDialogOpen = MutableStateFlow(false)
    val isSettingsDialogOpen: StateFlow<Boolean> = _isSettingsDialogOpen.asStateFlow()

    private val _isFeedbackDialogOpen = MutableStateFlow(false)
    val isFeedbackDialogOpen: StateFlow<Boolean> = _isFeedbackDialogOpen.asStateFlow()

    private val _isDisclaimerBannerVisible = MutableStateFlow(!repository.isDisclaimerDismissed())
    val isDisclaimerBannerVisible: StateFlow<Boolean> = _isDisclaimerBannerVisible.asStateFlow()

    private val _feedbackCount = MutableStateFlow(repository.getAllFeedbackSubmissions().size)
    val feedbackCount: StateFlow<Int> = _feedbackCount.asStateFlow()

    private val _presetReportCount = MutableStateFlow(repository.getAllPresetReports().size)
    val presetReportCount: StateFlow<Int> = _presetReportCount.asStateFlow()

    private val _isHowWeTestOpen = MutableStateFlow(false)
    val isHowWeTestOpen: StateFlow<Boolean> = _isHowWeTestOpen.asStateFlow()

    private val _isReportPresetDialogOpen = MutableStateFlow(false)
    val isReportPresetDialogOpen: StateFlow<Boolean> = _isReportPresetDialogOpen.asStateFlow()

    private val _isDataCheckOpen = MutableStateFlow(false)
    val isDataCheckOpen: StateFlow<Boolean> = _isDataCheckOpen.asStateFlow()

    private val _isMyDataOpen = MutableStateFlow(false)
    val isMyDataOpen: StateFlow<Boolean> = _isMyDataOpen.asStateFlow()

    private val _isPrivacyOpen = MutableStateFlow(false)
    val isPrivacyOpen: StateFlow<Boolean> = _isPrivacyOpen.asStateFlow()

    private val _isTermsOpen = MutableStateFlow(false)
    val isTermsOpen: StateFlow<Boolean> = _isTermsOpen.asStateFlow()

    private val _isChangelogOpen = MutableStateFlow(false)
    val isChangelogOpen: StateFlow<Boolean> = _isChangelogOpen.asStateFlow()

    private val _isDiagnosticsOpen = MutableStateFlow(false)
    val isDiagnosticsOpen: StateFlow<Boolean> = _isDiagnosticsOpen.asStateFlow()

    private val _isSelfTestOpen = MutableStateFlow(false)
    val isSelfTestOpen: StateFlow<Boolean> = _isSelfTestOpen.asStateFlow()

    val diagnosticEvents: StateFlow<List<com.example.core.DiagnosticEvent>> =
        com.example.core.DiagnosticsStore.events

    private val _requestedGames = MutableStateFlow(repository.getRequestedGames())
    val requestedGames: StateFlow<List<String>> = _requestedGames.asStateFlow()

    private val _copyMessage = MutableStateFlow<String?>(null)
    val copyMessage: StateFlow<String?> = _copyMessage.asStateFlow()

    private val _isCalibrationVisible = MutableStateFlow(false)
    val isCalibrationVisible: StateFlow<Boolean> = _isCalibrationVisible.asStateFlow()

    private var activeDiagnosisJob: Job? = null

    private fun dismissAllOverlays() {
        cancelActiveDiagnosis()
        _isPcDialogOpen.value = false
        _isDiagnosisSheetOpen.value = false
        _isSettingsDialogOpen.value = false
        _isFeedbackDialogOpen.value = false
        _isProfileSheetOpen.value = false
        _isShareDialogOpen.value = false
        _isHowWeTestOpen.value = false
        _isReportPresetDialogOpen.value = false
        _isChangelogOpen.value = false
        _isDataCheckOpen.value = false
        _isMyDataOpen.value = false
        _isPrivacyOpen.value = false
        _isTermsOpen.value = false
        _isDiagnosticsOpen.value = false
        _revealedRank.value = null
    }

    init {
        com.example.core.DiagnosticsStore.initialize(application)
        loadGames()
        checkFirstLaunch()
        startCloudSyncIfAuthenticated()
    }

    private fun startCloudSyncIfAuthenticated() {
        val repo = cloudRepo ?: return
        if (userId.isNullOrBlank()) return

        profileSyncJob?.cancel()
        profileSyncJob = viewModelScope.launch {
            try {
                repo.observeProfile().collect { remoteProfile ->
                    if (remoteProfile == null) {
                        syncProfileToCloud()
                    } else {
                        applyCloudProfile(remoteProfile)
                        _cloudSyncStatus.value = com.example.cloud.CloudSyncStatus.Synced
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _cloudSyncStatus.value = com.example.cloud.CloudSyncStatus.OfflineCached
            }
        }

        winsSyncJob?.cancel()
        winsSyncJob = viewModelScope.launch {
            try {
                repo.observeWins().collect { cloudWins ->
                    if (cloudWins.isNotEmpty()) {
                        winsRepository.replaceFromCloud(cloudWins.map { it.toUserWinRecord() })
                    } else if (!hasMigratedLocalWinsToCloud) {
                        hasMigratedLocalWinsToCloud = true
                        val localWins = winsRepository.winsSummary.value.records
                        if (localWins.isNotEmpty()) {
                            localWins.take(20).forEach { win ->
                                repo.addWin(win.gameTitle, win.fpsBefore, win.fpsAfter)
                            }
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep local SafeStorage wins available offline
            }
        }
    }

    private fun applyCloudProfile(profile: com.example.cloud.UserAccountProfile) {
        isApplyingCloudSnapshot = true
        try {
            val remotePc = profile.toUserPcConfig()
            if (remotePc != pcConfig.value) {
                repository.savePcConfig(remotePc)
                _selectedGame.value?.let { computePreset(it, remotePc, _tunePosition.value) }
            }
            val remoteTheme = profile.toAppThemeMode()
            if (remoteTheme != themeMode.value) {
                repository.saveThemeMode(remoteTheme)
            }
            val remoteLang = profile.toAppLanguage()
            if (remoteLang != appLanguage.value) {
                repository.saveLanguage(remoteLang)
            }
            if (profile.calibrationCompleted) {
                repository.markFirstLaunchCompleted()
                _isCalibrationVisible.value = false
            }
            repository.setDisclaimerDismissed(profile.disclaimerDismissed)
            _isDisclaimerBannerVisible.value = !profile.disclaimerDismissed
            repository.setShortcutPromptDismissed(profile.shortcutPromptDismissed)
            _shortcutPromptDismissed.value = profile.shortcutPromptDismissed

            val mergedBadges = unlockedBadges.value + profile.toBadges()
            val mergedCopies = maxOf(badgeRepository.getLoadoutsCopiedCount(), profile.loadoutsCopiedCount)
            badgeRepository.replaceFromCloud(mergedBadges, mergedCopies)
        } finally {
            isApplyingCloudSnapshot = false
        }
    }

    private fun syncProfileToCloud() {
        if (isApplyingCloudSnapshot) return
        val repo = cloudRepo ?: return
        if (userId.isNullOrBlank()) return

        val pcSnapshot = pcConfig.value
        val themeSnapshot = themeMode.value
        val langSnapshot = appLanguage.value
        val calibDone = !repository.isFirstLaunch()
        val discDismissed = repository.isDisclaimerDismissed()
        val shortcutDismissed = repository.isShortcutPromptDismissed()
        val badgesSnapshot = unlockedBadges.value
        val copiesSnapshot = badgeRepository.getLoadoutsCopiedCount()

        viewModelScope.launch {
            _cloudSyncStatus.value = com.example.cloud.CloudSyncStatus.Syncing
            val result = repo.upsertProfile(
                displayName = accountDisplayName,
                email = accountEmail,
                pcConfig = pcSnapshot,
                themeMode = themeSnapshot,
                appLanguage = langSnapshot,
                calibrationCompleted = calibDone,
                disclaimerDismissed = discDismissed,
                shortcutPromptDismissed = shortcutDismissed,
                unlockedBadges = badgesSnapshot,
                loadoutsCopiedCount = copiesSnapshot
            )
            _cloudSyncStatus.value = if (result.isSuccess) {
                com.example.cloud.CloudSyncStatus.Synced
            } else {
                com.example.cloud.CloudSyncStatus.OfflineCached
            }
        }
    }

    fun detachCloudListeners() {
        profileSyncJob?.cancel()
        profileSyncJob = null
        winsSyncJob?.cancel()
        winsSyncJob = null
    }

    /**
     * Single shared typed store action dispatcher used by isolated feature modules.
     */
    fun dispatch(action: com.example.store.AppAction) {
        when (action) {
            com.example.store.AppAction.DismissRankReveal -> dismissRankReveal()
            com.example.store.AppAction.CopyLoadout -> onCopyLoadoutTriggered()
            is com.example.store.AppAction.VoteFeedback -> voteFeedback(action.worked)
            com.example.store.AppAction.OpenHowWeTest -> showHowWeTest(true)
            com.example.store.AppAction.OpenReportPreset -> showReportPresetDialog(true)
            is com.example.store.AppAction.SelectTunePosition -> setTunePosition(action.position)
            is com.example.store.AppAction.SetShareCardOpen -> showShareDialog(action.open)
            is com.example.store.AppAction.CompleteShareCard -> {
                onShareCardCompleted()
                action.toastMessage?.let { showCopiedToast(it) }
            }
            is com.example.store.AppAction.LogWin -> logWin(action.gameTitle, action.fpsBefore, action.fpsAfter)
            com.example.store.AppAction.DismissPostCopyWinPrompt -> dismissPostCopyWinPrompt()
            is com.example.store.AppAction.SetLagDetectiveOpen -> showDiagnosisSheet(action.open)
            is com.example.store.AppAction.ToggleSymptom -> toggleSymptom(action.symptom)
            is com.example.store.AppAction.RunDiagnosis -> runDiagnosis(action.followUps)
            is com.example.store.AppAction.RunOfflineDiagnosis -> runOfflineDiagnosisFallback(action.followUps)
            com.example.store.AppAction.CancelActiveDiagnosis -> cancelActiveDiagnosis()
            is com.example.store.AppAction.SetProfileBadgesOpen -> showProfileSheet(action.open)
            is com.example.store.AppAction.SelectLanguage -> setAppLanguage(action.language)
            is com.example.store.AppAction.SetDiagnosticsOpen -> showDiagnostics(action.open)
            com.example.store.AppAction.ClearDiagnostics -> clearDiagnostics()
            is com.example.store.AppAction.SetSelfTestOpen -> showSelfTest(action.open)
        }
    }

    fun buildAppStoreSnapshot(): com.example.store.AppStoreState {
        return com.example.store.AppStoreState(
            isOnline = isOnline.value,
            themeMode = themeMode.value,
            rigRank = com.example.store.RigRankSlice(
                pcConfig = pcConfig.value,
                revealedRank = revealedRank.value
            ),
            loadout = com.example.store.LoadoutSlice(
                gameName = selectedGame.value?.name.orEmpty(),
                presetResult = currentPresetResult.value,
                targetFps = pcConfig.value.targetFps,
                communityFeedback = communityFeedback.value
            ),
            tuneDial = com.example.store.TuneDialSlice(
                position = tunePosition.value
            ),
            shareCard = com.example.store.ShareCardSlice(
                isOpen = isShareDialogOpen.value,
                game = selectedGame.value,
                pcConfig = pcConfig.value,
                presetResult = currentPresetResult.value
            ),
            myWins = com.example.store.MyWinsSlice(
                showPostCopyPrompt = showPostCopyWinPrompt.value,
                summary = winsSummary.value
            ),
            lagDetective = com.example.store.LagDetectiveSlice(
                isOpen = isDiagnosisSheetOpen.value,
                game = selectedGame.value,
                pcConfig = pcConfig.value,
                diagnosisState = diagnosisState.value,
                selectedSymptoms = selectedSymptoms.value,
                aiQuotaStatus = aiQuotaStatus.value
            ),
            badges = com.example.store.BadgesSlice(
                isProfileSheetOpen = isProfileSheetOpen.value,
                pcConfig = pcConfig.value,
                unlockedBadges = unlockedBadges.value,
                winsSummary = winsSummary.value
            ),
            language = com.example.store.LanguageSlice(
                currentLanguage = appLanguage.value
            ),
            diagnostics = com.example.store.DiagnosticsSlice(
                isDiagnosticsOpen = isDiagnosticsOpen.value,
                isSelfTestOpen = isSelfTestOpen.value,
                events = diagnosticEvents.value
            )
        )
    }

    fun cancelActiveDiagnosis() {
        activeDiagnosisJob?.cancel()
        activeDiagnosisJob = null
        LagDiagnosticEngine.abortInFlight()
        if (_diagnosisState.value is DiagnosisUiState.Loading) {
            _diagnosisState.value = DiagnosisUiState.Idle
        }
    }

    fun showDiagnostics(show: Boolean) {
        if (show) {
            _isSettingsDialogOpen.value = false
        }
        _isDiagnosticsOpen.value = show
    }

    fun clearDiagnostics() {
        com.example.core.DiagnosticsStore.clear()
        showCopiedToast(com.example.util.Localization.t("toast_diagnostics_cleared", appLanguage.value))
    }

    fun buildDiagnosticsExportString(): String {
        return com.example.core.DiagnosticsStore.buildCopyableReport()
    }

    fun showSelfTest(show: Boolean) {
        if (show) {
            dismissAllOverlays()
        }
        _isSelfTestOpen.value = show
    }

    private fun checkFirstLaunch() {
        if (repository.isFirstLaunch()) {
            _isCalibrationVisible.value = true
        }
    }

    fun completeCalibration(config: UserPcConfig) {
        repository.markFirstLaunchCompleted()
        _isCalibrationVisible.value = false
        updatePcConfig(config)
    }

    fun skipCalibration() {
        repository.markFirstLaunchCompleted()
        _isCalibrationVisible.value = false
        syncProfileToCloud()
    }

    fun reopenCalibration() {
        _isCalibrationVisible.value = true
    }

    private fun loadGames() {
        viewModelScope.launch {
            _isGamesLoading.value = true
            _catalogLoadError.value = false
            try {
                val list = repository.getGames()
                _games.value = list
                _selectedGame.value?.let { computePreset(it, pcConfig.value, _tunePosition.value) }
            } catch (_: Exception) {
                _catalogLoadError.value = true
            } finally {
                _isGamesLoading.value = false
            }
        }
    }

    fun retryLoadGames() {
        refreshConnectivity()
        loadGames()
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedGenre.value = "All"
    }

    fun onSearchQueryChanged(newQuery: String) {
        val cleaned = com.example.util.SecuritySanitizer.sanitizeSingleLineInput(
            newQuery,
            com.example.util.SecuritySanitizer.MAX_SEARCH_LENGTH
        )
        if (cleaned.trim().equals("#selftest", ignoreCase = true)) {
            _searchQuery.value = ""
            showSelfTest(true)
            return
        }
        _searchQuery.value = cleaned
    }

    fun onGenreSelected(genre: String) {
        _selectedGenre.value = genre
    }

    fun onSortOptionChanged(sort: String) {
        _sortOption.value = sort
    }

    override fun onCleared() {
        detachCloudListeners()
        cancelActiveDiagnosis()
        connectivityHelper.dispose()
        super.onCleared()
    }

    fun selectGame(game: Game) {
        activeDiagnosisJob?.cancel()
        activeDiagnosisJob = null
        dismissAllOverlays()
        repository.trackAnalyticsEvent(AnalyticsEvent.GAME_OPENED)
        _selectedGame.value = game
        _communityFeedback.value = repository.getCommunityFeedback(game.id)
        _diagnosisState.value = DiagnosisUiState.Idle
        _selectedSymptoms.value = emptySet()
        _tunePosition.value = TunePosition.BALANCED
        computePreset(game, pcConfig.value, TunePosition.BALANCED)
    }

    fun clearSelectedGame() {
        activeDiagnosisJob?.cancel()
        activeDiagnosisJob = null
        dismissAllOverlays()
        _selectedGame.value = null
        _currentPresetResult.value = null
        _diagnosisState.value = DiagnosisUiState.Idle
        _showPostCopyWinPrompt.value = false
    }

    fun updatePcConfig(newConfig: UserPcConfig, revealRank: Boolean = true) {
        repository.savePcConfig(newConfig)
        if (revealRank) {
            repository.trackAnalyticsEvent(AnalyticsEvent.PC_SAVED)
        }
        _selectedGame.value?.let { computePreset(it, newConfig, _tunePosition.value) }

        if (revealRank) {
            val rank = RigRank.calculateRank(newConfig)
            _revealedRank.value = rank
        }
        syncProfileToCloud()
    }

    fun togglePresetMode(revealRank: Boolean = false) {
        val current = pcConfig.value
        val newMode = if (current.presetMode == PresetMode.BALANCED) PresetMode.MAX_FPS else PresetMode.BALANCED
        val updated = current.copy(presetMode = newMode)
        updatePcConfig(updated, revealRank = revealRank)
    }

    fun cycleTargetFps() {
        val current = pcConfig.value
        val nextFps = com.example.engine.CockpitTelemetryEngine.nextTargetFps(current.targetFps)
        updatePcConfig(current.copy(targetFps = nextFps), revealRank = false)
    }

    private fun computePreset(game: Game, pc: UserPcConfig, tune: TunePosition = TunePosition.BALANCED) {
        val baseResult = FpsRuleEngine.generateRecommendedSettings(
            game = game,
            pc = pc,
            tierOffset = tune.tierOffset
        )

        val adjustedResult = if (tune != TunePosition.BALANCED) {
            baseResult.copy(
                basePresetTierName = "${baseResult.basePresetTierName} (${tune.label})",
                note = "${baseResult.note} Tuned with ${tune.label} bias."
            )
        } else {
            baseResult
        }

        _currentPresetResult.value = adjustedResult
    }

    fun voteFeedback(worked: Boolean) {
        val game = _selectedGame.value ?: return
        repository.trackAnalyticsEvent(if (worked) AnalyticsEvent.HELPED_YES else AnalyticsEvent.HELPED_NO)
        val updated = repository.voteCommunityFeedback(game.id, worked)
        _communityFeedback.value = updated
    }

    fun toggleSymptom(symptom: String) {
        val current = _selectedSymptoms.value.toMutableSet()
        if (current.contains(symptom)) {
            current.remove(symptom)
        } else {
            current.add(symptom)
        }
        _selectedSymptoms.value = current
    }

    fun runDiagnosis(followUps: List<String> = emptyList()) {
        if (_diagnosisState.value is DiagnosisUiState.Loading) return
        val game = _selectedGame.value ?: return
        val pc = pcConfig.value
        val symptoms = _selectedSymptoms.value.toList()
        if (symptoms.isEmpty()) return

        val chosenLanguage = appLanguage.value
        val quota = repository.refreshAiQuota()
        if (!quota.isExplainerEnabled) {
            _diagnosisState.value = DiagnosisUiState.Error(
                com.example.util.Localization.t("diag_explainer_disabled_error", chosenLanguage)
            )
            return
        }
        if (quota.remainingToday <= 0) {
            _diagnosisState.value = DiagnosisUiState.Error(
                com.example.util.Localization.t("diag_daily_limit_error", chosenLanguage)
            )
            return
        }

        // Serve cached diagnosis instantly without consuming daily AI credits
        LagDiagnosticEngine.getCachedDiagnosis(game, pc, symptoms, followUps, chosenLanguage)?.let { cached ->
            _diagnosisState.value = DiagnosisUiState.Success(cached)
            badgeRepository.unlockBadge(Badge.LAG_DETECTIVE)
            syncProfileToCloud()
            return
        }

        _diagnosisState.value = DiagnosisUiState.Loading
        activeDiagnosisJob?.cancel()
        activeDiagnosisJob = viewModelScope.launch(com.example.core.DiagnosticsStore.coroutineExceptionHandler) {
            val consumed = repository.consumeDailyAiCredit()
            if (!consumed) {
                _diagnosisState.value = DiagnosisUiState.Error(
                    com.example.util.Localization.t("diag_daily_limit_error", chosenLanguage)
                )
                return@launch
            }
            val result = LagDiagnosticEngine.diagnoseLag(
                game = game,
                pc = pc,
                symptoms = symptoms,
                followUps = followUps,
                language = chosenLanguage,
                isExplainerEnabled = quota.isExplainerEnabled,
                remainingDailyCredits = quota.remainingToday
            )
            if (_selectedGame.value?.id != game.id) return@launch
            result.fold(
                onSuccess = { diagnosis ->
                    _diagnosisState.value = DiagnosisUiState.Success(diagnosis)
                    badgeRepository.unlockBadge(Badge.LAG_DETECTIVE)
                    syncProfileToCloud()
                },
                onFailure = { error ->
                    _diagnosisState.value = DiagnosisUiState.Error(
                        error.localizedMessage ?: com.example.util.Localization.t("diag_generic_error", chosenLanguage)
                    )
                }
            )
        }
    }

    fun runOfflineDiagnosisFallback(followUps: List<String> = emptyList()) {
        val game = _selectedGame.value ?: return
        val pc = pcConfig.value
        val symptoms = _selectedSymptoms.value.toList()
        if (symptoms.isEmpty()) return
        val offlineResult = LagDiagnosticEngine.generateOfflineTips(
            game = game,
            pc = pc,
            symptoms = symptoms,
            followUps = followUps,
            language = appLanguage.value
        )
        _diagnosisState.value = DiagnosisUiState.Success(offlineResult)
    }

    fun setAiExplainerEnabled(enabled: Boolean) {
        repository.setAiExplainerEnabled(enabled)
    }

    fun showPcDialog(show: Boolean) {
        if (show) dismissAllOverlays()
        _isPcDialogOpen.value = show
    }

    fun showDiagnosisSheet(show: Boolean) {
        if (show) {
            dismissAllOverlays()
        } else {
            cancelActiveDiagnosis()
        }
        _isDiagnosisSheetOpen.value = show
    }

    fun showSettingsDialog(show: Boolean) {
        if (show) dismissAllOverlays()
        _isSettingsDialogOpen.value = show
    }

    fun showFeedbackDialog(show: Boolean) {
        if (show) dismissAllOverlays()
        _isFeedbackDialogOpen.value = show
    }

    fun dismissDisclaimerBanner() {
        repository.setDisclaimerDismissed(true)
        _isDisclaimerBannerVisible.value = false
        syncProfileToCloud()
    }

    fun showDisclaimerBanner() {
        repository.setDisclaimerDismissed(false)
        _isDisclaimerBannerVisible.value = true
        syncProfileToCloud()
    }

    fun requestGame(gameTitle: String) {
        repository.saveGameRequest(gameTitle)
        _requestedGames.value = repository.getRequestedGames()
        showCopiedToast(com.example.util.Localization.t("toast_game_requested", appLanguage.value, gameTitle))
    }

    fun submitFeedback(gameTitle: String, pcSpecs: String, issue: String) {
        repository.saveFeedbackSubmission(gameTitle, pcSpecs, issue)
        _feedbackCount.value = repository.getAllFeedbackSubmissions().size
        showCopiedToast(com.example.util.Localization.t("toast_feedback_logged", appLanguage.value))
        _isFeedbackDialogOpen.value = false
    }

    fun showHowWeTest(show: Boolean) {
        if (show) dismissAllOverlays()
        _isHowWeTestOpen.value = show
    }

    fun showReportPresetDialog(show: Boolean) {
        if (show) dismissAllOverlays()
        _isReportPresetDialogOpen.value = show
    }

    fun showDataCheck(show: Boolean) {
        if (show) dismissAllOverlays()
        _isDataCheckOpen.value = show
    }

    fun showMyData(show: Boolean) {
        if (show) dismissAllOverlays()
        _isMyDataOpen.value = show
    }

    fun showPrivacy(show: Boolean) {
        if (show) dismissAllOverlays()
        _isPrivacyOpen.value = show
    }

    fun showTerms(show: Boolean) {
        if (show) dismissAllOverlays()
        _isTermsOpen.value = show
    }

    fun showChangelog(show: Boolean) {
        if (show) dismissAllOverlays()
        _isChangelogOpen.value = show
    }

    fun exportAllDataAsJson(): String {
        return repository.exportAllDataAsJson(winsRepository, badgeRepository)
    }

    fun submitPresetReport(gameId: String, gameName: String, gpuModel: String, presetSummary: String, note: String) {
        repository.submitPresetReport(gameId, gameName, gpuModel, presetSummary, note)
        _presetReportCount.value = repository.getAllPresetReports().size
        _isReportPresetDialogOpen.value = false
        showCopiedToast(com.example.util.Localization.t("toast_preset_report_saved", appLanguage.value))
    }

    fun buildPresetReportsExportString(): String {
        val list = repository.getAllPresetReports()
        if (list.isEmpty()) return com.example.util.Localization.t("no_preset_reports_export", appLanguage.value)

        val sb = StringBuilder()
        sb.append("=== ${AppConfig.APP_NAME.uppercase()} WRONG PRESET REPORTS (${list.size} saved) ===\n\n")
        list.forEachIndexed { i, item ->
            val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(item.timestamp))
            sb.append("#${i + 1} [$date]\n")
            sb.append("Game: ${item.gameName} (${item.gameId})\n")
            sb.append("GPU: ${item.gpuModel}\n")
            if (item.presetSummary.isNotBlank()) {
                sb.append("Preset: ${item.presetSummary}\n")
            }
            sb.append("Note: ${item.note}\n")
            sb.append("----------------------------------------\n")
        }
        return sb.toString()
    }

    fun resetAllData() {
        repository.resetAllData()
        winsRepository.clearAll()
        badgeRepository.clearAll()
        _feedbackCount.value = 0
        _presetReportCount.value = 0
        _requestedGames.value = emptyList()
        _showPostCopyWinPrompt.value = false
        _shortcutPromptDismissed.value = false
        val repo = cloudRepo
        if (repo != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repo.clearAllCloudData()
            }
        }
        showCopiedToast(com.example.util.Localization.t("toast_everything_deleted", appLanguage.value))
    }

    fun buildFeedbackExportString(): String {
        val list = repository.getAllFeedbackSubmissions()
        if (list.isEmpty()) return com.example.util.Localization.t("no_feedback_export", appLanguage.value)

        val sb = StringBuilder()
        sb.append("=== ${AppConfig.APP_NAME.uppercase()} USER FEEDBACK EXPORT (${list.size} reports) ===\n\n")
        list.forEachIndexed { i, item ->
            val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(item.timestamp))
            sb.append("#${i + 1} [$date]\n")
            sb.append("Game: ${item.gameTitle}\n")
            sb.append("Rig: ${item.pcSpecs}\n")
            sb.append("Issue: ${item.issueDescription}\n")
            sb.append("----------------------------------------\n")
        }
        return sb.toString()
    }

    fun showCopiedToast(text: String = com.example.util.Localization.t("toast_copied", appLanguage.value)) {
        _copyMessage.value = text
    }

    fun clearCopiedToast() {
        _copyMessage.value = null
    }

    fun buildCopyableSettingsString(): String {
        val game = _selectedGame.value ?: return ""
        val preset = _currentPresetResult.value ?: return ""
        val pc = pcConfig.value

        val sb = StringBuilder()
        sb.append("=== ${AppConfig.APP_NAME.uppercase()} RECOMMENDED SETTINGS ===\n")
        sb.append("Game: ${game.name}\n")
        sb.append("System: ${pc.gpuModel} (${pc.vramGb}GB VRAM), ${pc.cpuTier.label}, ${pc.ramGb}GB RAM\n")
        sb.append("Target: ${pc.resolution} @ ${pc.targetFps} FPS (${pc.presetMode.label})\n")
        sb.append("Base Preset: ${preset.basePresetTierName} (${preset.estimatedTotalFpsBoost})\n")
        if (preset.hasInGameUpscaler) {
            sb.append("Upscaler: ${preset.upscalerRecommendation}\n")
        }
        preset.frameGenRecommendation?.let { sb.append("$it\n") }
        preset.antiCheatNote?.let { sb.append("Note: $it\n") }
        sb.append("\nGRAPHICS SETTINGS & HARDWARE PRIORITIES:\n")
        preset.settings.forEach {
            val gain = if (it.fpsGainEstimate.isNotBlank()) " | Est. Gain: ${it.fpsGainEstimate}" else ""
            sb.append("- ${it.label}: ${it.recommendedValue} [${it.hardwarePriority}$gain]\n")
            if (it.simpleDescription.isNotBlank()) {
                sb.append("  Info: ${it.simpleDescription}\n")
            }
        }
        sb.append("\nGenerated by ${AppConfig.APP_NAME} - ${AppConfig.APP_TAGLINE}")
        return sb.toString()
    }
}
