package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Game
import com.example.data.model.RecommendedPresetResult
import com.example.data.model.UserPcConfig
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.SecuritySanitizer
import com.example.util.accessibleFocusRing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportWrongPresetDialog(
    game: Game,
    pc: UserPcConfig,
    presetResult: RecommendedPresetResult?,
    presetReportCount: Int,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSubmitReport: (gameId: String, gameName: String, gpuModel: String, presetSummary: String, note: String) -> Unit,
    onCopyAllReports: () -> Unit
) {
    val colors = LocalAppColors.current
    var note by remember { mutableStateOf("") }

    val gpuSummary = "${pc.gpuModel} (${pc.resolution} @ ${pc.targetFps} FPS)"
    val presetSummary = presetResult?.let {
        "${it.basePresetTierName} · ${it.confidence} · v${it.gameVersion.ifBlank { game.gameVersion }}"
    } ?: ""

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = ResponsiveLayout.MaxDialogWidth)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, colors.warningAmber.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
            color = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            tint = colors.warningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = Localization.t("report_preset_title", appLanguage),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .accessibleFocusRing(colors.focusRing, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = Localization.t("close", appLanguage),
                            tint = colors.textMuted
                        )
                    }
                }

                Text(
                    text = Localization.t("report_preset_desc", appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                HorizontalDivider(color = colors.border)

                // Pre-filled Game & GPU snapshot
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = Localization.t("report_game_label", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = game.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = Localization.t("report_gpu_label", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = gpuSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentCyan,
                            fontSize = 13.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = Localization.t("report_note_label", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = {
                            note = SecuritySanitizer.sanitizeMultilineInput(
                                it,
                                SecuritySanitizer.MAX_PRESET_NOTE_LENGTH
                            )
                        },
                        placeholder = {
                            Text(
                                text = Localization.t("report_note_hint", appLanguage),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        },
                        modifier = Modifier
                            .testTag("wrong_preset_note_input")
                            .fillMaxWidth()
                            .height(104.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceElevated,
                            unfocusedContainerColor = colors.surfaceElevated,
                            focusedBorderColor = colors.warningAmber,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text
                        )
                    )
                }

                Button(
                    onClick = {
                        onSubmitReport(
                            game.id,
                            game.name,
                            pc.gpuModel,
                            presetSummary,
                            note.trim()
                        )
                    },
                    enabled = note.trim().isNotBlank(),
                    modifier = Modifier
                        .testTag("submit_wrong_preset_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = colors.onAccent,
                        disabledContainerColor = colors.surfaceElevated,
                        disabledContentColor = colors.textMuted
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = Localization.t("submit_preset_report_btn", appLanguage),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onCopyAllReports,
                    modifier = Modifier
                        .testTag("copy_all_preset_reports_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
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
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = colors.accentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Localization.t("copy_all_reports_btn", appLanguage, presetReportCount),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentCyan
                    )
                }
            }
        }
    }
}
