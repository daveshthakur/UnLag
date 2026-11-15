package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CommunityFeedback
import com.example.data.model.RecommendedPresetResult
import com.example.data.model.RecommendedSetting
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.animateIntCountUp
import com.example.util.pressScaleEffect
import com.example.util.rememberIsReducedMotion
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsList(
    presetResult: RecommendedPresetResult,
    targetFps: Int = 60,
    feedback: CommunityFeedback,
    gameName: String = "",
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    tunePosition: TunePosition = TunePosition.BALANCED,
    showPostCopyWinPrompt: Boolean = false,
    onTunePositionSelected: (TunePosition) -> Unit = {},
    onCopySettings: () -> Unit,
    onOpenShareCard: () -> Unit = {},
    onVoteFeedback: (Boolean) -> Unit,
    onOpenLagDiagnosis: () -> Unit,
    onOpenHowWeTest: () -> Unit = {},
    onOpenReportPreset: () -> Unit = {},
    onDismissPostCopyWinPrompt: () -> Unit = {},
    onLogWin: (before: Int?, after: Int?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    var isCopiedMorphed by remember { mutableStateOf(false) }
    var activeJargonTerm by remember { mutableStateOf<Pair<String, String>?>(null) }

    val copyButtonInteractionSource = remember { MutableInteractionSource() }
    val shareButtonInteractionSource = remember { MutableInteractionSource() }
    val lagButtonInteractionSource = remember { MutableInteractionSource() }

    // Number count-up animation (400ms)
    val animatedFps = animateIntCountUp(
        targetValue = targetFps,
        isReducedMotion = isReducedMotion,
        durationMs = 400
    )

    // Partition settings into the 3 Loadout Slots: Display, Quality, Upscaling
    val displaySettings = remember(presetResult.settings) {
        presetResult.settings.filter { s ->
            val key = s.key.lowercase()
            val label = s.label.lowercase()
            key.contains("resolution") || key.contains("vsync") || key.contains("display") ||
                key.contains("window") || key.contains("refresh") || label.contains("resolution") ||
                label.contains("v-sync") || label.contains("display mode") || label.contains("aspect")
        }
    }

    val upscalingSettingsRaw = remember(presetResult.settings) {
        presetResult.settings.filter { s ->
            val key = s.key.lowercase()
            val label = s.label.lowercase()
            key.contains("dlss") || key.contains("fsr") || key.contains("xess") ||
                key.contains("upscal") || key.contains("frame_gen") || key.contains("dynamic_res") ||
                label.contains("dlss") || label.contains("fsr") || label.contains("xess") ||
                label.contains("upscaler") || label.contains("frame generation") || label.contains("scaling")
        }
    }

    val qualitySettings = remember(presetResult.settings, displaySettings, upscalingSettingsRaw) {
        val excludeKeys = (displaySettings + upscalingSettingsRaw).map { it.key }.toSet()
        presetResult.settings.filter { !excludeKeys.contains(it.key) }
    }

    // Ensure Slot 3 (Upscaling) always renders even if game.settings didn't define an explicit upscaler entry
    val upscalingSettings = remember(upscalingSettingsRaw, presetResult.upscalerRecommendation, appLanguage) {
        if (upscalingSettingsRaw.isNotEmpty()) {
            upscalingSettingsRaw
        } else {
            listOf(
                RecommendedSetting(
                    key = "upscaler_profile",
                    label = Localization.t("upscaling_profile_label", appLanguage),
                    recommendedValue = presetResult.upscalerRecommendation,
                    why = Localization.getJargonTooltip(presetResult.upscalerRecommendation, appLanguage)
                        ?: presetResult.note,
                    fpsImpact = "medium"
                )
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // STAGE 1 ITEM 3: TUNE DIAL (5-detent slider from Max Performance to Max Quality)
        TuneDial(
            selectedPosition = tunePosition,
            onPositionSelected = onTunePositionSelected,
            appLanguage = appLanguage,
            modifier = Modifier.fillMaxWidth()
        )

        // Summary & Expected Performance Header Card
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Row 1: Preset Title + Confidence Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = Localization.t("preset_prefix", appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.accentLime.copy(alpha = 0.16f))
                                    .border(1.dp, colors.accentLime.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$animatedFps ${Localization.t("fps_target_suffix", appLanguage)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentLime,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Crossfade on preset change
                        AnimatedContent(
                            targetState = presetResult.basePresetTierName,
                            transitionSpec = {
                                if (isReducedMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                                }
                            },
                            label = "preset_name_crossfade"
                        ) { name ->
                            Text(
                                text = name.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.accentLime,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Confidence badge: Tested = green, Community = cyan, Estimated = amber (AA in both themes)
                    val (badgeText, badgeColor) = when (presetResult.confidence.lowercase()) {
                        "tested by us", "tested" -> Localization.t("conf_tested", appLanguage) to colors.confTested
                        "community" -> Localization.t("conf_community", appLanguage) to colors.confCommunity
                        else -> Localization.t("conf_estimated", appLanguage) to colors.confEstimated
                    }

                    Box(
                        modifier = Modifier
                            .testTag("confidence_badge")
                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
                            .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable { onOpenHowWeTest() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = badgeText.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Default.HelpOutline,
                                contentDescription = Localization.t("how_we_test_link", appLanguage),
                                tint = badgeColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                // Responsive 2-Tile Metric Strip (side-by-side >= 340dp, stacked on narrower widths)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoColumns = maxWidth >= 340.dp
                    val gainTile: @Composable (Modifier) -> Unit = { m ->
                        Column(
                            modifier = m
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = colors.accentLime,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = Localization.t("est_perf_gain", appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = presetResult.estimatedTotalFpsBoost,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentLime,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    val rangeTile: @Composable (Modifier) -> Unit = { m ->
                        Column(
                            modifier = m
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = Localization.t("expected_fps_range", appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = presetResult.expectedFpsRange,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (useTwoColumns) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gainTile(Modifier.weight(1f))
                            rangeTile(Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gainTile(Modifier.fillMaxWidth())
                            rangeTile(Modifier.fillMaxWidth())
                        }
                    }
                }

                Text(
                    text = presetResult.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                // Stage 2 Item 3 & 4: Last verified date + >90-day soft warning + "How we test" trigger
                val verifiedDate = presetResult.lastVerified.ifBlank { "2026-11-05" }
                val isStale = remember(verifiedDate) {
                    com.example.util.CatalogAuditHelper.isOlderThan90Days(verifiedDate)
                }
                Column(
                    modifier = Modifier
                        .testTag("last_verified_how_we_test_row")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceElevated)
                        .border(
                            1.dp,
                            if (isStale) colors.warningAmber.copy(alpha = 0.6f) else colors.border,
                            RoundedCornerShape(8.dp)
                        )
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                        .clickable { onOpenHowWeTest() }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (isStale) colors.warningAmber else colors.accentCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = buildString {
                                    append(Localization.t("last_verified_fmt", appLanguage, verifiedDate))
                                    if (presetResult.gameVersion.isNotBlank()) {
                                        append(" · v${presetResult.gameVersion}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${Localization.t("how_we_test_link", appLanguage)} ⓘ",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (presetResult.testedOn.isNotBlank()) {
                        Text(
                            text = Localization.t("tested_on_fmt", appLanguage, presetResult.testedOn),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                    }

                    if (isStale) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = colors.warningAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = Localization.t("stale_90_days_warning", appLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.warningAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.border)

                // Upscaler recommendation banner
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = colors.accentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${Localization.t("upscaler_prefix", appLanguage)} ${presetResult.upscalerRecommendation}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Frame gen note if present
                presetResult.frameGenRecommendation?.let { frameGenText ->
                    Text(
                        text = frameGenText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }

                // Anti-cheat warning if present
                presetResult.antiCheatNote?.let { acNote ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.warningAmber.copy(alpha = 0.16f))
                            .border(1.dp, colors.warningAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Warning",
                            tint = colors.warningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = acNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warningAmber,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // STAGE 1 ITEM 2: LOADOUT CARD with Three Slots (Display, Quality, Upscaling)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.5.dp,
                    Brush.horizontalGradient(listOf(colors.accentCyan, colors.accentLime)),
                    RoundedCornerShape(14.dp)
                ),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = Localization.t("tuned_loadout", appLanguage),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = Localization.t("three_slots_badge", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (displaySettings.isNotEmpty()) {
                    HorizontalDivider(color = colors.border)
                    // Slot 1: DISPLAY
                    LoadoutSlotSection(
                        slotName = Localization.t("slot_1_display", appLanguage),
                        settings = displaySettings,
                        onShowJargonTooltip = { title, exp -> activeJargonTerm = title to exp },
                        appLanguage = appLanguage,
                        slotIndex = 1
                    )
                }

                if (qualitySettings.isNotEmpty()) {
                    HorizontalDivider(color = colors.border)
                    // Slot 2: QUALITY
                    LoadoutSlotSection(
                        slotName = Localization.t("slot_2_quality", appLanguage),
                        settings = qualitySettings,
                        onShowJargonTooltip = { title, exp -> activeJargonTerm = title to exp },
                        appLanguage = appLanguage,
                        slotIndex = 2
                    )
                }

                HorizontalDivider(color = colors.border)

                // Slot 3: UPSCALING
                LoadoutSlotSection(
                    slotName = Localization.t("slot_3_upscaling", appLanguage),
                    settings = upscalingSettings,
                    onShowJargonTooltip = { title, exp -> activeJargonTerm = title to exp },
                    appLanguage = appLanguage,
                    slotIndex = 3
                )
            }
        }

        // Action Buttons Row: "Copy Loadout" (Primary) + "Share" + "Lag Detective"
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Auto-revert button morph after 2s
            LaunchedEffect(isCopiedMorphed) {
                if (isCopiedMorphed) {
                    delay(2000)
                    isCopiedMorphed = false
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 310.dp
                val copyButton: @Composable (Modifier) -> Unit = { btnMod ->
                    Button(
                        onClick = {
                            onCopySettings()
                            isCopiedMorphed = true
                        },
                        interactionSource = copyButtonInteractionSource,
                        modifier = btnMod
                            .testTag("copy_settings_button")
                            .defaultMinSize(minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                            .pressScaleEffect(copyButtonInteractionSource, isReducedMotion, targetScale = 0.97f, durationMs = 100),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentLime,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        AnimatedContent(
                            targetState = isCopiedMorphed,
                            transitionSpec = {
                                if (isReducedMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                                }
                            },
                            label = "copy_button_morph"
                        ) { copied ->
                            if (copied) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = Localization.t("copied_short", appLanguage),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = Localization.t("copied_short", appLanguage),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = Localization.t("copy_loadout", appLanguage),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                val shareButton: @Composable (Modifier) -> Unit = { btnMod ->
                    OutlinedButton(
                        onClick = onOpenShareCard,
                        interactionSource = shareButtonInteractionSource,
                        modifier = btnMod
                            .testTag("share_loadout_button")
                            .defaultMinSize(minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                            .pressScaleEffect(shareButtonInteractionSource, isReducedMotion, targetScale = 0.97f, durationMs = 100),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surfaceElevated,
                            contentColor = colors.accentCyan
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(colors.accentCyan)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = Localization.t("share_loadout", appLanguage),
                            tint = colors.accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Localization.t("share_loadout", appLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        copyButton(Modifier.weight(1.35f))
                        shareButton(Modifier.weight(1f))
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        copyButton(Modifier.fillMaxWidth())
                        shareButton(Modifier.fillMaxWidth())
                    }
                }
            }

            // Secondary Full-Width Lag Detective Button
            Button(
                onClick = onOpenLagDiagnosis,
                interactionSource = lagButtonInteractionSource,
                modifier = Modifier
                    .testTag("why_am_i_lagging_button")
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                    .pressScaleEffect(lagButtonInteractionSource, isReducedMotion, targetScale = 0.97f, durationMs = 100),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.accentViolet
                ),
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = SolidColor(colors.accentViolet)
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = colors.accentViolet,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = Localization.t("why_am_i_lagging", appLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentViolet
                )
            }
        }

        // MY WINS POST-COPY PROMPT ("Did it help?")
        if (showPostCopyWinPrompt) {
            PostCopyDidItHelpCard(
                gameTitle = gameName.ifBlank { Localization.t("this_game", appLanguage) },
                appLanguage = appLanguage,
                onLogWin = onLogWin,
                onDismiss = onDismissPostCopyWinPrompt
            )
        }

        // Community Reports Feedback (responsive FlowRow for 320dp+)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
            shape = RoundedCornerShape(12.dp)
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.defaultMinSize(minWidth = 140.dp)) {
                    Text(
                        text = Localization.t("community_reports", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Text(
                        text = Localization.t("community_counts", appLanguage, feedback.workedCount, feedback.didntWorkCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hasVotedWorked = feedback.userVote == 1
                    OutlinedButton(
                        onClick = { onVoteFeedback(true) },
                        modifier = Modifier
                            .testTag("worked_for_me_button")
                            .defaultMinSize(minHeight = 44.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (hasVotedWorked) colors.accentLime else Color.Transparent,
                            contentColor = if (hasVotedWorked) colors.onAccent else colors.textMuted
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(if (hasVotedWorked) colors.accentLime else colors.border)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbUp,
                            contentDescription = Localization.t("worked_button", appLanguage),
                            tint = if (hasVotedWorked) colors.onAccent else colors.accentLime,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Localization.t("worked_button", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (hasVotedWorked) FontWeight.Bold else FontWeight.Medium,
                            color = if (hasVotedWorked) colors.onAccent else colors.text
                        )
                    }

                    val hasVotedDidnt = feedback.userVote == -1
                    OutlinedButton(
                        onClick = { onVoteFeedback(false) },
                        modifier = Modifier
                            .testTag("didnt_work_button")
                            .defaultMinSize(minHeight = 44.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (hasVotedDidnt) colors.dangerCoral else Color.Transparent,
                            contentColor = if (hasVotedDidnt) colors.onAccent else colors.textMuted
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(if (hasVotedDidnt) colors.dangerCoral else colors.border)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbDown,
                            contentDescription = Localization.t("didnt_button", appLanguage),
                            tint = if (hasVotedDidnt) colors.onAccent else colors.dangerCoral,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Localization.t("didnt_button", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (hasVotedDidnt) FontWeight.Bold else FontWeight.Medium,
                            color = if (hasVotedDidnt) colors.onAccent else colors.text
                        )
                    }
                }
            }
        }

        // Stage 2 Item 5: "Report a wrong preset" button (saves game, GPU, and short note locally)
        OutlinedButton(
            onClick = onOpenReportPreset,
            modifier = Modifier
                .testTag("report_wrong_preset_button")
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colors.surfaceElevated,
                contentColor = colors.warningAmber
            ),
            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                brush = SolidColor(colors.warningAmber.copy(alpha = 0.65f))
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = null,
                tint = colors.warningAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = Localization.t("report_wrong_preset_btn", appLanguage),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.warningAmber
            )
        }
    }

    // Modal Jargon Tooltip Dialog
    activeJargonTerm?.let { (term, explanation) ->
        JargonTooltipDialog(
            term = term,
            explanation = explanation,
            appLanguage = appLanguage,
            onDismiss = { activeJargonTerm = null }
        )
    }
}
