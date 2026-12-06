package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.model.CommunityFeedback
import com.example.data.model.Game
import com.example.data.model.PresetMode
import com.example.data.model.RecommendedPresetResult
import com.example.data.model.UserPcConfig
import com.example.ui.components.MyPcBarChip
import com.example.ui.components.SettingsList
import com.example.ui.components.TunePosition
import com.example.ui.theme.CyberGradients
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.ImageLoaderProvider
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.StoreLinkHelper
import com.example.util.accessibleFocusRing
import com.example.util.rememberIsReducedMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    game: Game,
    pcConfig: UserPcConfig,
    presetResult: RecommendedPresetResult?,
    communityFeedback: CommunityFeedback,
    copyMessage: String?,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    tunePosition: TunePosition = TunePosition.BALANCED,
    showPostCopyWinPrompt: Boolean = false,
    isOnline: Boolean = true,
    showPinShortcutPrompt: Boolean = false,
    onBack: () -> Unit,
    onTogglePresetMode: () -> Unit,
    onTunePositionSelected: (TunePosition) -> Unit = {},
    onCopySettings: (String) -> Unit,
    onOpenShareCard: () -> Unit = {},
    onVoteFeedback: (Boolean) -> Unit,
    onOpenLagDiagnosis: () -> Unit,
    onOpenHowWeTest: () -> Unit = {},
    onOpenReportPreset: () -> Unit = {},
    onOpenPcDialog: () -> Unit,
    onDismissPostCopyWinPrompt: () -> Unit = {},
    onLogWin: (before: Int?, after: Int?) -> Unit = { _, _ -> },
    onClearCopyToast: () -> Unit,
    onRetryConnectivity: () -> Unit = {},
    onPinShortcutClick: () -> Unit = {},
    onDismissPinShortcut: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalAppColors.current
    val context = LocalContext.current
    val imageLoader = remember(context) { ImageLoaderProvider.get(context) }
    val isReducedMotion = rememberIsReducedMotion()
    var imageFailed by remember(game.id) { mutableStateOf(false) }
    var imageRetryTick by remember(game.id) { mutableIntStateOf(0) }

    val primaryStoreLabel = remember(game) {
        StoreLinkHelper.getPrimaryStoreLabel(game)
    }
    val showStoreError: (String) -> Unit = { message ->
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    val initials = remember(game.name) {
        game.name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercase() }
            .joinToString("")
    }

    // Keep copyMessage / onClearCopyToast references intact for standalone test callers;
    // unified toast rendering and auto-dismiss live in MainActivity.kt root overlay.
    @Suppress("UNUSED_VARIABLE")
    val unusedToastState = copyMessage to onClearCopyToast

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = colors.bg,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Text(
                                text = game.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .testTag("game_detail_top_title")
                                    .then(
                                        if (primaryStoreLabel != null) {
                                            Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(6.dp))
                                                .clickable {
                                                    StoreLinkHelper.openPrimaryStoreForGame(
                                                        context = context,
                                                        game = game,
                                                        onFeedback = showStoreError
                                                    )
                                                }
                                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                        } else Modifier
                                    )
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .testTag("game_detail_back_button")
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .accessibleFocusRing(colors.focusRing, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = Localization.t("back_to_games", appLanguage),
                                    tint = colors.accentCyan
                                )
                            }
                        },
                        actions = {
                            MyPcBarChip(
                                pc = pcConfig,
                                onClick = onOpenPcDialog,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colors.bg
                        )
                    )
                    // Harmonious Cyan-to-Green Accent line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(CyberGradients.TopBarAccent)
                    )
                }
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val hPad = ResponsiveLayout.horizontalPaddingForWidth(maxWidth)
                val isNarrow = maxWidth < 360.dp
                val stackBanners = maxWidth < 400.dp

                val heroFallbackBrush = remember(colors.surfaceElevated, colors.surface) {
                    Brush.radialGradient(listOf(colors.surfaceElevated, colors.surface))
                }
                val heroBottomScrim = remember(colors.bg) {
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, colors.bg.copy(alpha = 0.94f)),
                        startY = 80f
                    )
                }
                val heroImageRequest = remember(game.imageUrl, imageRetryTick, isReducedMotion) {
                    if (game.imageUrl.isNotBlank()) {
                        ImageRequest.Builder(context)
                            .data(game.imageUrl)
                            .size(920, 430)
                            .precision(Precision.INEXACT)
                            .setParameter("retry", imageRetryTick)
                            .crossfade(if (isReducedMotion) 0 else 150)
                            .build()
                    } else {
                        null
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = ResponsiveLayout.MaxDetailWidth),
                    contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!isOnline) {
                        item(key = "detail_offline_banner", contentType = "banner") {
                        Box(
                            modifier = Modifier
                                .testTag("detail_offline_banner")
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.warningAmber.copy(alpha = 0.12f))
                                .border(1.dp, colors.warningAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            val offlineInfo: @Composable (Modifier) -> Unit = { m ->
                                Row(
                                    modifier = m,
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WifiOff,
                                        contentDescription = null,
                                        tint = colors.warningAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = Localization.t("offline_banner_desc", appLanguage),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            val retryButton: @Composable () -> Unit = {
                                OutlinedButton(
                                    onClick = {
                                        onRetryConnectivity()
                                        if (imageFailed) {
                                            imageFailed = false
                                            imageRetryTick += 1
                                        }
                                    },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                        brush = SolidColor(colors.warningAmber)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = Localization.t("retry_btn", appLanguage),
                                        color = colors.warningAmber,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (stackBanners) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    offlineInfo(Modifier.fillMaxWidth())
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        retryButton()
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    offlineInfo(Modifier.weight(1f).padding(end = 8.dp))
                                    retryButton()
                                }
                            }
                        }
                        }
                    }

                    // Hero Banner
                    item(key = "detail_hero_banner", contentType = "hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 168.dp)
                            .aspectRatio(460f / 215f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .border(1.2.dp, colors.border, RoundedCornerShape(16.dp))
                    ) {
                        if (!imageFailed && heroImageRequest != null) {
                            AsyncImage(
                                model = heroImageRequest,
                                imageLoader = imageLoader,
                                contentDescription = "${game.name} banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                onError = { imageFailed = true }
                            )
                        }

                        if (imageFailed || heroImageRequest == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(heroFallbackBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = colors.accentLime,
                                        fontWeight = FontWeight.Black
                                    )
                                    if (imageFailed && game.imageUrl.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                imageFailed = false
                                                imageRetryTick += 1
                                                onRetryConnectivity()
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 44.dp)
                                                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                                brush = SolidColor(colors.accentCyan)
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = colors.accentCyan,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = Localization.t("retry_btn", appLanguage),
                                                color = colors.accentCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    // Top-end Anti-Cheat pill overlay so bottom title gets full width
                    if (game.antiCheat) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceElevated.copy(alpha = 0.92f))
                                .border(1.dp, colors.accentCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = colors.accentCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Localization.t("anti_cheat_chip", appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentCyan,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Bottom gradient overlay with full-width title & store pill
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(heroBottomScrim)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("game_detail_hero_title")
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (primaryStoreLabel != null) {
                                        Modifier.clickable {
                                            StoreLinkHelper.openPrimaryStoreForGame(
                                                context = context,
                                                game = game,
                                                onFeedback = showStoreError
                                            )
                                        }
                                    } else Modifier
                                )
                                .padding(top = 4.dp, bottom = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = game.name,
                                style = if (isNarrow) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${game.genre} · PC",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (primaryStoreLabel != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(colors.accentLime.copy(alpha = 0.2f))
                                            .border(0.8.dp, colors.accentLime.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = primaryStoreLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accentLime,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }

                // PATCH ALERT & PERFORMANCE IMPACT CARD (if present)
                game.patchAlert?.let { alert ->
                    item(key = "detail_patch_alert", contentType = "patch_alert") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, colors.accentLime, RoundedCornerShape(14.dp)),
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.accentLime.copy(alpha = 0.18f))
                                            .border(1.dp, colors.accentLime, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = Localization.t("patch_alert_card_badge", appLanguage),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accentLime,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = alert.patchVersion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.text,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = alert.releaseDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }

                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text,
                                fontWeight = FontWeight.Bold
                            )

                            // Performance Impact highlight callout
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = Localization.t("patch_impact_label", appLanguage),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentLime,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = alert.performanceImpact,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                // Balanced Quality vs Max FPS sliding toggle bar (GPU-composited translationX)
                item(key = "detail_preset_mode_toggle", contentType = "mode_toggle") {
                val isBalanced = pcConfig.presetMode == PresetMode.BALANCED
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    val halfWidth = maxWidth / 2
                    val slideFraction by animateFloatAsState(
                        targetValue = if (isBalanced) 0f else 1f,
                        animationSpec = if (isReducedMotion) {
                            tween(0)
                        } else {
                            tween(durationMillis = 190, easing = FastOutSlowInEasing)
                        },
                        label = "tab_slide_fraction"
                    )

                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = size.width * slideFraction
                            }
                            .width(halfWidth)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isBalanced) colors.accentLime else colors.accentCyan
                            )
                            .border(
                                1.dp,
                                if (isBalanced) colors.accentLime else colors.accentCyan,
                                RoundedCornerShape(10.dp)
                            )
                    )

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .testTag("preset_mode_balanced_button")
                                .weight(1f)
                                .height(44.dp)
                                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (!isBalanced) onTogglePresetMode()
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = Localization.t("mode_balanced", appLanguage),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isBalanced) colors.onAccent else colors.textSecondary,
                                fontWeight = if (isBalanced) FontWeight.Black else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .testTag("preset_mode_max_fps_button")
                                .weight(1f)
                                .height(44.dp)
                                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (isBalanced) onTogglePresetMode()
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = Localization.t("mode_max_fps", appLanguage),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!isBalanced) colors.onAccent else colors.textSecondary,
                                fontWeight = if (!isBalanced) FontWeight.Black else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                }

                // Settings Breakdown
                item(key = "detail_settings_list", contentType = "settings_list") {
                if (presetResult == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.accentLime)
                    }
                } else {
                    SettingsList(
                        presetResult = presetResult,
                        targetFps = pcConfig.targetFps,
                        feedback = communityFeedback,
                        gameName = game.name,
                        appLanguage = appLanguage,
                        tunePosition = tunePosition,
                        showPostCopyWinPrompt = showPostCopyWinPrompt,
                        onTunePositionSelected = onTunePositionSelected,
                        onCopySettings = {
                            onCopySettings(Localization.t("toast_copied", appLanguage))
                        },
                        onOpenShareCard = onOpenShareCard,
                        onVoteFeedback = onVoteFeedback,
                        onOpenLagDiagnosis = onOpenLagDiagnosis,
                        onOpenHowWeTest = onOpenHowWeTest,
                        onOpenReportPreset = onOpenReportPreset,
                        onDismissPostCopyWinPrompt = onDismissPostCopyWinPrompt,
                        onLogWin = onLogWin
                    )
                }
                }

                // Post-First-Tune Android Shortcut Pin Prompt
                if (showPinShortcutPrompt) {
                    item(key = "detail_pin_shortcut", contentType = "pin_shortcut") {
                    Box(
                        modifier = Modifier
                            .testTag("detail_pin_shortcut_prompt_card")
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.2.dp, colors.accentLime.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        val pinInfo: @Composable (Modifier) -> Unit = { m ->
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
                                        text = Localization.t("pwa_pin_title", appLanguage),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.accentLime,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = Localization.t("pwa_pin_desc", appLanguage),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        val pinActions: @Composable () -> Unit = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = onPinShortcutClick,
                                    modifier = Modifier
                                        .testTag("detail_pin_shortcut_button")
                                        .defaultMinSize(minHeight = 48.dp)
                                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentLime,
                                        contentColor = colors.onAccent
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = Localization.t("pwa_pin_cta", appLanguage),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(
                                    onClick = onDismissPinShortcut,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .accessibleFocusRing(colors.focusRing, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = Localization.t("dismiss", appLanguage),
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (stackBanners) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pinInfo(Modifier.fillMaxWidth())
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    pinActions()
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pinInfo(Modifier.weight(1f).padding(end = 8.dp))
                                pinActions()
                            }
                        }
                    }
                    }
                }

                // STORE AVAILABILITY CARD
                item(key = "detail_store_card", contentType = "store_card") {
                val stores = game.stores
                val resolvedSteamId = stores.steam ?: game.steamAppId.takeIf { it > 0L }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Localization.t("store_availability", appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentLime
                            )
                            if (game.status == "early_access") {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.warningAmber.copy(alpha = 0.15f))
                                        .border(0.5.dp, colors.warningAmber, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = Localization.t("early_access_badge", appLanguage),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.warningAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (game.status == "not_on_pc_yet") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceElevated)
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Localization.t("not_on_pc_yet", appLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (resolvedSteamId != null && resolvedSteamId > 0L) {
                            Button(
                                onClick = {
                                    StoreLinkHelper.openSteamWeb(
                                        context = context,
                                        steamId = resolvedSteamId,
                                        onFeedback = showStoreError
                                    )
                                },
                                modifier = Modifier
                                    .testTag("open_on_steam_button")
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentLime,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = Localization.t("open_on_steam", appLanguage),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .testTag("open_in_steam_app_button")
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        StoreLinkHelper.openSteamAppWithFallback(
                                            context = context,
                                            steamId = resolvedSteamId,
                                            onFeedback = showStoreError
                                        )
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Localization.t("open_in_steam_app", appLanguage),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (stores.epic.isNotBlank() || stores.other.isNotBlank()) {
                            val storeName = stores.epic.ifBlank { stores.other }
                            Button(
                                onClick = {
                                    StoreLinkHelper.openPcStorefront(
                                        context = context,
                                        storeName = storeName,
                                        gameName = game.name,
                                        onFeedback = showStoreError
                                    )
                                },
                                modifier = Modifier
                                    .testTag("open_other_store_button")
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentLime,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = Localization.t("get_on_store_fmt", appLanguage, storeName),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceElevated)
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Localization.t("not_on_pc_yet", appLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted
                                )
                            }
                        }

                        if (stores.playstation) {
                            Box(
                                modifier = Modifier
                                    .testTag("open_playstation_store_button")
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        StoreLinkHelper.openPlayStationStore(
                                            context = context,
                                            gameName = game.name,
                                            onFeedback = showStoreError
                                        )
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (game.status == "not_on_pc_yet") {
                                        Localization.t("open_ps_store", appLanguage)
                                    } else {
                                        Localization.t("also_on_ps", appLanguage)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accentCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                }

                // Online Lag / Ping note
                item(key = "detail_online_lag_banner", contentType = "lag_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                        .clickable { onOpenLagDiagnosis() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Localization.t("online_lag_banner", appLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
                }

                // Footer attribution & legal links
                item(key = "detail_footer", contentType = "footer") {
                Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = Localization.t("attribution_footer", appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 4.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("detail_footer_privacy_link")
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable { onOpenPrivacy() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = Localization.t("footer_privacy_link", appLanguage),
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
                            .testTag("detail_footer_terms_link")
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable { onOpenTerms() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = Localization.t("footer_terms_link", appLanguage),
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
