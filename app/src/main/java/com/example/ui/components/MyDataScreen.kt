package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Badge
import com.example.data.model.UserPcConfig
import com.example.data.repository.AnalyticsSummary
import com.example.data.repository.WinsSummary
import com.example.ui.theme.CyberGradients
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDataScreen(
    pcConfig: UserPcConfig,
    appLanguage: AppLanguage,
    themeModeName: String,
    winsSummary: WinsSummary,
    unlockedBadges: Set<Badge>,
    feedbackCount: Int,
    presetReportCount: Int,
    requestedGamesCount: Int,
    analyticsSummary: AnalyticsSummary = AnalyticsSummary(),
    onExportJson: () -> String,
    onCopyJson: (String) -> Unit,
    onDeleteEverything: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalAppColors.current
    val context = LocalContext.current
    var showConfirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .testTag("my_data_screen")
            .fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = colors.bg,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = colors.accentLime,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = Localization.t("my_data_title", appLanguage),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .testTag("my_data_back_button")
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .accessibleFocusRing(colors.focusRing, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = Localization.t("back_btn", appLanguage),
                                tint = colors.accentCyan
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.bg)
                )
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ResponsiveLayout.MaxReadingWidth),
            contentPadding = PaddingValues(horizontal = hPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Zero Personal Data Guarantee Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, colors.accentLime.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = Localization.t("my_data_zero_pii_title", appLanguage),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.accentLime,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Localization.t("my_data_zero_pii_desc", appLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // Data Inventory Card
            item {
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
                        Text(
                            text = Localization.t("my_data_inventory_header", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentCyan,
                            fontWeight = FontWeight.Bold
                        )

                        InventoryRow(
                            label = Localization.t("inv_pc_specs", appLanguage),
                            value = "${pcConfig.gpuModel} · ${pcConfig.vramGb}GB VRAM · ${pcConfig.cpuTier.label} · ${pcConfig.ramGb}GB RAM · ${pcConfig.resolution} @ ${pcConfig.targetFps} FPS"
                        )
                        HorizontalDivider(color = colors.border)
                        InventoryRow(
                            label = Localization.t("inv_preferences", appLanguage),
                            value = "Language: ${appLanguage.displayName} · Theme: $themeModeName · Mode: ${pcConfig.presetMode.label}"
                        )
                        HorizontalDivider(color = colors.border)
                        InventoryRow(
                            label = Localization.t("inv_wins", appLanguage),
                            value = Localization.t("inv_wins_val", appLanguage, winsSummary.totalGamesTuned)
                        )
                        HorizontalDivider(color = colors.border)
                        InventoryRow(
                            label = Localization.t("inv_badges", appLanguage),
                            value = "${unlockedBadges.size} / ${Badge.entries.size} (${unlockedBadges.joinToString(", ") { it.name }.ifBlank { "None" }})"
                        )
                        HorizontalDivider(color = colors.border)
                        InventoryRow(
                            label = Localization.t("inv_reports", appLanguage),
                            value = Localization.t(
                                "inv_reports_val",
                                appLanguage,
                                presetReportCount,
                                feedbackCount,
                                requestedGamesCount
                            )
                        )
                        HorizontalDivider(color = colors.border)
                        InventoryRow(
                            label = Localization.t("inv_analytics", appLanguage),
                            value = Localization.t(
                                "inv_analytics_val",
                                appLanguage,
                                analyticsSummary.pcSaved,
                                analyticsSummary.gameOpened,
                                analyticsSummary.loadoutCopied,
                                analyticsSummary.shareClicked,
                                analyticsSummary.helpedYes,
                                analyticsSummary.helpedNo
                            )
                        )
                    }
                }
            }

            // Export as JSON (Share & Copy)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val json = onExportJson()
                            onCopyJson(json)
                        },
                        modifier = Modifier
                            .testTag("export_my_data_copy_button")
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentLime,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Localization.t("my_data_export_copy_btn", appLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val json = onExportJson()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "UnLag My Data Export")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            val chooser = Intent.createChooser(sendIntent, Localization.t("my_data_export_share_btn", appLanguage))
                            context.startActivity(chooser)
                        },
                        modifier = Modifier
                            .testTag("export_my_data_share_button")
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surfaceElevated,
                            contentColor = colors.accentCyan
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(colors.accentCyan.copy(alpha = 0.7f))
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Localization.t("my_data_export_share_btn", appLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentCyan
                        )
                    }
                }
            }

            // Delete Everything
            item {
                OutlinedButton(
                    onClick = { showConfirmDelete = true },
                    modifier = Modifier
                        .testTag("delete_everything_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.dangerCoral.copy(alpha = 0.1f),
                        contentColor = colors.dangerCoral
                    ),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                        brush = SolidColor(colors.dangerCoral.copy(alpha = 0.7f))
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = colors.dangerCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = Localization.t("my_data_delete_all_btn", appLanguage),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.dangerCoral
                    )
                }
            }
        }
        }
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = Localization.t("my_data_delete_confirm_title", appLanguage),
                    color = colors.dangerCoral,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = Localization.t("my_data_delete_confirm_desc", appLanguage),
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDelete = false
                        onDeleteEverything()
                    },
                    modifier = Modifier
                        .testTag("confirm_delete_everything_button")
                        .defaultMinSize(minHeight = 48.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.dangerCoral,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(Localization.t("my_data_delete_confirm_cta", appLanguage), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDelete = false },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
                ) {
                    Text(Localization.t("cancel_btn", appLanguage), color = colors.textMuted)
                }
            }
        )
    }
}

@Composable
private fun InventoryRow(label: String, value: String) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = colors.text,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}
