package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Game
import com.example.data.model.LagDiagnosisResult
import com.example.data.model.UserPcConfig
import com.example.data.repository.AiQuotaStatus
import com.example.ui.DiagnosisUiState
import com.example.ui.theme.LocalAppColors
import com.example.util.AppConfig
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing
import com.example.util.pressScaleEffect
import com.example.util.rememberIsReducedMotion

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LagDiagnosisSheet(
    game: Game,
    pc: UserPcConfig,
    diagnosisState: DiagnosisUiState,
    selectedSymptoms: Set<String>,
    onToggleSymptom: (String) -> Unit,
    onRunDiagnosis: (List<String>) -> Unit,
    onRunOfflineFallback: (List<String>) -> Unit = {},
    onDismiss: () -> Unit,
    aiQuotaStatus: AiQuotaStatus = AiQuotaStatus(
        usedToday = 0,
        dailyLimit = AppConfig.DEFAULT_DAILY_GEMINI_LIMIT,
        isExplainerEnabled = AppConfig.BUILD_AI_EXPLAINER_ENABLED,
        utcDate = ""
    ),
    appLanguage: AppLanguage = AppLanguage.ENGLISH
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val buttonInteractionSource = remember { MutableInteractionSource() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Canonical symptom keys preserved for ViewModel/tests, mapped to localized labels for UI
    val symptomEntries = listOf(
        "Low FPS" to "symptom_low_fps",
        "Stutter" to "symptom_stutter",
        "Input Lag" to "symptom_input_lag",
        "Overheating" to "symptom_overheating",
        "Crashes" to "symptom_crashes",
        "Lag only online" to "symptom_online_only"
    )

    val timingEntries = listOf(
        "During heavy combat & explosions" to "timing_combat",
        "After 20-30 min of gaming" to "timing_thermal",
        "When moving into new areas" to "timing_traversal",
        "Constantly from the start" to "timing_constant"
    )

    val changeEntries = listOf(
        "Started after a game or driver update" to "freq_update",
        "Happens every session" to "freq_always",
        "Background apps / stream running" to "freq_background"
    )

    var selectedTiming by remember { mutableStateOf<String?>(null) }
    var selectedChange by remember { mutableStateOf<String?>(null) }

    val isOnlineLagOnly = selectedSymptoms.contains("Lag only online") && selectedSymptoms.size == 1
    val followUpList = remember(selectedTiming, selectedChange) {
        listOfNotNull(selectedTiming, selectedChange)
    }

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
            // Header: LAG DETECTIVE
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
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.accentViolet,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = Localization.t("lag_detective_title", appLanguage),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .testTag("close_lag_sheet_button")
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
                text = Localization.t("lag_detective_sub", appLanguage, game.name, pc.gpuModel),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            // Stage 5: Cost & Abuse Guard Quota / Kill-Switch Status Badge
            val guardColor = when {
                !aiQuotaStatus.isExplainerEnabled -> colors.dangerCoral
                aiQuotaStatus.remainingToday <= 0 -> colors.warningAmber
                else -> colors.accentCyan
            }
            val guardLabel = if (!aiQuotaStatus.isExplainerEnabled) {
                Localization.t("ai_kill_switch_badge", appLanguage)
            } else {
                Localization.t("ai_quota_badge", appLanguage, aiQuotaStatus.remainingToday, aiQuotaStatus.dailyLimit)
            }
            Box(
                modifier = Modifier
                    .testTag("ai_quota_status_badge")
                    .clip(RoundedCornerShape(8.dp))
                    .background(guardColor.copy(alpha = 0.14f))
                    .border(1.dp, guardColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = guardLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = guardColor,
                    fontWeight = FontWeight.Bold
                )
            }

            // Step 1: Symptom chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = Localization.t("lag_step_1", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentViolet,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    symptomEntries.forEach { (canonical, labelKey) ->
                        val isSelected = selectedSymptoms.contains(canonical)
                        Box(
                            modifier = Modifier
                                .testTag("symptom_chip_$canonical")
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colors.accentViolet else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.accentViolet else colors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onToggleSymptom(canonical) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = Localization.t(labelKey, appLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) colors.onAccent else colors.text,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Follow-up taps (up to 2 taps: Timing + Recent Change) when non-network symptoms selected
            if (!isOnlineLagOnly && selectedSymptoms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = Localization.t("lag_step_2", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentCyan,
                        fontWeight = FontWeight.Bold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        timingEntries.forEach { (canonical, labelKey) ->
                            val isSelected = selectedTiming == canonical
                            Box(
                                modifier = Modifier
                                    .testTag("timing_chip_$canonical")
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) colors.accentCyan else colors.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.accentCyan else colors.border,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedTiming = if (isSelected) null else canonical
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Localization.t(labelKey, appLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) colors.onAccent else colors.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = Localization.t("lag_step_3", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime,
                        fontWeight = FontWeight.Bold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        changeEntries.forEach { (canonical, labelKey) ->
                            val isSelected = selectedChange == canonical
                            Box(
                                modifier = Modifier
                                    .testTag("change_chip_$labelKey")
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) colors.accentLime else colors.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.accentLime else colors.border,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedChange = if (isSelected) null else canonical
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = Localization.t(labelKey, appLanguage),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) colors.onAccent else colors.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // "Lag only online" -> Static network tips without calling Gemini
            if (isOnlineLagOnly) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.accentCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                tint = colors.accentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = Localization.t("network_case_title", appLanguage),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = Localization.t("network_case_desc", appLanguage),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )

                        HorizontalDivider(color = colors.border)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NetworkTipRow(Localization.t("net_tip_1_t", appLanguage), Localization.t("net_tip_1_d", appLanguage))
                            NetworkTipRow(Localization.t("net_tip_2_t", appLanguage), Localization.t("net_tip_2_d", appLanguage))
                            NetworkTipRow(Localization.t("net_tip_3_t", appLanguage), Localization.t("net_tip_3_d", appLanguage))
                            NetworkTipRow(Localization.t("net_tip_4_t", appLanguage), Localization.t("net_tip_4_d", appLanguage))
                            NetworkTipRow(Localization.t("net_tip_5_t", appLanguage), Localization.t("net_tip_5_d", appLanguage))
                        }
                    }
                }
            } else {
                // Stage 5 Item 5: Clear message + offline rule fallback when Kill Switch active or Daily Limit reached
                if (!aiQuotaStatus.isExplainerEnabled || aiQuotaStatus.remainingToday <= 0) {
                    val isKillSwitch = !aiQuotaStatus.isExplainerEnabled
                    val guardCardColor = if (isKillSwitch) colors.dangerCoral else colors.warningAmber
                    Card(
                        modifier = Modifier
                            .testTag(if (isKillSwitch) "ai_explainer_disabled_card" else "ai_daily_limit_card")
                            .fillMaxWidth()
                            .border(1.dp, guardCardColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isKillSwitch) {
                                    Localization.t("ai_disabled_title", appLanguage)
                                } else {
                                    Localization.t(
                                        "ai_limit_reached_title",
                                        appLanguage,
                                        aiQuotaStatus.usedToday,
                                        aiQuotaStatus.dailyLimit
                                    )
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = guardCardColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Localization.t(
                                    if (isKillSwitch) "ai_disabled_desc" else "ai_limit_reached_desc",
                                    appLanguage
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                            Button(
                                onClick = { onRunOfflineFallback(followUpList) },
                                enabled = selectedSymptoms.isNotEmpty(),
                                modifier = Modifier
                                    .testTag("offline_rules_fallback_button")
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .accessibleFocusRing(colors.focusRing, RoundedCornerShape(10.dp)),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentCyan,
                                    contentColor = colors.onAccent,
                                    disabledContainerColor = colors.surface,
                                    disabledContentColor = colors.textMuted
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = Localization.t("offline_rules_cta", appLanguage),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    // Diagnose Action Button for Hardware / Software symptoms (calls Gemini)
                    Button(
                        onClick = { onRunDiagnosis(followUpList) },
                        enabled = selectedSymptoms.isNotEmpty() && diagnosisState !is DiagnosisUiState.Loading,
                        interactionSource = buttonInteractionSource,
                        modifier = Modifier
                            .testTag("run_diagnosis_button")
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .pressScaleEffect(buttonInteractionSource, isReducedMotion, targetScale = 0.97f, durationMs = 100),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentViolet,
                            contentColor = colors.onAccent,
                            disabledContainerColor = colors.surfaceElevated,
                            disabledContentColor = colors.textMuted
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (diagnosisState is DiagnosisUiState.Loading) {
                            CircularProgressIndicator(
                                color = colors.onAccent,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = Localization.t("analyzing_telemetry", appLanguage),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = Localization.t("open_case_file", appLanguage),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Gemini Case File Result States
                when (diagnosisState) {
                    is DiagnosisUiState.Idle, is DiagnosisUiState.Loading -> Unit
                    is DiagnosisUiState.Success -> {
                        CaseFileResultCard(
                            result = diagnosisState.result,
                            gameName = game.name,
                            appLanguage = appLanguage
                        )
                    }
                    is DiagnosisUiState.Error -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.dangerCoral.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "Error",
                                        tint = colors.dangerCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = Localization.t("case_incomplete", appLanguage),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.dangerCoral,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = diagnosisState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    fontSize = 13.sp
                                )

                                Button(
                                    onClick = { onRunDiagnosis(followUpList) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.surface,
                                        contentColor = colors.accentViolet
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = Localization.t("retry_case", appLanguage),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = Localization.t("retry_case", appLanguage),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NetworkTipRow(title: String, description: String) {
    val colors = LocalAppColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
fun CaseFileResultCard(
    result: LagDiagnosisResult,
    gameName: String,
    appLanguage: AppLanguage = AppLanguage.ENGLISH
) {
    val colors = LocalAppColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.accentViolet.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${Localization.t("case_file_prefix", appLanguage)} $gameName",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentViolet,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = Localization.t("ai_verified_badge", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentLime,
                    fontSize = 10.sp
                )
            }

            // Likely Causes
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = colors.warningAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = Localization.t("likely_causes", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warningAmber,
                        fontWeight = FontWeight.Bold
                    )
                }

                result.causes.forEach { cause ->
                    Text(
                        text = "• $cause",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            HorizontalDivider(color = colors.border)

            // Quick Fixes
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = Localization.t("quick_fixes", appLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLime,
                        fontWeight = FontWeight.Bold
                    )
                }

                result.quickFixes.forEach { fix ->
                    Text(
                        text = "• $fix",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            // When to Upgrade
            if (result.whenToUpgrade.isNotBlank()) {
                HorizontalDivider(color = colors.border)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Upgrade,
                            contentDescription = null,
                            tint = colors.accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = Localization.t("when_to_upgrade", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = result.whenToUpgrade,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
