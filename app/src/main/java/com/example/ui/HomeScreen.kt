package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.Game
import com.example.data.model.UserPcConfig
import com.example.ui.components.FpsArcGaugeHero
import com.example.ui.components.GameCard
import com.example.ui.components.GameCardSkeleton
import com.example.ui.theme.CyberGradients
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.ImageLoaderProvider
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing
import com.example.util.rememberIsReducedMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    games: List<Game>,
    trendingGames: List<Game> = emptyList(),
    pcConfig: UserPcConfig,
    searchQuery: String,
    selectedGenre: String = "All",
    sortOption: String = "Trending",
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    isDisclaimerBannerVisible: Boolean = true,
    isGamesLoading: Boolean = false,
    catalogLoadError: Boolean = false,
    isOnline: Boolean = true,
    showPinShortcutPrompt: Boolean = false,
    gridState: LazyGridState = rememberLazyGridState(),
    onSearchQueryChanged: (String) -> Unit,
    onGenreSelected: (String) -> Unit = {},
    onSortOptionChanged: (String) -> Unit = {},
    onTogglePresetMode: () -> Unit = {},
    onCycleTargetFps: () -> Unit = {},
    onDismissDisclaimer: () -> Unit = {},
    onRetryLoad: () -> Unit = {},
    onResetFilters: () -> Unit = {},
    onPinShortcutClick: () -> Unit = {},
    onDismissPinShortcut: () -> Unit = {},
    onRequestGame: (String) -> Unit = {},
    onOpenSettingsDialog: () -> Unit = {},
    onOpenFeedbackDialog: () -> Unit = {},
    onGameSelected: (Game) -> Unit,
    onOpenPcDialog: () -> Unit,
    onOpenProfileSheet: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenChangelog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val lang = appLanguage
    val isReducedMotion = rememberIsReducedMotion()
    val isLifecycleResumed = com.example.util.rememberIsLifecycleResumed()

    val isGridScrolling by remember(gridState) {
        derivedStateOf { gridState.isScrollInProgress }
    }
    val isHeroVisible by remember(gridState) {
        derivedStateOf { gridState.firstVisibleItemIndex == 0 }
    }

    val logoPulseScaleState: androidx.compose.runtime.State<Float> = if (isReducedMotion || !isLifecycleResumed || isGridScrolling) {
        remember { androidx.compose.runtime.mutableFloatStateOf(1.0f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "brand_logo_ambient")
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "logo_scale_pulse"
        )
    }

    val genreOptions = remember(lang) {
        listOf(
            Localization.t("filter_all", lang) to "All",
            Localization.t("filter_patch_alerts", lang) to "Patch Alerts",
            Localization.t("filter_shooter", lang) to "Shooter",
            Localization.t("filter_open_world", lang) to "Open World",
            Localization.t("filter_rpg", lang) to "RPG",
            Localization.t("filter_action", lang) to "Action",
            Localization.t("filter_racing", lang) to "Racing"
        )
    }
    val sortOptions = remember(lang) {
        listOf(
            "Trending" to Localization.t("sort_trending", lang),
            "A-Z" to Localization.t("sort_az", lang),
            "Most Demanding" to Localization.t("sort_demanding", lang)
        )
    }
    val activeSortLabel = sortOptions.firstOrNull { it.first == sortOption }?.second ?: sortOption

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val center = Offset(size.width * 0.15f, size.height * 0.06f)
                val radius = size.width * 0.65f
                val radial = Brush.radialGradient(
                    colors = listOf(colors.accentLime.copy(alpha = 0.06f), Color.Transparent),
                    center = center,
                    radius = radius
                )
                onDrawBehind {
                    drawCircle(brush = radial, radius = radius, center = center)
                }
            },
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer {
                                        val s = logoPulseScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .clip(RoundedCornerShape(11.dp))
                                    .border(1.4.dp, colors.accentLime.copy(alpha = 0.9f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.unlag_logo_launcher),
                                    contentDescription = "UnLag Logo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.28f
                                            scaleY = 1.28f
                                        },
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "UNLAG",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.text,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.2.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .testTag("beta_badge")
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.accentLime.copy(alpha = 0.16f))
                                            .border(0.8.dp, colors.accentLime, RoundedCornerShape(4.dp))
                                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(4.dp))
                                            .clickable { onOpenChangelog() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = Localization.t("beta", lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accentLime,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentLime)
                                    )
                                    Text(
                                        text = Localization.t("cockpit_subtitle", lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        if (com.example.core.FeatureFlags.badges) {
                            IconButton(
                                onClick = onOpenProfileSheet,
                                modifier = Modifier
                                    .testTag("open_profile_badges_button")
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .accessibleFocusRing(colors.focusRing, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MilitaryTech,
                                    contentDescription = Localization.t("rig_rank_wins_cd", lang),
                                    tint = colors.accentVolt
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettingsDialog,
                            modifier = Modifier
                                .testTag("open_settings_menu_button")
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .accessibleFocusRing(colors.focusRing, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = Localization.t("settings_tools_cd", lang),
                                tint = colors.accentCyan
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(CyberGradients.TopBarAccent)
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenFeedbackDialog,
                containerColor = colors.accentLime,
                contentColor = colors.onAccent,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .testTag("floating_feedback_button")
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Feedback,
                        contentDescription = Localization.t("send_feedback_cd", lang),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = Localization.t("feedback_fab", lang),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val screenMaxWidth = maxWidth
            val colCount = ResponsiveLayout.gridColumnsForWidth(screenMaxWidth)
            val hPad = ResponsiveLayout.horizontalPaddingForWidth(screenMaxWidth)
            val spotlightWidth = (screenMaxWidth - hPad * 2 - 28.dp).coerceIn(220.dp, 300.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = ResponsiveLayout.MaxCatalogWidth)
                    .align(Alignment.TopCenter)
            ) {
                // 1. Unified Search Capsule
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = 6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        modifier = Modifier
                            .testTag("game_search_input")
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(14.dp)),
                        placeholder = {
                            Text(
                                text = Localization.t("search_placeholder", lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = colors.accentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { onSearchQueryChanged("") },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .accessibleFocusRing(colors.focusRing, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = Localization.t("clear_search", lang),
                                        tint = colors.textMuted
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.accentLime,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text,
                            cursorColor = colors.accentLime
                        )
                    )
                }

                // 2. Genre & Patch Filter Strip (lazy-recycled for silky smooth scrolling)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = hPad, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = genreOptions,
                        key = { (_, filterKey) -> filterKey },
                        contentType = { "genre_chip" }
                    ) { (displayLabel, filterKey) ->
                        val isSelected = selectedGenre.equals(filterKey, ignoreCase = true) ||
                            (filterKey == "All" && selectedGenre == "All")
                        Box(
                            modifier = Modifier
                                .testTag("genre_chip_$filterKey")
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) colors.accentLime else colors.surfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) colors.accentLime else colors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
                                .clickable { onGenreSelected(filterKey) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) colors.onAccent else colors.text,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 3. Scrollable Content Grid (1..4 columns adaptively)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(colCount),
                    state = gridState,
                    contentPadding = PaddingValues(start = hPad, end = hPad, top = 6.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .testTag("games_grid")
                        .weight(1f)
                ) {
                    // Hero Centerpiece: Rising Arc FPS Meter & Live Rig Telemetry HUD
                    if (searchQuery.isBlank() && com.example.core.FeatureFlags.rigRank) {
                        item(
                            key = "hero_telemetry",
                            span = { GridItemSpan(colCount) },
                            contentType = { "hero" }
                        ) {
                            com.example.core.FeatureErrorBoundary(
                                featureKey = "rig_rank_hero",
                                appLanguage = lang
                            ) {
                                FpsArcGaugeHero(
                                    pc = pcConfig,
                                    onEditSpecs = safeAction(onOpenPcDialog),
                                    onRankClick = safeAction(onOpenProfileSheet),
                                    onToggleMode = safeAction(onTogglePresetMode),
                                    onCycleTargetFps = safeAction(onCycleTargetFps),
                                    appLanguage = lang,
                                    isAmbientActive = isLifecycleResumed && !isGridScrolling && isHeroVisible,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                    }

                    // Offline Status Banner with Retry
                    if (!isOnline) {
                        item(
                            key = "offline_status_banner",
                            span = { GridItemSpan(colCount) },
                            contentType = { "offline" }
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .testTag("offline_status_banner")
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.warningAmber.copy(alpha = 0.12f))
                                    .border(1.dp, colors.warningAmber.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                val stackCompact = maxWidth < 400.dp
                                val infoContent: @Composable (Modifier) -> Unit = { m ->
                                    Row(
                                        modifier = m,
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WifiOff,
                                            contentDescription = null,
                                            tint = colors.warningAmber,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = Localization.t("offline_banner_title", lang),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.warningAmber,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = Localization.t("offline_banner_desc", lang),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                                val retryBtn: @Composable () -> Unit = {
                                    OutlinedButton(
                                        onClick = onRetryLoad,
                                        modifier = Modifier
                                            .testTag("offline_retry_button")
                                            .defaultMinSize(minHeight = 48.dp)
                                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                            brush = SolidColor(colors.warningAmber)
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            tint = colors.warningAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = Localization.t("retry_btn", lang),
                                            color = colors.warningAmber,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                if (stackCompact) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        infoContent(Modifier.fillMaxWidth())
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            retryBtn()
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        infoContent(Modifier.weight(1f).padding(end = 8.dp))
                                        retryBtn()
                                    }
                                }
                            }
                        }
                    }

                    // Post-First-Tune Android Shortcut Pin Prompt (PWA Install Equivalent)
                    if (showPinShortcutPrompt && searchQuery.isBlank()) {
                        item(
                            key = "pin_shortcut_prompt",
                            span = { GridItemSpan(colCount) },
                            contentType = { "shortcut" }
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .testTag("pin_shortcut_prompt_card")
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.2.dp, colors.accentLime.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                val stackCompact = maxWidth < 400.dp
                                val promptInfo: @Composable (Modifier) -> Unit = { m ->
                                    Row(
                                        modifier = m,
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = null,
                                            tint = colors.accentLime,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = Localization.t("pwa_pin_title", lang),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.accentLime,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = Localization.t("pwa_pin_desc", lang),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                                val promptActions: @Composable () -> Unit = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Button(
                                            onClick = onPinShortcutClick,
                                            modifier = Modifier
                                                .testTag("pin_shortcut_button")
                                                .defaultMinSize(minHeight = 48.dp)
                                                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.accentLime,
                                                contentColor = colors.onAccent
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = Localization.t("pwa_pin_cta", lang),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        IconButton(
                                            onClick = onDismissPinShortcut,
                                            modifier = Modifier
                                                .testTag("dismiss_pin_shortcut_button")
                                                .size(48.dp)
                                                .accessibleFocusRing(colors.focusRing, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = Localization.t("dismiss", lang),
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (stackCompact) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        promptInfo(Modifier.fillMaxWidth())
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            promptActions()
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        promptInfo(Modifier.weight(1f).padding(end = 8.dp))
                                        promptActions()
                                    }
                                }
                            }
                        }
                    }

                    // Wide Asymmetric Spotlight Carousel (LazyRow so offscreen images are recycled)
                    if (trendingGames.isNotEmpty() && searchQuery.isBlank() && selectedGenre == "All") {
                        item(
                            key = "trending_spotlight_row",
                            span = { GridItemSpan(colCount) },
                            contentType = { "spotlight" }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = null,
                                            tint = colors.accentLime,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = Localization.t("trending_pc_games", lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentLime,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = Localization.t("estimated_presets_tag", lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }

                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = trendingGames,
                                        key = { it.id },
                                        contentType = { "spotlight_card" }
                                    ) { spotlightGame ->
                                        SpotlightFeatureCard(
                                            game = spotlightGame,
                                            appLanguage = lang,
                                            cardWidth = spotlightWidth,
                                            onClick = { onGameSelected(spotlightGame) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Library Header + Segmented Sort Selector
                    item(
                        key = "library_sort_header",
                        span = { GridItemSpan(colCount) },
                        contentType = { "header" }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${Localization.t("all_pc_games", lang)} (${games.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentLime,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = "${Localization.t("sorted_prefix", lang)} $activeSortLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                sortOptions.forEach { (canonicalKey, sortLabel) ->
                                    val isSelected = sortOption == canonicalKey
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) colors.accentLime else Color.Transparent)
                                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                                            .clickable { onSortOptionChanged(canonicalKey) }
                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = sortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) colors.onAccent else colors.textSecondary,
                                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Error, Skeleton Loader, Empty Filter/Search vs Game Grid
                    when {
                        catalogLoadError && games.isEmpty() -> {
                            item(
                                key = "catalog_error_card",
                                span = { GridItemSpan(colCount) },
                                contentType = { "error" }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .testTag("catalog_error_state")
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.dangerCoral.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = colors.dangerCoral,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = Localization.t("load_error_title", lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.text,
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Button(
                                        onClick = onRetryLoad,
                                        modifier = Modifier
                                            .testTag("catalog_error_retry_button")
                                            .defaultMinSize(minHeight = 48.dp)
                                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentLime,
                                            contentColor = colors.onAccent
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = Localization.t("retry_btn", lang),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        isGamesLoading && games.isEmpty() -> {
                            items(
                                count = 6,
                                key = { idx -> "skeleton_card_$idx" },
                                contentType = { "skeleton" }
                            ) {
                                GameCardSkeleton()
                            }
                        }

                        games.isEmpty() && selectedGenre != "All" && searchQuery.isBlank() -> {
                            item(
                                key = "empty_filter_state",
                                span = { GridItemSpan(colCount) },
                                contentType = { "empty" }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .testTag("empty_filter_state")
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = Localization.t("empty_filter_title", lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.text,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = Localization.t("empty_filter_subtitle", lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = onResetFilters,
                                        modifier = Modifier
                                            .testTag("reset_filters_button")
                                            .defaultMinSize(minHeight = 48.dp)
                                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentLime,
                                            contentColor = colors.onAccent
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = Localization.t("reset_filters_btn", lang),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        games.isEmpty() -> {
                            item(
                                key = "empty_search_state",
                                span = { GridItemSpan(colCount) },
                                contentType = { "empty" }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = Localization.t("empty_search_title", lang, searchQuery),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.text,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = Localization.t("empty_search_subtitle", lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )

                                    Button(
                                        onClick = {
                                            val requestName = searchQuery.ifBlank { Localization.t("unlisted_game", lang) }
                                            onRequestGame(requestName)
                                        },
                                        modifier = Modifier
                                            .testTag("request_game_button")
                                            .defaultMinSize(minHeight = 48.dp)
                                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.surfaceElevated,
                                            contentColor = colors.accentLime
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                            brush = SolidColor(colors.accentLime)
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = Localization.t(
                                                "request_game_btn",
                                                lang,
                                                searchQuery.ifBlank { Localization.t("this_game", lang) }
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            itemsIndexed(
                                items = games,
                                key = { _, game -> game.id },
                                contentType = { _, _ -> "game_card" }
                            ) { index, game ->
                                GameCard(
                                    game = game,
                                    index = index,
                                    onClick = { onGameSelected(game) },
                                    appLanguage = lang
                                )
                            }
                        }
                    }

                    // Footer Info & Dismissible Guideline Card
                    item(
                        key = "home_footer",
                        span = { GridItemSpan(colCount) },
                        contentType = { "footer" }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedVisibility(
                                visible = isDisclaimerBannerVisible,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceElevated)
                                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = colors.warningAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = Localization.t("disclaimer_text", lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = onDismissDisclaimer,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .accessibleFocusRing(colors.focusRing, CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = Localization.t("dismiss", lang),
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = Localization.t("attribution_footer", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .testTag("home_footer_privacy_link")
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                                        .clickable { onOpenPrivacy() }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = Localization.t("footer_privacy_link", lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.accentCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                                Box(
                                    modifier = Modifier
                                        .testTag("home_footer_terms_link")
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                                        .clickable { onOpenTerms() }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = Localization.t("footer_terms_link", lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.accentCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightFeatureCard(
    game: Game,
    appLanguage: AppLanguage,
    cardWidth: Dp = 268.dp,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val imageLoader = remember(context) { ImageLoaderProvider.get(context) }
    val isReducedMotion = rememberIsReducedMotion()
    var imageFailed by remember(game.id) { mutableStateOf(false) }

    val initials = remember(game.name) {
        game.name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
    }

    val tagText = if (game.patchAlert != null) {
        Localization.t("spotlight_patch", appLanguage)
    } else {
        Localization.t("spotlight_trending", appLanguage)
    }
    val tagColor = if (game.patchAlert != null) colors.accentLime else colors.accentCyan

    val spotlightScrim = remember(colors.bg) {
        Brush.verticalGradient(
            listOf(
                colors.bg.copy(alpha = 0.15f),
                colors.bg.copy(alpha = 0.92f)
            )
        )
    }
    val spotlightFallbackBrush = remember(colors.surfaceElevated, colors.surface) {
        Brush.radialGradient(listOf(colors.surfaceElevated, colors.surface))
    }
    val spotlightImageRequest = remember(game.imageUrl, isReducedMotion) {
        if (game.imageUrl.isNotBlank()) {
            ImageRequest.Builder(context)
                .data(game.imageUrl)
                .size(600, 280)
                .precision(Precision.INEXACT)
                .crossfade(if (isReducedMotion) 0 else 120)
                .build()
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .aspectRatio(460f / 215f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated)
            .border(1.2.dp, tagColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        if (!imageFailed && spotlightImageRequest != null) {
            AsyncImage(
                model = spotlightImageRequest,
                imageLoader = imageLoader,
                contentDescription = "${game.name} spotlight",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = { imageFailed = true }
            )
        }

        if (imageFailed || spotlightImageRequest == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(spotlightFallbackBrush),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tagColor.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Black
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(spotlightScrim)
        )

        // Top-left Spotlight pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.bg.copy(alpha = 0.85f))
                .border(0.9.dp, tagColor, RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = tagText,
                style = MaterialTheme.typography.labelSmall,
                color = tagColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Bottom Title + Tune CTA
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = game.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${game.genre} · PC",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accentLime)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = Localization.t("card_tune_cta", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onAccent,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
