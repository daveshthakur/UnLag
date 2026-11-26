package com.example.feature.language

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing

/**
 * Isolated Language feature module (English / Hinglish switcher).
 * Gated by FeatureFlags.language and wrapped in FeatureErrorBoundary.
 */
@Composable
fun LanguageSelectorFeatureSlot(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.language) return

    FeatureErrorBoundary(
        featureKey = "language",
        appLanguage = currentLanguage,
        modifier = modifier
    ) {
        val colors = LocalAppColors.current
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
                Text(text = "🌐", fontSize = 16.sp)
                Text(
                    text = Localization.t("language_setting", currentLanguage),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.text,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLanguage.entries.forEach { appLang ->
                    val isSelected = appLang == currentLanguage
                    Box(
                        modifier = Modifier
                            .testTag("lang_toggle_${appLang.code}")
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.accentLime else colors.surfaceElevated)
                            .border(
                                1.dp,
                                if (isSelected) colors.accentLime else colors.border,
                                RoundedCornerShape(8.dp)
                            )
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                            .clickable(onClick = safeAction { onSelectLanguage(appLang) })
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = appLang.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) colors.onAccent else colors.text,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Localization.t(appLang.subtitleKey, currentLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) colors.onAccent.copy(alpha = 0.8f) else colors.textMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
