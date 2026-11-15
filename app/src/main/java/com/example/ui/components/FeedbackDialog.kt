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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserPcConfig
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.SecuritySanitizer
import com.example.util.accessibleFocusRing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackDialog(
    initialGameTitle: String,
    pc: UserPcConfig,
    onDismiss: () -> Unit,
    onSubmit: (gameTitle: String, pcSpecs: String, issue: String) -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH
) {
    val colors = LocalAppColors.current
    var gameTitle by remember { mutableStateOf(initialGameTitle) }
    var issueText by remember { mutableStateOf("") }
    val pcSpecs = "${pc.gpuModel} (${pc.vramGb}GB), ${pc.cpuTier.label}, ${pc.ramGb}GB RAM @ ${pc.resolution}"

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
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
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
                            imageVector = Icons.Default.Feedback,
                            contentDescription = null,
                            tint = colors.accentLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = Localization.t("feedback_title", appLanguage),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text,
                            fontWeight = FontWeight.Bold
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
                            contentDescription = Localization.t("close", appLanguage),
                            tint = colors.textMuted
                        )
                    }
                }

                Text(
                    text = Localization.t("feedback_desc", appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    fontSize = 13.sp
                )

                // Game Title Input
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = Localization.t("feedback_game_label", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime
                    )
                    OutlinedTextField(
                        value = gameTitle,
                        onValueChange = {
                            gameTitle = SecuritySanitizer.sanitizeSingleLineInput(
                                it,
                                SecuritySanitizer.MAX_GAME_TITLE_LENGTH
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        placeholder = {
                            Text(
                                text = Localization.t("feedback_game_hint", appLanguage),
                                color = colors.textMuted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.accentLime,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text
                        )
                    )
                }

                // PC Specs (Auto-filled read-only badge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = Localization.t("feedback_rig_label", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = pcSpecs,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text,
                            fontSize = 12.sp
                        )
                    }
                }

                // What was wrong description
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = Localization.t("feedback_issue_label", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime
                    )
                    OutlinedTextField(
                        value = issueText,
                        onValueChange = {
                            issueText = SecuritySanitizer.sanitizeMultilineInput(
                                it,
                                SecuritySanitizer.MAX_ISSUE_LENGTH
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 90.dp),
                        placeholder = {
                            Text(
                                text = Localization.t("feedback_issue_hint", appLanguage),
                                color = colors.textMuted,
                                fontSize = 13.sp
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.accentLime,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        if (issueText.isNotBlank()) {
                            onSubmit(gameTitle.ifBlank { "General Game" }, pcSpecs, issueText.trim())
                        }
                    },
                    enabled = issueText.isNotBlank(),
                    modifier = Modifier
                        .testTag("submit_feedback_button")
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
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = Localization.t("submit_report_btn", appLanguage),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
