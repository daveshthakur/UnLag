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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppColors
import com.example.util.AppConfig
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogSheet(
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val entries = listOf(
        Triple("changelog_s5_t", "changelog_s5_b", colors.accentLime),
        Triple("changelog_s4_t", "changelog_s4_b", colors.accentCyan),
        Triple("changelog_s3_t", "changelog_s3_b", colors.accentViolet),
        Triple("changelog_s2_t", "changelog_s2_b", colors.warningAmber),
        Triple("changelog_s1_t", "changelog_s1_b", colors.accentCyan)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .testTag("changelog_sheet")
                .fillMaxWidth()
                .widthIn(max = ResponsiveLayout.MaxReadingWidth)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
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
                        imageVector = Icons.Default.NewReleases,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = Localization.t("changelog_title", appLanguage),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .testTag("close_changelog_button")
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
                text = Localization.t("changelog_sub", appLanguage, AppConfig.VERSION_DISPLAY),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                fontSize = 13.sp
            )

            HorizontalDivider(color = colors.border)

            entries.forEach { (titleKey, bodyKey, accent) ->
                ChangelogReleaseCard(
                    title = Localization.t(titleKey, appLanguage),
                    body = Localization.t(bodyKey, appLanguage),
                    accentColor = accent
                )
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentLime,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = Localization.t("got_it_btn", appLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ChangelogReleaseCard(
    title: String,
    body: String,
    accentColor: Color
) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accentColor,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.text,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}
