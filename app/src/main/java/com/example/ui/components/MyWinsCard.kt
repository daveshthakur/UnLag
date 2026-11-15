package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.WinsSummary
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.SecuritySanitizer
import com.example.util.accessibleFocusRing

@Composable
fun PostCopyDidItHelpCard(
    gameTitle: String,
    onLogWin: (fpsBefore: Int?, fpsAfter: Int?) -> Unit,
    onDismiss: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    var fpsBeforeStr by remember { mutableStateOf("") }
    var fpsAfterStr by remember { mutableStateOf("") }
    var isSubmitted by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .testTag("post_copy_did_it_help_card")
            .fillMaxWidth()
            .border(1.dp, colors.accentCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = Localization.t("did_it_help_header", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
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
                        contentDescription = Localization.t("dismiss", appLanguage),
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!isSubmitted) {
                Text(
                    text = Localization.t("did_it_help_body", appLanguage, gameTitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.text,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fpsBeforeStr,
                        onValueChange = { fpsBeforeStr = SecuritySanitizer.sanitizeFpsInput(it) },
                        label = {
                            Text(
                                text = Localization.t("fps_before_label", appLanguage),
                                fontSize = 11.sp,
                                color = colors.textMuted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceElevated,
                            unfocusedContainerColor = colors.surfaceElevated,
                            focusedBorderColor = colors.accentCyan,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text
                        )
                    )

                    OutlinedTextField(
                        value = fpsAfterStr,
                        onValueChange = { fpsAfterStr = SecuritySanitizer.sanitizeFpsInput(it) },
                        label = {
                            Text(
                                text = Localization.t("fps_after_label", appLanguage),
                                fontSize = 11.sp,
                                color = colors.textMuted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val before = fpsBeforeStr.toIntOrNull()?.coerceIn(1, SecuritySanitizer.MAX_FPS_INPUT)
                                val after = fpsAfterStr.toIntOrNull()?.coerceIn(1, SecuritySanitizer.MAX_FPS_INPUT)
                                onLogWin(before, after)
                                isSubmitted = true
                            }
                        ),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceElevated,
                            unfocusedContainerColor = colors.surfaceElevated,
                            focusedBorderColor = colors.accentLime,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.text,
                            unfocusedTextColor = colors.text
                        )
                    )
                }

                Button(
                    onClick = {
                        val before = fpsBeforeStr.toIntOrNull()?.coerceIn(1, SecuritySanitizer.MAX_FPS_INPUT)
                        val after = fpsAfterStr.toIntOrNull()?.coerceIn(1, SecuritySanitizer.MAX_FPS_INPUT)
                        onLogWin(before, after)
                        isSubmitted = true
                    },
                    modifier = Modifier
                        .testTag("submit_win_button")
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentCyan,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = Localization.t("log_win_btn", appLanguage),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = Localization.t("saved_to_wins", appLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentLime,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MyWinsSummaryCard(
    summary: WinsSummary,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = Localization.t("my_wins_header", appLanguage),
                        tint = colors.accentLime,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = Localization.t("my_wins_header", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                // Mandatory Honesty Label: "self-reported"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceElevated)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = Localization.t("self_reported_badge", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        fontSize = 10.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceElevated)
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            text = Localization.t("games_tuned_label", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "${summary.totalGamesTuned}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.text,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceElevated)
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            text = Localization.t("avg_gain_label", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontSize = 10.sp
                        )
                        val avgText = summary.averageGainFps?.let { "+$it FPS" }
                            ?: Localization.t("na_label", appLanguage)
                        Text(
                            text = avgText,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accentLime,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
