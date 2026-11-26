package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Game
import com.example.ui.theme.CyberGradients
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.CatalogAuditHelper
import com.example.util.GameAuditRow
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.StoreLinkHelper
import com.example.util.accessibleFocusRing

private enum class DataCheckTab {
    ISSUES,
    ALL,
    STEAM_URLS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataCheckScreen(
    games: List<Game>,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalAppColors.current
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(DataCheckTab.ISSUES) }

    val auditRows = remember(games) { CatalogAuditHelper.auditCatalog(games) }
    val missingFieldsCount = remember(auditRows) { auditRows.count { it.missingFields.isNotEmpty() } }
    val missingImagesCount = remember(auditRows) { auditRows.count { it.missingImage } }
    val emptyStoresCount = remember(auditRows) { auditRows.count { it.emptyStoreLinks } }
    val displayedRows = remember(auditRows, activeTab) {
        when (activeTab) {
            DataCheckTab.ISSUES -> auditRows.filter { it.hasAnyIssue }
            DataCheckTab.ALL -> auditRows
            DataCheckTab.STEAM_URLS -> auditRows
        }
    }

    Scaffold(
        modifier = modifier
            .testTag("data_check_screen")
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
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = colors.accentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = Localization.t("data_check_title", appLanguage),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors.warningAmber.copy(alpha = 0.2f))
                                    .border(0.8.dp, colors.warningAmber, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = Localization.t("dev_only_badge", appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.warningAmber,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .testTag("data_check_back_button")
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
            item {
                Text(
                    text = Localization.t("data_check_sub", appLanguage, games.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            // Summary KPI counters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuditKpiCard(
                        label = Localization.t("audit_missing_fields", appLanguage),
                        count = missingFieldsCount,
                        accentColor = if (missingFieldsCount > 0) colors.dangerCoral else colors.accentLime,
                        modifier = Modifier.weight(1f)
                    )
                    AuditKpiCard(
                        label = Localization.t("audit_missing_images", appLanguage),
                        count = missingImagesCount,
                        accentColor = if (missingImagesCount > 0) colors.warningAmber else colors.accentLime,
                        modifier = Modifier.weight(1f)
                    )
                    AuditKpiCard(
                        label = Localization.t("audit_empty_stores", appLanguage),
                        count = emptyStoresCount,
                        accentColor = if (emptyStoresCount > 0) colors.dangerCoral else colors.accentLime,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Tab Strip: Issues Only | All Games | Steam URLs Table
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        DataCheckTab.ISSUES to Localization.t("audit_filter_issues", appLanguage),
                        DataCheckTab.ALL to Localization.t("audit_filter_all", appLanguage),
                        DataCheckTab.STEAM_URLS to Localization.t("audit_filter_steam", appLanguage)
                    )
                    tabs.forEach { (tab, label) ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .testTag("data_check_tab_${tab.name.lowercase()}")
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.accentLime else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (selected) colors.accentLime else colors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
                                .clickable { activeTab = tab }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.onAccent else colors.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (activeTab == DataCheckTab.STEAM_URLS) {
                item {
                    Text(
                        text = Localization.t("audit_steam_table_title", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(auditRows, key = { "steam_${it.game.id}" }) { row ->
                    SteamVerificationRow(
                        row = row,
                        appLanguage = appLanguage,
                        onOpenSteam = { steamId ->
                            StoreLinkHelper.openSteamWeb(
                                context = context,
                                steamId = steamId,
                                onFeedback = { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    )
                }
            } else {
                if (displayedRows.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.accentLime.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.accentLime,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = Localization.t("audit_all_ok", appLanguage),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    items(displayedRows, key = { "audit_${it.game.id}" }) { row ->
                        GameAuditCard(
                            row = row,
                            appLanguage = appLanguage,
                            onOpenSteam = { steamId ->
                                StoreLinkHelper.openSteamWeb(
                                    context = context,
                                    steamId = steamId,
                                    onFeedback = { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AuditKpiCard(
    label: String,
    count: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleLarge,
            color = accentColor,
            fontWeight = FontWeight.Black
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            fontSize = 10.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GameAuditCard(
    row: GameAuditRow,
    appLanguage: AppLanguage,
    onOpenSteam: (Long) -> Unit
) {
    val colors = LocalAppColors.current
    val resolvedSteamId = row.game.stores.steam ?: row.game.steamAppId.takeIf { it > 0L }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (row.hasAnyIssue) colors.warningAmber.copy(alpha = 0.5f) else colors.border,
                RoundedCornerShape(12.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.game.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.text,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "id: ${row.game.id} · ${row.game.status} · v${row.game.gameVersion.ifBlank { "?" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        fontSize = 11.sp
                    )
                }

                if (!row.hasAnyIssue) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = Localization.t("audit_all_ok", appLanguage),
                        tint = colors.accentLime,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = colors.warningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (row.missingFields.isNotEmpty()) {
                Text(
                    text = "${Localization.t("audit_missing_fields", appLanguage)}: ${row.missingFields.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dangerCoral,
                    fontSize = 12.sp
                )
            }
            if (row.missingImage) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ImageNotSupported,
                        contentDescription = null,
                        tint = colors.warningAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = Localization.t("audit_missing_img_tag", appLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warningAmber,
                        fontSize = 12.sp
                    )
                }
            }
            if (row.emptyStoreLinks) {
                Text(
                    text = Localization.t("audit_empty_store_tag", appLanguage),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.dangerCoral,
                    fontSize = 12.sp
                )
            }

            if (resolvedSteamId != null && resolvedSteamId > 0L && row.steamUrl != null) {
                HorizontalDivider(color = colors.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                        .clickable { onOpenSteam(resolvedSteamId) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.steamUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCyan,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = Localization.t("audit_verify_steam_cta", appLanguage),
                        tint = colors.accentCyan,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SteamVerificationRow(
    row: GameAuditRow,
    appLanguage: AppLanguage,
    onOpenSteam: (Long) -> Unit
) {
    val colors = LocalAppColors.current
    val resolvedSteamId = row.game.stores.steam ?: row.game.steamAppId.takeIf { it > 0L }
    val hasSteam = resolvedSteamId != null && resolvedSteamId > 0L && row.steamUrl != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .then(
                if (hasSteam) {
                    Modifier
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp))
                        .clickable { onOpenSteam(resolvedSteamId!!) }
                } else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = row.game.name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = row.steamUrl ?: Localization.t("audit_no_steam_id", appLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = if (hasSteam) colors.accentCyan else colors.textMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (hasSteam) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.accentCyan.copy(alpha = 0.16f))
                    .border(0.8.dp, colors.accentCyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = Localization.t("audit_verify_steam_cta", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }
    }
}
