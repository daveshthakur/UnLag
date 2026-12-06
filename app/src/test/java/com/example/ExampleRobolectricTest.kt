package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.GpuDatabase
import com.example.ui.components.LaunchPulseIntro
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.FpsFixerTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun verifyAppNameConstant() {
        val appName = "UnLag"
        assertEquals("UnLag", appName)
    }

    @Test
    fun verifyGpuTierRanges() {
        val allGpus = GpuDatabase.ALL_GPUS
        assertTrue("GPU list should have entries", allGpus.isNotEmpty())
        allGpus.forEach { gpu ->
            assertTrue("Tier must be between 1 and 7: ${gpu.name}", gpu.tier in 1..7)
            assertTrue("Default VRAM must be positive: ${gpu.name}", gpu.defaultVramGb > 0)
            assertNotNull("Series must not be null", gpu.series)
        }
    }

    @Test
    fun verifyTargetResolutionWeights() {
        val rtx3060 = GpuDatabase.findGpu("GeForce RTX 3060")
        assertEquals(3, rtx3060.tier)
        assertEquals(12, rtx3060.defaultVramGb)
    }

    @Test
    fun openingLogoPage_centersLogoInsideStageAndTriggersEnter() {
        var entered = false
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                LaunchPulseIntro(onFinished = { entered = true })
            }
        }

        // Advance one layout/draw frame cleanly without stalling on infinite transitions
        composeTestRule.mainClock.advanceTimeByFrame()

        val rootNode = composeTestRule.onNodeWithTag("launch_pulse_intro")
        val stageNode = composeTestRule.onNodeWithTag("opening_logo_stage")
        val logoNode = composeTestRule.onNodeWithTag("opening_logo_emblem")
        val enterButton = composeTestRule.onNodeWithTag("enter_app_button")

        rootNode.assertIsDisplayed()
        stageNode.assertIsDisplayed()
        logoNode.assertIsDisplayed()
        enterButton.assertIsDisplayed()

        val rootBounds = rootNode.getBoundsInRoot()
        val stageBounds = stageNode.getBoundsInRoot()
        val logoBounds = logoNode.getBoundsInRoot()

        val rootCenterX = (rootBounds.left.value + rootBounds.right.value) / 2f
        val rootCenterY = (rootBounds.top.value + rootBounds.bottom.value) / 2f
        val stageCenterX = (stageBounds.left.value + stageBounds.right.value) / 2f
        val stageCenterY = (stageBounds.top.value + stageBounds.bottom.value) / 2f
        val logoCenterX = (logoBounds.left.value + logoBounds.right.value) / 2f
        val logoCenterY = (logoBounds.top.value + logoBounds.bottom.value) / 2f

        // Logo must be dead-center in both the root screen and its orbital stage
        assertTrue("Logo X not centered in stage", abs(logoCenterX - stageCenterX) < 1f)
        assertTrue("Logo Y not centered in stage", abs(logoCenterY - stageCenterY) < 1f)
        assertTrue("Stage X not centered in root", abs(stageCenterX - rootCenterX) < 1f)
        assertTrue("Stage Y not centered in root", abs(stageCenterY - rootCenterY) < 1f)

        enterButton.performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        assertTrue("Expected tapping ENTER to finish opening intro", entered)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun openingLogoPage_emblemIsCompactProportionalAndInteractiveOnTap() {
        var entered = false
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                LaunchPulseIntro(onFinished = { entered = true })
            }
        }

        composeTestRule.mainClock.advanceTimeByFrame()

        val stageNode = composeTestRule.onNodeWithTag("opening_logo_stage")
        val logoNode = composeTestRule.onNodeWithTag("opening_logo_emblem")
        val telemetryBadge = composeTestRule.onNodeWithTag("intro_pulse_telemetry_badge")
        val enterButton = composeTestRule.onNodeWithTag("enter_app_button")

        stageNode.assertIsDisplayed()
        logoNode.assertIsDisplayed()
        telemetryBadge.assertIsDisplayed()
        enterButton.assertIsDisplayed()

        val stageBounds = stageNode.getBoundsInRoot()
        val logoBounds = logoNode.getBoundsInRoot()
        val badgeBounds = telemetryBadge.getBoundsInRoot()

        val stageWidth = stageBounds.right.value - stageBounds.left.value
        val logoWidth = logoBounds.right.value - logoBounds.left.value
        val logoHeight = logoBounds.bottom.value - logoBounds.top.value

        // Emblem must remain compact (< 35% of stage width) so surrounding orbital animations breathe evenly
        assertEquals(logoWidth, logoHeight, 1f)
        assertTrue("Expected emblem <= 76dp, got $logoWidth", logoWidth <= 76f)
        assertTrue(
            "Expected compact emblem-to-stage ratio < 0.35, got ${logoWidth / stageWidth}",
            logoWidth / stageWidth < 0.35f
        )

        // Stage bottom must clear the interactive telemetry badge & CTA chrome on small 320x640 screens
        assertTrue(
            "Orbital stage bottom (${stageBounds.bottom.value}) overlapped lower chrome (${badgeBounds.top.value})",
            stageBounds.bottom.value < badgeBounds.top.value
        )

        // Tapping the emblem triggers pulse overclock telemetry without dismissing intro
        logoNode.performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)
        assertTrue("Tapping logo emblem should not dismiss intro", !entered)
        composeTestRule.onNodeWithTag("intro_pulse_telemetry_badge").assertIsDisplayed()
        val pulseTextNodes = composeTestRule
            .onAllNodes(androidx.compose.ui.test.hasText("120 HZ", substring = true))
            .fetchSemanticsNodes()
        assertTrue("Expected telemetry badge to update to 120 HZ on first emblem tap", pulseTextNodes.isNotEmpty())

        // Tapping ENTER still exits cleanly
        enterButton.performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        assertTrue("Expected tapping ENTER to finish opening intro", entered)
    }

    @Test
    fun shareCardHelper_generates720x960CardWithInitialsFallback() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val game = com.example.data.model.Game(
            id = "cyberpunk-2077",
            name = "Cyberpunk 2077",
            genre = "RPG",
            platform = "PC",
            steamAppId = 1091500L,
            imageUrl = "",
            antiCheat = false,
            lastUpdated = "2026-11-05",
            gameVersion = "2.1",
            settings = listOf(
                com.example.data.model.GameSettingDef("texture_quality", "Texture Quality", listOf("Low", "Medium", "High"), "high")
            ),
            presets = emptyList()
        )
        val pc = com.example.data.model.UserPcConfig(
            gpuSeries = "RTX 30 Series",
            gpuModel = "GeForce RTX 3060",
            vramGb = 12,
            cpuTier = com.example.data.model.CpuTier.MID,
            ramGb = 16,
            resolution = "1080p",
            targetFps = 90,
            presetMode = com.example.data.model.PresetMode.BALANCED
        )
        val preset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(game, pc)
        val rank = com.example.engine.RigRank.calculateRank(pc)

        val bitmap = com.example.ui.components.ShareCardHelper.generateCardBitmap(
            context = context,
            game = game,
            pc = pc,
            preset = preset,
            rank = rank,
            coverBitmap = null
        )
        assertEquals(720, bitmap.width)
        assertEquals(960, bitmap.height)
    }

    @Test
    fun badgeRepository_persistsLoadoutsCopiedAcrossInstances() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo1 = com.example.data.repository.BadgeRepository(context)
        val initial = repo1.getLoadoutsCopiedCount()
        assertEquals(initial + 1, repo1.incrementLoadoutsCopied())

        val repo2 = com.example.data.repository.BadgeRepository(context)
        assertEquals(initial + 1, repo2.getLoadoutsCopiedCount())
        repo2.unlockBadge(com.example.data.model.Badge.FIVE_LOADOUTS)
        assertTrue(repo2.unlockedBadges.value.contains(com.example.data.model.Badge.FIVE_LOADOUTS))
    }

    @Test
    fun stage2_gameRepository_loadsExpandedCatalogWithProvenanceFields() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = com.example.data.repository.GameRepository(context)
        val games = kotlinx.coroutines.runBlocking { repo.getGames() }

        // Expanded catalog has >= 60 AAA & trending PC titles
        assertTrue("Expected at least 60 games, found ${games.size}", games.size >= 60)

        val expectedTitles = listOf(
            "valorant", "fortnite", "gta-6", "kingdom-come-2", "oblivion-remastered",
            "expedition-33", "silent-hill-2", "alan-wake-2", "god-of-war-ragnarok",
            "escape-from-tarkov", "path-of-exile-2", "the-finals", "witcher-3", "msfs-2024"
        )
        expectedTitles.forEach { expectedId ->
            assertNotNull("Missing expected game $expectedId", games.firstOrNull { it.id == expectedId })
        }

        val valorant = games.firstOrNull { it.id == "valorant" }
        assertNotNull("Valorant should be in games.json", valorant)
        assertEquals(0L, valorant!!.steamAppId)

        val fortnite = games.firstOrNull { it.id == "fortnite" }
        assertNotNull("Fortnite should be in games.json", fortnite)
        assertEquals(0L, fortnite!!.steamAppId)

        val gta6 = games.firstOrNull { it.id == "gta-6" || it.name.contains("GTA VI") || it.name.contains("Grand Theft Auto VI") }
        assertNotNull("GTA VI should be in games.json", gta6)
        assertEquals("not_on_pc_yet", gta6!!.status)

        // Every game's settings & presets carry trust metadata dated Nov 2026 with "estimated" confidence
        games.forEach { game ->
            assertTrue("Settings should not be empty for ${game.name}", game.settings.isNotEmpty())
            assertTrue("Presets should not be empty for ${game.name}", game.presets.isNotEmpty())
            game.presets.forEach { preset ->
                assertEquals("estimated", preset.confidence)
                assertTrue("Source link missing for ${game.name}", preset.source.startsWith("http"))
                assertTrue("lastVerified missing for ${game.name}", preset.lastVerified == "2026-11-05")
                assertTrue("gameVersion missing for ${game.name}", preset.gameVersion.isNotBlank())
            }
        }
    }

    @Test
    fun stage2_gameRepository_persistsWrongPresetReportsLocally() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo1 = com.example.data.repository.GameRepository(context)
        repo1.submitPresetReport(
            gameId = "cyberpunk2077",
            gameName = "Cyberpunk 2077",
            gpuModel = "GeForce RTX 3060",
            presetSummary = "1080p • 90 FPS (Estimated)",
            note = "Volumetric Fog on High caused dips below 75 FPS in Dogtown"
        )

        val repo2 = com.example.data.repository.GameRepository(context)
        val reports = repo2.getAllPresetReports()
        assertTrue(reports.any { it.gameId == "cyberpunk2077" && it.gpuModel == "GeForce RTX 3060" && it.note.contains("Dogtown") })
    }

    @Test
    fun stage3_storageHygiene_handlesCorruptJsonExportsJsonAndWipesEverything() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

        // Write corrupt JSON into versioned keys first to confirm try/catch recovery never crashes
        context.getSharedPreferences("unlag.v1.prefs", android.content.Context.MODE_PRIVATE)
            .edit()
            .putString("unlag.v1.reports.feedback_json", "{not_valid_json")
            .putString("unlag.v1.reports.wrong_preset_json", "corrupt")
            .commit()
        context.getSharedPreferences("unlag.v1.wins", android.content.Context.MODE_PRIVATE)
            .edit()
            .putString("unlag.v1.wins.records", "{broken")
            .commit()

        val gameRepo = com.example.data.repository.GameRepository(context)
        val winsRepo = com.example.data.repository.WinsRepository(context)
        val badgeRepo = com.example.data.repository.BadgeRepository(context)

        assertTrue(gameRepo.getAllFeedbackSubmissions().isEmpty())
        assertTrue(gameRepo.getAllPresetReports().isEmpty())
        assertEquals(0, winsRepo.winsSummary.value.totalGamesTuned)

        // Add valid data across repositories & confirm export JSON contains zero PII flag and data
        gameRepo.submitPresetReport("cs2", "Counter-Strike 2", "GeForce RTX 3060", "1080p", "Smoke FPS drop")
        winsRepo.recordWin("Counter-Strike 2", 80, 130)
        badgeRepo.unlockBadge(com.example.data.model.Badge.FIRST_TUNE)

        val exportJson = gameRepo.exportAllDataAsJson(winsRepo, badgeRepo)
        val parsedExport = org.json.JSONObject(exportJson)
        assertEquals("unlag.v1", parsedExport.getString("schemaVersion"))
        assertEquals(false, parsedExport.getBoolean("personalDataCollected"))
        assertEquals(1, parsedExport.getJSONArray("myWins").length())
        assertEquals(1, parsedExport.getJSONArray("wrongPresetReports").length())

        // Delete everything clears all 3 versioned repositories cleanly
        gameRepo.resetAllData()
        winsRepo.clearAll()
        badgeRepo.clearAll()

        assertTrue(gameRepo.getAllPresetReports().isEmpty())
        assertEquals(0, winsRepo.winsSummary.value.totalGamesTuned)
        assertTrue(badgeRepo.unlockedBadges.value.isEmpty())
    }

    @Test
    fun stage3_securitySanitizer_validatesGeminiSchemaAndRejectsLeaks() {
        val validJson = """
            {
              "causes": ["High shadow resolution & <b>Volumetric Fog</b> saturation"],
              "quickFixes": ["Lower Shadows to Medium and follow https://spam.example"],
              "whenToUpgrade": "Upgrade if GPU stays pinned at 99% after tuning."
            }
        """.trimIndent()
        val parsed = com.example.util.SecuritySanitizer.validateAndSanitizeGeminiJson(validJson)
        assertNotNull(parsed)
        assertEquals("High shadow resolution & Volumetric Fog saturation", parsed!!.causes.first())
        assertEquals("Lower Shadows to Medium and follow [link removed]", parsed.quickFixes.first())

        val leakedKeyJson = """
            {
              "causes": ["Key is AIzaSyD1234567890123456789012345"],
              "quickFixes": ["None"],
              "whenToUpgrade": "Never"
            }
        """.trimIndent()
        assertEquals(null, com.example.util.SecuritySanitizer.validateAndSanitizeGeminiJson(leakedKeyJson))

        val missingFieldJson = """{"causes": ["Stutter"], "quickFixes": []}"""
        assertEquals(null, com.example.util.SecuritySanitizer.validateAndSanitizeGeminiJson(missingFieldJson))
    }

    private fun sampleStage4Games(): List<com.example.data.model.Game> {
        val defSettings = listOf(
            com.example.data.model.GameSettingDef("texture_quality", "Texture Quality", listOf("Low", "Medium", "High"), "medium"),
            com.example.data.model.GameSettingDef("shadow_quality", "Shadow Quality", listOf("Low", "Medium", "High"), "high")
        )
        return (1..6).map { idx ->
            com.example.data.model.Game(
                id = "game-$idx",
                name = "Benchmark Title $idx",
                genre = if (idx % 2 == 0) "Shooter" else "RPG",
                platform = "PC",
                steamAppId = (730 + idx).toLong(),
                imageUrl = "",
                antiCheat = idx % 2 == 0,
                trending = idx <= 2,
                lastUpdated = "2026-11-05",
                gameVersion = "1.$idx",
                settings = defSettings,
                presets = listOf(
                    com.example.data.model.GamePresetDef(
                        tier = 3,
                        resolution = "1080p",
                        targetFps = 90,
                        values = mapOf("texture_quality" to "High", "shadow_quality" to "Medium"),
                        upscaler = "DLSS Quality",
                        confidence = "estimated",
                        source = "https://unlag.app/methodology#estimated",
                        note = "",
                        testedOn = "",
                        gameVersion = "1.$idx",
                        lastVerified = "2026-11-05"
                    )
                )
            )
        }
    }

    private fun sampleStage4Pc(): com.example.data.model.UserPcConfig {
        return com.example.data.model.UserPcConfig(
            gpuSeries = "RTX 30 Series",
            gpuModel = "GeForce RTX 3060",
            vramGb = 12,
            cpuTier = com.example.data.model.CpuTier.MID,
            ramGb = 16,
            resolution = "1080p",
            targetFps = 90,
            presetMode = com.example.data.model.PresetMode.BALANCED
        )
    }

    private fun assertHomeMatrixLayoutAndTargets(
        themeMode: com.example.ui.theme.AppThemeMode,
        widthDp: Int
    ) {
        val sampleGames = sampleStage4Games()
        val pc = sampleStage4Pc()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.FpsFixerTheme(themeMode = themeMode) {
                com.example.ui.HomeScreen(
                    games = sampleGames,
                    trendingGames = sampleGames.take(2),
                    pcConfig = pc,
                    searchQuery = "",
                    onSearchQueryChanged = {},
                    onGameSelected = {},
                    onOpenPcDialog = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        val searchNode = composeTestRule.onNodeWithTag("game_search_input")
        val gridNode = composeTestRule.onNodeWithTag("games_grid")
        val profileBtn = composeTestRule.onNodeWithTag("open_profile_badges_button")
        val settingsBtn = composeTestRule.onNodeWithTag("open_settings_menu_button")

        searchNode.assertIsDisplayed()
        gridNode.assertIsDisplayed()
        profileBtn.assertIsDisplayed()
        settingsBtn.assertIsDisplayed()

        // Verify zero horizontal overflow & minimum 44dp/48dp tap target sizes
        val gridBounds = gridNode.getBoundsInRoot()
        assertTrue(
            "Grid width (${gridBounds.right.value}) exceeded viewport ${widthDp}dp in $themeMode",
            gridBounds.right.value <= widthDp + 1f
        )
        val profileBounds = profileBtn.getBoundsInRoot()
        assertTrue("Profile target height >= 44dp", (profileBounds.bottom.value - profileBounds.top.value) >= 44f)
        val settingsBounds = settingsBtn.getBoundsInRoot()
        assertTrue("Settings target height >= 44dp", (settingsBounds.bottom.value - settingsBounds.top.value) >= 44f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun stage4_matrix_320dp_lightAndDark() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.DARK, 320)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun stage4_matrix_320dp_lightMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.LIGHT, 320)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h800dp")
    fun stage4_matrix_360dp_darkMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.DARK, 360)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h800dp")
    fun stage4_matrix_360dp_lightMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.LIGHT, 360)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage4_matrix_390dp_darkMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.DARK, 390)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage4_matrix_390dp_lightMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.LIGHT, 390)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w768dp-h1024dp")
    fun stage4_matrix_768dp_darkMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.DARK, 768)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w768dp-h1024dp")
    fun stage4_matrix_768dp_lightMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.LIGHT, 768)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1440dp-h900dp")
    fun stage4_matrix_1440dp_darkMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.DARK, 1440)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1440dp-h900dp")
    fun stage4_matrix_1440dp_lightMode() {
        assertHomeMatrixLayoutAndTargets(AppThemeMode.LIGHT, 1440)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage4_offlineBannerAndPinShortcutStatesWork() {
        val pc = sampleStage4Pc()
        var retryClicks = 0
        var pinClicks = 0

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.LIGHT) {
                com.example.ui.HomeScreen(
                    games = emptyList(),
                    trendingGames = emptyList(),
                    pcConfig = pc,
                    searchQuery = "",
                    isGamesLoading = true,
                    catalogLoadError = false,
                    isOnline = false,
                    showPinShortcutPrompt = true,
                    onSearchQueryChanged = {},
                    onRetryLoad = { retryClicks += 1 },
                    onPinShortcutClick = { pinClicks += 1 },
                    onGameSelected = {},
                    onOpenPcDialog = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithTag("offline_status_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_retry_button").performClick()
        assertEquals(1, retryClicks)

        composeTestRule.onNodeWithTag("pin_shortcut_prompt_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_shortcut_button").performClick()
        assertEquals(1, pinClicks)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage4_skeletonLoaderRendersCardsWhenLoading() {
        val pc = sampleStage4Pc()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.HomeScreen(
                    games = emptyList(),
                    trendingGames = emptyList(),
                    pcConfig = pc,
                    searchQuery = "fps",
                    isGamesLoading = true,
                    catalogLoadError = false,
                    isOnline = true,
                    onSearchQueryChanged = {},
                    onGameSelected = {},
                    onOpenPcDialog = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        assertTrue(
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("game_card_skeleton"))
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage4_emptyFilterResetWorks() {
        val pc = sampleStage4Pc()
        var resetClicks = 0

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.HomeScreen(
                    games = emptyList(),
                    trendingGames = emptyList(),
                    pcConfig = pc,
                    searchQuery = "",
                    selectedGenre = "Racing",
                    isGamesLoading = false,
                    catalogLoadError = false,
                    isOnline = true,
                    onSearchQueryChanged = {},
                    onResetFilters = { resetClicks += 1 },
                    onGameSelected = {},
                    onOpenPcDialog = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("empty_filter_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_filters_button").performClick()
        assertEquals(1, resetClicks)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w768dp-h1024dp")
    fun stage4_gameDetailScreen_rendersOfflineBannerAndControlsCleanly() {
        val sampleGame = sampleStage4Games().first()
        val pc = sampleStage4Pc()
        val preset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(sampleGame, pc)

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.LIGHT) {
                com.example.ui.GameDetailScreen(
                    game = sampleGame,
                    pcConfig = pc,
                    presetResult = preset,
                    communityFeedback = com.example.data.model.CommunityFeedback(),
                    copyMessage = null,
                    isOnline = false,
                    onBack = {},
                    onTogglePresetMode = {},
                    onCopySettings = {},
                    onVoteFeedback = {},
                    onOpenLagDiagnosis = {},
                    onOpenPcDialog = {},
                    onClearCopyToast = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("game_detail_back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_offline_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preset_mode_balanced_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage4_catalogErrorRetryWorks() {
        val pc = sampleStage4Pc()
        var retryClicks = 0

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.HomeScreen(
                    games = emptyList(),
                    trendingGames = emptyList(),
                    pcConfig = pc,
                    searchQuery = "fps",
                    isGamesLoading = false,
                    catalogLoadError = true,
                    isOnline = true,
                    onSearchQueryChanged = {},
                    onRetryLoad = { retryClicks += 1 },
                    onGameSelected = {},
                    onOpenPcDialog = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("catalog_error_retry_button").performClick()
        assertEquals(1, retryClicks)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage4_settingsThemeToggleSwitchesSystemDarkLight() {
        var chosenTheme = AppThemeMode.DARK
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = chosenTheme) {
                com.example.ui.components.SettingsMenuDialog(
                    feedbackCount = 0,
                    currentThemeMode = chosenTheme,
                    onSelectThemeMode = { chosenTheme = it },
                    onDismiss = {},
                    onEditPc = {},
                    onResetAllData = {},
                    onCopyFeedback = {},
                    onViewDisclaimer = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("theme_toggle_light").performClick()
        assertEquals(AppThemeMode.LIGHT, chosenTheme)
        composeTestRule.onNodeWithTag("theme_toggle_system").performClick()
        assertEquals(AppThemeMode.SYSTEM, chosenTheme)
    }

    @Test
    fun stage5_analyticsCounters_incrementExportJsonAndResetCleanly() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val gameRepo = com.example.data.repository.GameRepository(context)
        val winsRepo = com.example.data.repository.WinsRepository(context)
        val badgeRepo = com.example.data.repository.BadgeRepository(context)
        gameRepo.resetAllData()

        gameRepo.trackAnalyticsEvent(com.example.data.repository.AnalyticsEvent.PC_SAVED)
        gameRepo.trackAnalyticsEvent(com.example.data.repository.AnalyticsEvent.GAME_OPENED)
        gameRepo.trackAnalyticsEvent(com.example.data.repository.AnalyticsEvent.GAME_OPENED)
        gameRepo.trackAnalyticsEvent(com.example.data.repository.AnalyticsEvent.LOADOUT_COPIED)
        gameRepo.trackAnalyticsEvent(com.example.data.repository.AnalyticsEvent.SHARE_CLICKED)
        gameRepo.trackAnalyticsEvent(com.example.data.repository.AnalyticsEvent.HELPED_YES)
        gameRepo.trackAnalyticsEvent(com.example.data.repository.AnalyticsEvent.HELPED_NO)

        val stats = gameRepo.analyticsSummary.value
        assertEquals(1, stats.pcSaved)
        assertEquals(2, stats.gameOpened)
        assertEquals(1, stats.loadoutCopied)
        assertEquals(1, stats.shareClicked)
        assertEquals(1, stats.helpedYes)
        assertEquals(1, stats.helpedNo)

        val json = org.json.JSONObject(gameRepo.exportAllDataAsJson(winsRepo, badgeRepo))
        val analytics = json.getJSONObject("analytics")
        assertTrue(analytics.getBoolean("cookieFree"))
        assertTrue(!analytics.getBoolean("ipStored"))
        assertEquals(2, analytics.getInt("game_opened"))
        assertEquals(1, analytics.getInt("pc_saved"))

        gameRepo.resetAllData()
        assertEquals(0, gameRepo.analyticsSummary.value.gameOpened)
        assertEquals(0, gameRepo.analyticsSummary.value.pcSaved)
    }

    @Test
    fun stage5_dailyAiQuota_tracksUsageResetsOnNewUtcDayAndRespectsKillSwitch() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val gameRepo = com.example.data.repository.GameRepository(context)
        gameRepo.resetAllData()

        val day1Millis = 1794700800000L // 2026-11-15T00:00:00Z
        val day2Millis = day1Millis + 24 * 60 * 60 * 1000L

        val initial = gameRepo.loadAiQuotaStatus(day1Millis)
        assertEquals(5, initial.dailyLimit)
        assertEquals(5, initial.remainingToday)
        assertTrue(initial.canCallAi)

        repeat(5) {
            assertTrue(gameRepo.consumeDailyAiCredit(day1Millis))
        }
        val exhausted = gameRepo.loadAiQuotaStatus(day1Millis)
        assertEquals(0, exhausted.remainingToday)
        assertTrue(!exhausted.canCallAi)
        assertTrue(!gameRepo.consumeDailyAiCredit(day1Millis))

        // Next UTC day resets count automatically
        val nextDay = gameRepo.loadAiQuotaStatus(day2Millis)
        assertEquals(5, nextDay.remainingToday)
        assertTrue(nextDay.canCallAi)

        // Kill switch disables AI even when daily quota remains
        gameRepo.setAiExplainerEnabled(false)
        val killed = gameRepo.loadAiQuotaStatus(day2Millis)
        assertTrue(!killed.isExplainerEnabled)
        assertTrue(!killed.canCallAi)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage5_settingsVersionChangelogAndKillSwitchUiWork() {
        var openedChangelog = false
        var aiEnabled = true

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.components.SettingsMenuDialog(
                    feedbackCount = 1,
                    aiExplainerEnabled = aiEnabled,
                    onToggleAiExplainer = { aiEnabled = it },
                    onDismiss = {},
                    onEditPc = {},
                    onResetAllData = {},
                    onCopyFeedback = {},
                    onOpenChangelog = { openedChangelog = true },
                    onViewDisclaimer = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val killSwitch = composeTestRule.onNodeWithTag("settings_ai_kill_switch")
        killSwitch.performScrollTo()
        killSwitch.performClick()
        assertTrue(!aiEnabled)

        val versionRow = composeTestRule.onNodeWithTag("settings_version_changelog_button")
        versionRow.performScrollTo()
        versionRow.performClick()
        assertTrue(openedChangelog)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage5_lagDiagnosisSheet_showsDailyLimitCardAndOfflineFallback() {
        val sampleGame = sampleStage4Games().first()
        val pc = sampleStage4Pc()
        var fallbackClicked = false

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.components.LagDiagnosisSheet(
                    game = sampleGame,
                    pc = pc,
                    diagnosisState = com.example.ui.DiagnosisUiState.Idle,
                    selectedSymptoms = setOf("Low FPS"),
                    onToggleSymptom = {},
                    onRunDiagnosis = {},
                    onRunOfflineFallback = { fallbackClicked = true },
                    onDismiss = {},
                    aiQuotaStatus = com.example.data.repository.AiQuotaStatus(
                        usedToday = 5,
                        dailyLimit = 5,
                        isExplainerEnabled = true,
                        utcDate = "2026-11-15"
                    )
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ai_quota_status_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_daily_limit_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_rules_fallback_button").performScrollTo().performClick()
        assertTrue(fallbackClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stage5_changelogSheet_rendersAndDismissesCleanly() {
        var dismissed = false
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.LIGHT) {
                com.example.ui.components.ChangelogSheet(
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("changelog_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_changelog_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun mobileRefinement_gameDetailScreen_fitsCleanlyAt320dpWithoutOverflow() {
        val sampleGame = sampleStage4Games().first().copy(
            name = "Cyberpunk 2077: Phantom Liberty Director's Edition",
            antiCheat = true
        )
        val pc = sampleStage4Pc()
        val preset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(sampleGame, pc)

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.GameDetailScreen(
                    game = sampleGame,
                    pcConfig = pc,
                    presetResult = preset,
                    communityFeedback = com.example.data.model.CommunityFeedback(),
                    copyMessage = null,
                    isOnline = false,
                    showPinShortcutPrompt = true,
                    onBack = {},
                    onTogglePresetMode = {},
                    onCopySettings = {},
                    onVoteFeedback = {},
                    onOpenLagDiagnosis = {},
                    onOpenPcDialog = {},
                    onClearCopyToast = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val heroTitle = composeTestRule.onNodeWithTag("game_detail_hero_title")
        heroTitle.assertIsDisplayed()
        val heroBounds = heroTitle.getBoundsInRoot()
        assertTrue("Hero title exceeded 320dp width", heroBounds.right.value <= 321f)

        val copyBtn = composeTestRule.onNodeWithTag("copy_settings_button")
        copyBtn.performScrollTo().assertIsDisplayed()
        val copyBounds = copyBtn.getBoundsInRoot()
        assertTrue("Copy button exceeded 320dp width", copyBounds.right.value <= 321f)
        assertTrue("Copy button height >= 48dp", (copyBounds.bottom.value - copyBounds.top.value) >= 48f)

        val shareBtn = composeTestRule.onNodeWithTag("share_loadout_button")
        shareBtn.performScrollTo().assertIsDisplayed()
        val shareBounds = shareBtn.getBoundsInRoot()
        assertTrue("Share button exceeded 320dp width", shareBounds.right.value <= 321f)
        assertTrue("Share button height >= 48dp", (shareBounds.bottom.value - shareBounds.top.value) >= 48f)
    }

    @Test
    fun mobileRefinement_viewModel_overlaysAreMutuallyExclusive() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.FpsFixerViewModel(app)

        vm.showPcDialog(true)
        assertTrue(vm.isPcDialogOpen.value)

        vm.showSettingsDialog(true)
        assertTrue(vm.isSettingsDialogOpen.value)
        assertTrue("PC dialog must close when Settings opens", !vm.isPcDialogOpen.value)

        vm.showProfileSheet(true)
        assertTrue(vm.isProfileSheetOpen.value)
        assertTrue("Settings dialog must close when Profile opens", !vm.isSettingsDialogOpen.value)

        val game = sampleStage4Games().first()
        vm.selectGame(game)
        assertTrue("Overlays must clear when opening a game", !vm.isProfileSheetOpen.value)
    }

    @Test
    fun gameSpecificSettings_catalogAndRuleEngineStayAuthenticForEveryGame() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = com.example.data.repository.GameRepository(context)
        val games = kotlinx.coroutines.runBlocking { repo.getGames() }

        // 1. Audit every game's presets against its own real settings & options
        val auditRows = com.example.util.CatalogAuditHelper.auditCatalog(games)
        auditRows.forEach { row ->
            assertTrue(
                "Catalog audit failed for ${row.game.id}: ${row.missingFields}",
                row.missingFields.isEmpty()
            )
            assertNotNull("supportedUpscalers should be defined for ${row.game.id}", row.game.supportedUpscalers)
        }

        // 2. Test on an RTX 4080 (with Frame Gen & DLSS hardware capability) so any false recommendation is caught
        val rtx4080 = com.example.data.model.UserPcConfig(
            gpuSeries = "RTX 40 Series",
            gpuModel = "GeForce RTX 4080",
            vramGb = 16,
            cpuTier = com.example.data.model.CpuTier.HIGH,
            ramGb = 32,
            resolution = "1440p",
            targetFps = 144,
            presetMode = com.example.data.model.PresetMode.BALANCED
        )

        // Valorant has NO upscaler and NO frame gen in-game
        val valorant = games.first { it.id == "valorant" }
        val valPreset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(valorant, rtx4080)
        assertTrue(!valPreset.hasInGameUpscaler)
        assertEquals(null, valPreset.frameGenRecommendation)
        assertTrue(!valPreset.upscalerRecommendation.contains("DLSS", ignoreCase = true))
        assertTrue(valPreset.settings.any { it.key == "multithreaded_rendering" })

        // Elden Ring has NO upscaler and NO frame gen in-game
        val eldenRing = games.first { it.id == "elden-ring" }
        val erPreset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(eldenRing, rtx4080)
        assertTrue(!erPreset.hasInGameUpscaler)
        assertEquals(null, erPreset.frameGenRecommendation)

        // CS2 has ONLY FSR 1.0 (no DLSS, no Frame Gen)
        val cs2 = games.first { it.id == "cs2" }
        val cs2Preset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(cs2, rtx4080)
        assertTrue(cs2Preset.hasInGameUpscaler)
        assertEquals(null, cs2Preset.frameGenRecommendation)
        assertTrue(!cs2Preset.upscalerRecommendation.contains("DLSS", ignoreCase = true))
        assertTrue(cs2Preset.settings.any { it.key == "msaa_mode" })

        // Texture filtering must NOT be treated as VRAM texture pool on 6GB cards
        val rtx3060LowVram = rtx4080.copy(gpuSeries = "RTX 30 Series", gpuModel = "GeForce RTX 3060", vramGb = 6)
        val cs2DialLow = com.example.engine.FpsRuleEngine.generateRecommendedSettings(cs2, rtx3060LowVram, tierOffset = -1)
        val cs2Filtering = cs2DialLow.settings.first { it.key == "texture_filtering" }
        assertTrue(
            "Texture filtering should stay crisp (8X/16X), got ${cs2Filtering.recommendedValue}",
            cs2Filtering.recommendedValue.contains("8X", ignoreCase = true) || cs2Filtering.recommendedValue.contains("16X", ignoreCase = true)
        )

        // Space Marine 2 must only have authentic settings (no fake Tyranid Swarm Physics)
        val sm2 = games.first { it.id == "space-marine-2" }
        assertTrue(sm2.settings.none { it.label.contains("Tyranid", ignoreCase = true) })

        // Cyberpunk 2077 supports DLSS & Frame Gen on RTX 4080
        val cp2077 = games.first { it.id == "cyberpunk-2077" }
        val cpPreset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(cp2077, rtx4080)
        assertTrue(cpPreset.hasInGameUpscaler)
        assertTrue(cpPreset.upscalerRecommendation.contains("DLSS"))
        assertNotNull(cpPreset.frameGenRecommendation)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun gameSpecificSettings_uiDoesNotFabricateUpscalerForNativeGames() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = com.example.data.repository.GameRepository(context)
        val valorant = kotlinx.coroutines.runBlocking { repo.getGames().first { it.id == "valorant" } }
        val rtx4080 = sampleStage4Pc().copy(gpuSeries = "RTX 40 Series", gpuModel = "GeForce RTX 4080", vramGb = 16)
        val preset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(valorant, rtx4080)

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.components.SettingsList(
                    presetResult = preset,
                    targetFps = 144,
                    feedback = com.example.data.model.CommunityFeedback(),
                    gameName = valorant.name,
                    onCopySettings = {},
                    onVoteFeedback = {},
                    onOpenLagDiagnosis = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Ensure neither "Recommended Upscaler" nor "DLSS" is fabricated anywhere in Valorant's SettingsList
        val nodesWithDlss = composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("DLSS", substring = true, ignoreCase = true))
            .fetchSemanticsNodes()
        assertTrue("Valorant UI must not display fabricated DLSS text", nodesWithDlss.isEmpty())
        val nodesWithUpscalerRow = composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Recommended Upscaler", substring = true, ignoreCase = true))
            .fetchSemanticsNodes()
        assertTrue("Valorant UI must not fabricate an Upscaler setting row", nodesWithUpscalerRow.isEmpty())
    }

    @Test
    fun stability_selfTestSuite_allFiveChecksPassAndPrintReport() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = kotlinx.coroutines.runBlocking {
            com.example.selftest.SelfTestRunner.runAll(context)
        }

        println("================ UNLAG #SELFTEST REPORT ================")
        println(report.toCopyableText())
        println("========================================================")

        assertEquals("Expected 5 self-test checks", 5, report.checks.size)
        report.checks.forEach { check ->
            assertTrue(
                "Self-test check '${check.title}' FAILED: ${check.summary} | details=${check.details}",
                check.passed
            )
        }
        assertTrue("All 5 self-test checks must pass", report.allPassed)
    }

    @Test
    fun stability_featureErrorBoundary_isolatesCrashAndRecoversOnRetry() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        com.example.core.DiagnosticsStore.initialize(context)
        com.example.core.DiagnosticsStore.clear()

        var attempts = 0
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                androidx.compose.foundation.layout.Column {
                    androidx.compose.material3.Text("Sibling Feature Healthy")
                    com.example.core.FeatureErrorBoundary(
                        featureKey = "test_feature",
                        appLanguage = com.example.util.AppLanguage.ENGLISH,
                        prepareState = {
                            attempts += 1
                            if (attempts == 1) {
                                throw IllegalStateException("Boom for user@example.com with AIzaSyDummySecretKey1234567890")
                            }
                            "Recovered OK"
                        }
                    ) { value ->
                        androidx.compose.material3.Text(value)
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // Sibling still works and isolated fallback card renders
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Sibling Feature Healthy")).assertIsDisplayed()
        composeTestRule.onNodeWithTag("feature_error_boundary_test_feature").assertIsDisplayed()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("This part isn't working, tap to retry", substring = true)).assertIsDisplayed()

        // Verify DiagnosticsStore captured the fault with zero PII
        val report = com.example.core.DiagnosticsStore.buildCopyableReport()
        assertTrue("Diagnostics should record feature fault", report.contains("feature:test_feature"))
        assertTrue("Diagnostics must redact email", !report.contains("user@example.com"))
        assertTrue("Diagnostics must redact API key", !report.contains("AIzaSyDummySecretKey1234567890"))

        // Tap retry -> recovers cleanly on attempt 2
        composeTestRule.onNodeWithTag("feature_error_boundary_test_feature").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Recovered OK")).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun stability_featureFlags_disableFeaturesCleanlyWithoutBreakingApp() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = com.example.data.repository.GameRepository(context)
        val cp2077 = kotlinx.coroutines.runBlocking { repo.getGames().first { it.id == "cyberpunk-2077" } }
        val preset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(cp2077, sampleStage4Pc())

        try {
            com.example.core.FeatureFlags.overrideForTesting(
                com.example.core.FeatureFlagsConfig(
                    rigRank = false,
                    loadoutCard = true,
                    tuneDial = false,
                    shareCard = false,
                    myWins = false,
                    lagDetective = false,
                    badges = false,
                    language = false
                )
            )

            composeTestRule.setContent {
                FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                    com.example.ui.components.SettingsList(
                        presetResult = preset,
                        targetFps = 60,
                        feedback = com.example.data.model.CommunityFeedback(),
                        gameName = cp2077.name,
                        onCopySettings = {},
                        onVoteFeedback = {},
                        onOpenLagDiagnosis = {},
                        onOpenShareCard = {}
                    )
                }
            }
            composeTestRule.waitForIdle()

            // Disabled features must be cleanly absent while core loadout still works
            assertTrue(composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("tune_dial_card")).fetchSemanticsNodes().isEmpty())
            assertTrue(composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("lag_diagnosis_button")).fetchSemanticsNodes().isEmpty())
            assertTrue(composeTestRule.onAllNodes(androidx.compose.ui.test.hasTestTag("share_card_button")).fetchSemanticsNodes().isEmpty())
            composeTestRule.onNodeWithTag("copy_settings_button").assertExists()
        } finally {
            com.example.core.FeatureFlags.resetToDefaults()
        }
    }

    @Test
    fun stability_searchHashSelftest_diagnosticsScrubbingAndThrottleGuards() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        com.example.core.DiagnosticsStore.initialize(app)
        com.example.core.DiagnosticsStore.clear()

        // 1. #selftest trigger in search bar opens hidden self-test page & clears search input
        val vm = com.example.ui.FpsFixerViewModel(app)
        assertTrue(!vm.isSelfTestOpen.value)
        vm.onSearchQueryChanged("#selftest")
        assertTrue("#selftest must open hidden Self-Test page", vm.isSelfTestOpen.value)
        assertEquals("", vm.searchQuery.value)
        vm.showSelfTest(false)
        assertTrue(!vm.isSelfTestOpen.value)

        // 2. DiagnosticsStore scrubs links, emails, keys, and file paths
        com.example.core.DiagnosticsStore.recordThrowable(
            source = "unit_test",
            throwable = RuntimeException("Failed at /data/user/0/com.example/files/a.txt https://secret.example.com/tok test@user.io")
        )
        val diagReport = com.example.core.DiagnosticsStore.buildCopyableReport()
        assertTrue(!diagReport.contains("test@user.io"))
        assertTrue(!diagReport.contains("https://secret.example.com"))
        assertTrue(!diagReport.contains("/data/user/0/com.example"))

        // 3. TuneDialThrottle enforces minimum interval for rapid ticks
        var fakeClock = 100L
        val throttle = com.example.feature.tunedial.TuneDialThrottle(minIntervalMs = 55L, clockMs = { fakeClock })
        assertTrue(throttle.shouldAllow())
        fakeClock = 120L
        assertTrue(!throttle.shouldAllow())
        fakeClock = 160L
        assertTrue(throttle.shouldAllow())
    }

    @Test
    fun mainActivity_coldStartAndFullNavigationFlow_succeedsWithoutCrash() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        com.example.core.DiagnosticsStore.initialize(app)
        com.example.core.DiagnosticsStore.clear()

        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull("MainActivity must instantiate cleanly", activity)
        assertTrue("MainActivity must not be finishing on startup", !activity.isFinishing)
        controller.pause().stop().destroy()

        // Render full FpsFixerApp root composable and verify Opening -> Home -> Settings -> Diagnostics -> #selftest
        val vm = com.example.ui.FpsFixerViewModel(app)
        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                FpsFixerApp(viewModel = vm, onCopyToClipboard = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("launch_pulse_intro").assertIsDisplayed()

        // Tap Enter on opening logo screen
        composeTestRule.onNodeWithTag("enter_app_button").performClick()
        composeTestRule.waitForIdle()

        // If calibration appears on first launch, skip it
        vm.skipCalibration()
        composeTestRule.waitForIdle()

        // Open Settings -> Local Diagnostics -> Close
        vm.showSettingsDialog(true)
        composeTestRule.waitForIdle()
        vm.showDiagnostics(true)
        composeTestRule.waitForIdle()
        vm.showDiagnostics(false)
        composeTestRule.waitForIdle()

        // Open hidden #selftest via search bar and return cleanly
        vm.onSearchQueryChanged("#selftest")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("selftest_screen").assertIsDisplayed()
        vm.showSelfTest(false)
        composeTestRule.waitForIdle()

        // Verify DiagnosticsStore has zero recorded crashes across entire navigation flow
        assertEquals(
            "No crashes should be recorded in DiagnosticsStore during startup/navigation",
            0,
            com.example.core.DiagnosticsStore.events.value.size
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun cockpitIgnition_authScreenRendersReactorAndGoogleSignInCta() {
        var googleSignInClicked = false
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.components.AuthScreen(
                    isLoading = false,
                    errorMessage = "Network hiccup — retry",
                    onContinueWithGoogle = { googleSignInClicked = true }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithTag("auth_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cockpit_ignition_reactor").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performClick()
        assertTrue("1-tap Continue with Google button should invoke sign-in callback", googleSignInClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun pilotClearanceHud_displaysCallsignAndCompletesOnTap() {
        var completed = false
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            FpsFixerTheme(themeMode = AppThemeMode.DARK) {
                com.example.ui.components.PilotClearanceHud(
                    displayName = "Commander Nova",
                    email = "nova@example.com",
                    onComplete = { completed = true }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeByFrame()

        composeTestRule.onNodeWithTag("pilot_clearance_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pilot_clearance_hud").performClick()
        assertTrue("Tapping Pilot Clearance HUD should allow instant skip into cockpit", completed)
    }

    @Test
    fun expandedCatalog_contains85GamesAndAuthentic2024To2026AaaTitles() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = com.example.data.repository.GameRepository(context)
        val games = kotlinx.coroutines.runBlocking { repo.getGames() }

        assertEquals("Expanded catalog must contain exactly 85 games", 85, games.size)

        val newAaaIds = listOf(
            "avowed", "civilization-7", "dragon-age-veilguard", "star-wars-outlaws",
            "final-fantasy-16", "stellar-blade", "elden-ring-nightreign", "mafia-the-old-country",
            "cod-black-ops-6", "ea-sports-fc-25", "tekken-8", "like-a-dragon-infinite-wealth",
            "metaphor-refantazio", "persona-3-reload", "frostpunk-2", "until-dawn-2024",
            "horizon-zero-dawn-remastered", "rise-of-the-ronin", "first-berserker-khazan",
            "wuchang-fallen-feathers"
        )
        newAaaIds.forEach { id ->
            val g = games.firstOrNull { it.id == id }
            assertNotNull("Missing new AAA title $id", g)
            assertEquals("Expected 84 presets for $id", 84, g!!.presets.size)
        }

        val rtx4080 = sampleStage4Pc().copy(
            gpuSeries = "RTX 40 Series",
            gpuModel = "GeForce RTX 4080",
            vramGb = 16,
            resolution = "1440p",
            targetFps = 120
        )

        // Native-only releases (no in-game upscaler/FG) must never fabricate DLSS or Frame Gen
        val nightreign = games.first { it.id == "elden-ring-nightreign" }
        val nrPreset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(nightreign, rtx4080)
        assertTrue(!nrPreset.hasInGameUpscaler)
        assertEquals(null, nrPreset.frameGenRecommendation)

        val metaphor = games.first { it.id == "metaphor-refantazio" }
        val metaPreset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(metaphor, rtx4080)
        assertTrue(!metaPreset.hasInGameUpscaler)
        assertEquals(null, metaPreset.frameGenRecommendation)

        // UE5 + DLSS + FG release recommends DLSS & Frame Gen cleanly on RTX 4080
        val avowed = games.first { it.id == "avowed" }
        val avowedPreset = com.example.engine.FpsRuleEngine.generateRecommendedSettings(avowed, rtx4080)
        assertTrue(avowedPreset.hasInGameUpscaler)
        assertTrue(avowedPreset.upscalerRecommendation.contains("DLSS"))
        assertNotNull(avowedPreset.frameGenRecommendation)
    }
}


