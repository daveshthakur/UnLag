package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CpuTier
import com.example.data.model.GpuDatabase
import com.example.data.model.UserPcConfig
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.ResponsiveLayout
import com.example.util.accessibleFocusRing
import com.example.util.pressScaleEffect
import com.example.util.rememberIsReducedMotion

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MyPcDialog(
    currentConfig: UserPcConfig,
    onDismiss: () -> Unit,
    onSave: (UserPcConfig) -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()
    val saveInteractionSource = remember { MutableInteractionSource() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedSeries by remember { mutableStateOf(currentConfig.gpuSeries) }
    var selectedGpu by remember { mutableStateOf(currentConfig.gpuModel) }
    var selectedVram by remember { mutableIntStateOf(currentConfig.vramGb) }
    var selectedCpu by remember { mutableStateOf(currentConfig.cpuTier) }
    var selectedRam by remember { mutableIntStateOf(currentConfig.ramGb) }
    var selectedRes by remember { mutableStateOf(currentConfig.resolution) }
    var selectedFps by remember { mutableIntStateOf(currentConfig.targetFps) }
    var isAdvancedExpanded by remember { mutableStateOf(false) }
    var selectedFormFactor by remember { mutableStateOf("Desktop") }

    var isGpuDropdownExpanded by remember { mutableStateOf(false) }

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
                        imageVector = Icons.Default.Computer,
                        contentDescription = null,
                        tint = colors.accentLime,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = Localization.t("my_pc_title", appLanguage),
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

            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 12.dp))

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 1: GPU Series Selector
                Text(
                    text = Localization.t("gpu_series_label", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentCyan,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GpuDatabase.SERIES_LIST.forEach { series ->
                        val isSelected = selectedSeries == series
                        Box(
                            modifier = Modifier
                                .testTag("gpu_series_chip_$series")
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colors.accentLime else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.accentLime else colors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    selectedSeries = series
                                    val available = GpuDatabase.getGpusForSeries(series)
                                    val firstGpu = available.firstOrNull()
                                    if (firstGpu != null) {
                                        selectedGpu = firstGpu.name
                                        selectedVram = firstGpu.defaultVramGb
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = series,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) colors.onAccent else colors.text,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // SECTION 2: GPU Model Dropdown
                Text(
                    text = Localization.t("gpu_model_label", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentCyan,
                    fontWeight = FontWeight.Bold
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .testTag("gpu_model_dropdown_trigger")
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .clickable { isGpuDropdownExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedGpu,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = Localization.t("select_gpu_cd", appLanguage),
                                tint = colors.accentLime
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isGpuDropdownExpanded,
                        onDismissRequest = { isGpuDropdownExpanded = false },
                        modifier = Modifier
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                    ) {
                        val gpus = GpuDatabase.getGpusForSeries(selectedSeries)
                        gpus.forEach { gpu ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = gpu.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selectedGpu == gpu.name) colors.accentLime else colors.text,
                                            fontWeight = if (selectedGpu == gpu.name) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = "${gpu.defaultVramGb}GB VRAM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    selectedGpu = gpu.name
                                    selectedVram = gpu.defaultVramGb
                                    isGpuDropdownExpanded = false
                                },
                                modifier = Modifier
                                    .testTag("gpu_option_${gpu.name}")
                                    .defaultMinSize(minHeight = 44.dp)
                            )
                        }
                    }
                }

                // SECTION 3: Resolution & Target FPS
                Text(
                    text = Localization.t("target_res_fps_label", appLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentCyan,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("1080p", "1440p", "4K").forEach { res ->
                        val isSelected = selectedRes == res
                        Box(
                            modifier = Modifier
                                .testTag("res_chip_$res")
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colors.accentLime else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.accentLime else colors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedRes = res }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = res,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) colors.onAccent else colors.text,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(50, 60, 90, 120).forEach { fps ->
                        val isSelected = selectedFps == fps
                        Box(
                            modifier = Modifier
                                .testTag("fps_chip_${fps}fps")
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colors.accentLime else colors.surfaceElevated)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.accentLime else colors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedFps = fps }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$fps FPS",
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 12.sp,
                                color = if (isSelected) colors.onAccent else colors.text,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Advanced expander
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        .clickable { isAdvancedExpanded = !isAdvancedExpanded }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Localization.t("advanced_specs_toggle", appLanguage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isAdvancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = colors.textMuted
                        )
                    }
                }

                AnimatedVisibility(visible = isAdvancedExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // VRAM
                        Text("VRAM: ${selectedVram}GB", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(4, 6, 8, 10, 12, 16, 24).forEach { v ->
                                val sel = selectedVram == v
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) colors.accentLime else colors.surfaceElevated)
                                        .border(1.dp, if (sel) colors.accentLime else colors.border, RoundedCornerShape(8.dp))
                                        .clickable { selectedVram = v }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${v}GB",
                                        color = if (sel) colors.onAccent else colors.text,
                                        fontSize = 12.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        // CPU Tier
                        Text(
                            text = Localization.t("cpu_tier_label", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CpuTier.entries.forEach { tier ->
                                val sel = selectedCpu == tier
                                val tierLabel = when (tier) {
                                    CpuTier.BUDGET -> Localization.t("cpu_budget", appLanguage)
                                    CpuTier.MID -> Localization.t("cpu_mid", appLanguage)
                                    CpuTier.HIGH -> Localization.t("cpu_high", appLanguage)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) colors.accentLime else colors.surfaceElevated)
                                        .border(1.dp, if (sel) colors.accentLime else colors.border, RoundedCornerShape(8.dp))
                                        .clickable { selectedCpu = tier }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = tierLabel,
                                        color = if (sel) colors.onAccent else colors.text,
                                        fontSize = 13.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        // System RAM
                        Text(
                            text = Localization.t("system_ram_label", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(8 to "8GB", 16 to "16GB", 32 to "32GB+").forEach { (r, l) ->
                                val sel = selectedRam == r
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) colors.accentLime else colors.surfaceElevated)
                                        .border(1.dp, if (sel) colors.accentLime else colors.border, RoundedCornerShape(8.dp))
                                        .clickable { selectedRam = r }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        l,
                                        color = if (sel) colors.onAccent else colors.text,
                                        fontSize = 13.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        // Form Factor
                        Text(
                            text = Localization.t("system_type_label", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Desktop" to Localization.t("type_desktop", appLanguage),
                                "Gaming Laptop" to Localization.t("type_laptop", appLanguage)
                            ).forEach { (canonical, display) ->
                                val sel = selectedFormFactor == canonical
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) colors.accentLime else colors.surfaceElevated)
                                        .border(1.dp, if (sel) colors.accentLime else colors.border, RoundedCornerShape(8.dp))
                                        .clickable { selectedFormFactor = canonical }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = display,
                                        color = if (sel) colors.onAccent else colors.text,
                                        fontSize = 13.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                // Expected Performance Range (honest estimate)
                val expectedRangeText = remember(selectedGpu, selectedRes, selectedFps, appLanguage) {
                    val gpu = GpuDatabase.findGpu(selectedGpu)
                    val resPenalty = if (selectedRes == "4K") 2 else if (selectedRes == "1440p") 1 else 0
                    val fpsPenalty = if (selectedFps >= 120) 2 else if (selectedFps >= 90) 1 else 0
                    val score = (gpu.tier - resPenalty - fpsPenalty).coerceIn(1, 4)
                    val (lowFps, highFps) = when (score) {
                        4 -> (selectedFps - 5).coerceAtLeast(30) to (selectedFps + 15)
                        3 -> (selectedFps - 10).coerceAtLeast(25) to (selectedFps + 5)
                        2 -> (selectedFps * 0.85).toInt() to selectedFps
                        else -> (selectedFps * 0.70).toInt() to (selectedFps * 0.90).toInt()
                    }
                    Localization.t("likely_fps_estimated", appLanguage, lowFps, highFps)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = Localization.t("estimated_perf_label", appLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = expectedRangeText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentLime,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sticky Save Button
            Button(
                onClick = {
                    val newConfig = UserPcConfig(
                        gpuSeries = selectedSeries,
                        gpuModel = selectedGpu,
                        vramGb = selectedVram,
                        cpuTier = selectedCpu,
                        ramGb = selectedRam,
                        resolution = selectedRes,
                        targetFps = selectedFps,
                        presetMode = currentConfig.presetMode
                    )
                    onSave(newConfig)
                },
                interactionSource = saveInteractionSource,
                modifier = Modifier
                    .testTag("save_pc_config_button")
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .pressScaleEffect(saveInteractionSource, isReducedMotion, targetScale = 0.97f, durationMs = 100),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentLime,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = Localization.t("save_profile_btn", appLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
