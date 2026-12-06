package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Badge
import com.example.data.model.UserPcConfig
import com.example.data.repository.WinsSummary
import com.example.engine.RigRank
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileBadgesSheet(
    pc: UserPcConfig,
    unlockedBadges: Set<Badge>,
    winsSummary: WinsSummary,
    onDismiss: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    accountDisplayName: String = "",
    accountEmail: String = "",
    cloudSyncStatus: com.example.cloud.CloudSyncStatus = com.example.cloud.CloudSyncStatus.LocalOnly,
    onSignOut: (() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rank = remember(pc) { RigRank.calculateRank(pc) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = ResponsiveLayout.MaxReadingWidth)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        imageVector = Icons.Default.MilitaryTech,
                        contentDescription = null,
                        tint = rank.composeColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = Localization.t("profile_badges_title", appLanguage),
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

            HorizontalDivider(color = colors.border)

            if (accountEmail.isNotBlank() || accountDisplayName.isNotBlank()) {
                val syncLabelKey = when (cloudSyncStatus) {
                    com.example.cloud.CloudSyncStatus.Synced -> "account_synced_badge"
                    com.example.cloud.CloudSyncStatus.Syncing -> "account_syncing_badge"
                    else -> "account_offline_badge"
                }
                val syncColor = when (cloudSyncStatus) {
                    com.example.cloud.CloudSyncStatus.Synced -> colors.accentLime
                    com.example.cloud.CloudSyncStatus.Syncing -> colors.accentCyan
                    else -> colors.warningAmber
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = accountDisplayName.ifBlank { accountEmail },
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.text,
                                fontWeight = FontWeight.Bold
                            )
                            if (accountEmail.isNotBlank() && accountDisplayName.isNotBlank()) {
                                Text(
                                    text = accountEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = Localization.t(syncLabelKey, appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = syncColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        if (onSignOut != null) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                            ) {
                                Text(
                                    text = Localization.t("account_sign_out_btn", appLanguage),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.dangerCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Rig Rank Summary Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, rank.composeColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(rank.composeColor.copy(alpha = 0.15f))
                            .border(1.5.dp, rank.composeColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MilitaryTech,
                            contentDescription = rank.title,
                            tint = rank.composeColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = Localization.t("rig_rank_label", appLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                fontSize = 11.sp
                            )
                            Text(
                                text = rank.title.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = rank.composeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${pc.gpuModel} · ${pc.resolution}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text,
                            fontSize = 13.sp
                        )
                        Text(
                            text = RigRank.disclaimer(appLanguage),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // My Wins Overview
            MyWinsSummaryCard(summary = winsSummary, appLanguage = appLanguage)

            // Quiet Badges Section: First Tune, 5 Loadouts, Lag Detective, Shared
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Localization.t("achievement_badges", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = Localization.t("badges_unlocked_fmt", appLanguage, unlockedBadges.size, Badge.entries.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        fontSize = 11.sp
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useTwoRows = maxWidth < 340.dp
                    val itemModifier: (Int) -> Modifier = { _ ->
                        if (useTwoRows) {
                            Modifier.width((maxWidth - 8.dp) / 2f)
                        } else {
                            Modifier.width((maxWidth - 24.dp) / 4f)
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Badge.entries.forEachIndexed { idx, badge ->
                            val isUnlocked = unlockedBadges.contains(badge)
                            val badgeColor = when (badge) {
                                Badge.FIRST_TUNE -> colors.accentLime
                                Badge.FIVE_LOADOUTS -> colors.accentCyan
                                Badge.LAG_DETECTIVE -> colors.accentViolet
                                Badge.SHARED -> colors.warningAmber
                            }
                            val badgeTitle = badge.localizedTitle(appLanguage)

                            Card(
                                modifier = itemModifier(idx)
                                    .defaultMinSize(minHeight = 90.dp)
                                    .border(
                                        1.dp,
                                        if (isUnlocked) badgeColor.copy(alpha = 0.6f) else colors.border,
                                        RoundedCornerShape(12.dp)
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUnlocked) badgeColor.copy(alpha = 0.10f) else colors.surfaceElevated
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (isUnlocked) badgeColor.copy(alpha = 0.2f) else colors.border.copy(alpha = 0.3f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isUnlocked) badge.icon else Icons.Default.Lock,
                                            contentDescription = badgeTitle,
                                            tint = if (isUnlocked) badgeColor else colors.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Text(
                                        text = badgeTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUnlocked) colors.text else colors.textMuted,
                                        fontSize = 10.sp,
                                        fontWeight = if (isUnlocked) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
