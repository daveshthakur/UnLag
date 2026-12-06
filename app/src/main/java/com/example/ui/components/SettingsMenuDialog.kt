package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppColors
import com.example.util.AppConfig
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMenuDialog(
    feedbackCount: Int,
    presetReportCount: Int = 0,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    currentThemeMode: AppThemeMode = AppThemeMode.DARK,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    soundEffectsEnabled: Boolean = false,
    onToggleSoundEffects: (Boolean) -> Unit = {},
    aiExplainerEnabled: Boolean = AppConfig.BUILD_AI_EXPLAINER_ENABLED,
    onToggleAiExplainer: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onEditPc: () -> Unit,
    onReopenCalibration: () -> Unit = {},
    onOpenProfileBadges: () -> Unit = {},
    onResetAllData: () -> Unit,
    onCopyFeedback: () -> Unit,
    onCopyPresetReports: () -> Unit = {},
    onOpenDataCheck: () -> Unit = {},
    onOpenMyData: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenChangelog: () -> Unit = {},
    diagnosticsCount: Int = 0,
    onOpenDiagnostics: () -> Unit = {},
    accountDisplayName: String = "",
    accountEmail: String = "",
    cloudSyncStatus: com.example.cloud.CloudSyncStatus = com.example.cloud.CloudSyncStatus.LocalOnly,
    onSignOut: (() -> Unit)? = null,
    onViewDisclaimer: () -> Unit
) {
    val lang = currentLanguage
    val colors = LocalAppColors.current

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = ResponsiveLayout.MaxDialogWidth)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, colors.border, RoundedCornerShape(20.dp)),
            color = colors.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Pinned Header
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
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = Localization.t("settings_title", lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .accessibleFocusRing(colors.focusRing, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = Localization.t("close", lang),
                            tint = colors.textMuted
                        )
                    }
                }

                HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                // Signed-in Google Account Card & Cloud Sync Badge
                if (accountEmail.isNotBlank() || accountDisplayName.isNotBlank()) {
                    val syncLabelKey = when (cloudSyncStatus) {
                        com.example.cloud.CloudSyncStatus.Synced -> "account_synced_badge"
                        com.example.cloud.CloudSyncStatus.Syncing -> "account_syncing_badge"
                        else -> "account_offline_badge"
                    }
                    val syncTint = when (cloudSyncStatus) {
                        com.example.cloud.CloudSyncStatus.Synced -> colors.accentLime
                        com.example.cloud.CloudSyncStatus.Syncing -> colors.accentCyan
                        else -> colors.warningAmber
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, syncTint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Localization.t("account_section_title", lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(syncTint.copy(alpha = 0.16f))
                                    .border(0.8.dp, syncTint, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = Localization.t(syncLabelKey, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = syncTint,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Text(
                            text = accountDisplayName.ifBlank { accountEmail },
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (accountEmail.isNotBlank() && accountDisplayName.isNotBlank()) {
                            Text(
                                text = accountEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onSignOut != null) {
                            Box(
                                modifier = Modifier
                                    .testTag("sign_out_button")
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.dangerCoral.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onDismiss()
                                        onSignOut()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Localization.t("account_sign_out_btn", lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.dangerCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // STAGE 1 ITEM 8: Isolated Language Module (English / Hinglish)
                com.example.feature.language.LanguageSelectorFeatureSlot(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage
                )

                // STAGE 4: Theme Selector (System / Dark / Light) with AA contrast in both themes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = Localization.t("theme_setting", lang),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val themeEntries = listOf(
                            AppThemeMode.SYSTEM to "theme_system",
                            AppThemeMode.DARK to "theme_dark",
                            AppThemeMode.LIGHT to "theme_light"
                        )
                        themeEntries.forEach { (mode, labelKey) ->
                            val isSelected = mode == currentThemeMode
                            Box(
                                modifier = Modifier
                                    .testTag("theme_toggle_${mode.name.lowercase()}")
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) colors.accentCyan else colors.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.accentCyan else colors.border,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                                    .clickable { onSelectThemeMode(mode) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Localization.t(labelKey, lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) colors.onAccent else colors.text,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Option: Rig Profile & Badges (gated by FeatureFlags.badges)
                if (com.example.core.FeatureFlags.badges) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                onOpenProfileBadges()
                            }
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = colors.accentCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Localization.t("rig_rank_badges", lang),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.text,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = Localization.t("rig_rank_badges_desc", lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // Option: Sound Effects Toggle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (soundEffectsEnabled) colors.accentLime else colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = Localization.t("sound_effects", lang),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.text,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (soundEffectsEnabled) {
                                        Localization.t("sound_effects_active", lang)
                                    } else {
                                        Localization.t("sound_effects_off", lang)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Switch(
                            checked = soundEffectsEnabled,
                            onCheckedChange = onToggleSoundEffects,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.accentLime,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = colors.surfaceElevated
                            )
                        )
                    }
                }

                // Option: Re-run Guided Calibration Boot
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onReopenCalibration()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("rerun_calibration", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("rerun_calibration_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Edit Hardware Specs
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onEditPc()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Laptop,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("edit_pc_specs", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("edit_pc_specs_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Copy All Feedback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable { onCopyFeedback() }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("copy_all_feedback", lang, feedbackCount),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("copy_all_feedback_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Stage 2 Item 5: Copy All Wrong-Preset Reports
                Box(
                    modifier = Modifier
                        .testTag("settings_copy_preset_reports_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable { onCopyPresetReports() }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            tint = colors.warningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("settings_copy_preset_reports", lang, presetReportCount),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("settings_copy_preset_reports_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Stage 2 Item 6: Dev-Only Data Check Audit Page
                Box(
                    modifier = Modifier
                        .testTag("settings_data_check_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenDataCheck()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = Localization.t("settings_data_check", lang),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.text,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.warningAmber.copy(alpha = 0.16f))
                                        .border(0.8.dp, colors.warningAmber, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = Localization.t("dev_only_badge", lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.warningAmber,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = Localization.t("settings_data_check_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Stage Stability: Local Zero-PII Diagnostics Sheet
                Box(
                    modifier = Modifier
                        .testTag("settings_diagnostics_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenDiagnostics()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("settings_diagnostics", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("settings_diagnostics_desc", lang, diagnosticsCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Stage 5 Item 5: AI Explainer Kill Switch (Dev Only toggle)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = if (aiExplainerEnabled) colors.accentViolet else colors.warningAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = Localization.t("settings_ai_guard_title", lang),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.text,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.warningAmber.copy(alpha = 0.16f))
                                            .border(0.8.dp, colors.warningAmber, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = Localization.t("dev_only_badge", lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.warningAmber,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Text(
                                    text = Localization.t(
                                        if (aiExplainerEnabled) "settings_ai_guard_on" else "settings_ai_guard_off",
                                        lang
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Switch(
                            checked = aiExplainerEnabled,
                            onCheckedChange = onToggleAiExplainer,
                            modifier = Modifier.testTag("settings_ai_kill_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.accentViolet,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = colors.surfaceElevated
                            )
                        )
                    }
                }

                // Stage 3: My Data (Inventory, Export JSON, Delete Everything)
                Box(
                    modifier = Modifier
                        .testTag("settings_my_data_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenMyData()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("settings_my_data", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("settings_my_data_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Stage 3: Privacy Policy
                Box(
                    modifier = Modifier
                        .testTag("settings_privacy_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenPrivacy()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("settings_privacy", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("settings_privacy_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Stage 3: Terms & Disclaimer
                Box(
                    modifier = Modifier
                        .testTag("settings_terms_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenTerms()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("settings_terms", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("settings_terms_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // View Performance Disclaimer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable { onViewDisclaimer() }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = colors.warningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("view_disclaimer", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("view_disclaimer_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Reset All App Data
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.dangerCoral.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onResetAllData()
                            onDismiss()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = colors.dangerCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Localization.t("clear_data", lang),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.dangerCoral,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Localization.t("clear_data_desc", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Stage 5 Items 1 & 4: Visible Version & Changelog Sheet
                Box(
                    modifier = Modifier
                        .testTag("settings_version_changelog_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.accentLime.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onOpenChangelog()
                        }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NewReleases,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = Localization.t("settings_version_title", lang),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.text,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.accentLime.copy(alpha = 0.16f))
                                        .border(0.8.dp, colors.accentLime, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = AppConfig.VERSION_DISPLAY,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentLime,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = Localization.t("settings_version_desc", lang, AppConfig.VERSION_DISPLAY),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // UnLag Brand & Logo Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, colors.accentLime.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.unlag_logo_launcher),
                            contentDescription = "UnLag Logo",
                            modifier = Modifier
                                .size(30.dp)
                                .graphicsLayer {
                                    scaleX = 1.28f
                                    scaleY = 1.28f
                                },
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${Localization.t("settings_footer", lang)} · ${AppConfig.VERSION_DISPLAY}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        fontSize = 12.sp
                    )
                }
                }
            }
        }
    }
}
