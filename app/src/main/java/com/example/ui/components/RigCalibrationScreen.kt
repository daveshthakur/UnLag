package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CpuTier
import com.example.data.model.GpuDatabase
import com.example.data.model.PresetMode
import com.example.data.model.UserPcConfig
import com.example.engine.RigRank
import com.example.ui.theme.LocalAppColors
import com.example.util.AppLanguage
import com.example.util.Localization
import com.example.util.accessibleFocusRing
import com.example.util.rememberIsReducedMotion

private data class QuickRigTemplate(
    val titleKey: String,
    val subtitle: String,
    val series: String,
    val gpuModel: String,
    val vramGb: Int,
    val cpuTier: CpuTier,
    val ramGb: Int
)

private val QUICK_RIG_PRESETS = listOf(
    QuickRigTemplate("build_mainstream", "RTX 3060 · 12GB", "RTX 30 Series", "GeForce RTX 3060", 12, CpuTier.MID, 16),
    QuickRigTemplate("build_modern", "RTX 4060 · 8GB", "RTX 40 Series", "GeForce RTX 4060", 8, CpuTier.MID, 16),
    QuickRigTemplate("build_radeon", "RX 7800 XT · 16GB", "AMD Radeon RX 7000", "Radeon RX 7800 XT", 16, CpuTier.HIGH, 32),
    QuickRigTemplate("build_budget", "GTX 1650 · 4GB", "GTX 16 Series", "GeForce GTX 1650", 4, CpuTier.BUDGET, 8)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RigCalibrationScreen(
    initialConfig: UserPcConfig,
    onComplete: (UserPcConfig) -> Unit,
    onSkip: () -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val isReducedMotion = rememberIsReducedMotion()

    var currentStep by remember { mutableIntStateOf(0) }
    var selectedSeries by remember { mutableStateOf(initialConfig.gpuSeries) }
    var selectedGpu by remember { mutableStateOf(initialConfig.gpuModel) }
    var selectedVram by remember { mutableIntStateOf(initialConfig.vramGb) }
    var selectedCpu by remember { mutableStateOf(initialConfig.cpuTier) }
    var selectedRam by remember { mutableIntStateOf(initialConfig.ramGb) }
    var selectedRes by remember { mutableStateOf(initialConfig.resolution) }
    var selectedFps by remember { mutableIntStateOf(initialConfig.targetFps) }
    var selectedMode by remember { mutableStateOf(initialConfig.presetMode) }
    var isGpuDropdownOpen by remember { mutableStateOf(false) }

    val draftConfig = remember(
        selectedSeries, selectedGpu, selectedVram, selectedCpu, selectedRam, selectedRes, selectedFps, selectedMode
    ) {
        UserPcConfig(
            gpuSeries = selectedSeries,
            gpuModel = selectedGpu,
            vramGb = selectedVram,
            cpuTier = selectedCpu,
            ramGb = selectedRam,
            resolution = selectedRes,
            targetFps = selectedFps,
            presetMode = selectedMode
        )
    }
    val previewRank = remember(draftConfig) { RigRank.calculateRank(draftConfig) }

    BackHandler {
        if (currentStep > 0) {
            currentStep -= 1
        } else {
            onSkip()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accentLime.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.10f),
                        radius = size.width * 0.75f
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.15f, size.height * 0.10f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.accentCyan.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.85f),
                        radius = size.width * 0.8f
                    ),
                    radius = size.width * 0.8f,
                    center = Offset(size.width * 0.90f, size.height * 0.85f)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand + Step Header
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .border(1.2.dp, colors.accentLime.copy(alpha = 0.9f), RoundedCornerShape(11.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.unlag_logo_launcher),
                                contentDescription = "UnLag Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.28f
                                        scaleY = 1.28f
                                    },
                                contentScale = ContentScale.Crop
                            )
                        }
                        Column {
                            Text(
                                text = "UNLAG",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.text,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = "${Localization.t("calib_header", appLanguage)} · 0${currentStep + 1}/03",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentLime,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .testTag("calibration_skip_button")
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = Localization.t("skip_btn", appLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // 3-Segment Progress Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val stepTitles = listOf(
                        Localization.t("calib_step_1", appLanguage),
                        Localization.t("calib_step_2", appLanguage),
                        Localization.t("calib_step_3", appLanguage)
                    )
                    stepTitles.forEachIndexed { idx, label ->
                        val active = idx <= currentStep
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (active) colors.accentLime else colors.border)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx == currentStep) colors.accentLime else colors.textMuted,
                                fontSize = 10.sp,
                                fontWeight = if (idx == currentStep) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Center Interactive Step Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (isReducedMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            (slideInHorizontally { it / 5 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 5 } + fadeOut())
                        }
                    },
                    label = "calibration_step_transition"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (step) {
                            0 -> {
                                StepHeader(
                                    icon = Icons.Default.Memory,
                                    title = Localization.t("calib_gpu_title", appLanguage),
                                    subtitle = Localization.t("calib_gpu_sub", appLanguage)
                                )

                                Text(
                                    text = Localization.t("popular_builds", appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QUICK_RIG_PRESETS.chunked(2).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowItems.forEach { tpl ->
                                                val isChosen = selectedGpu == tpl.gpuModel
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isChosen) colors.accentLime.copy(alpha = 0.14f) else colors.surface)
                                                        .border(
                                                            1.2.dp,
                                                            if (isChosen) colors.accentLime else colors.border,
                                                            RoundedCornerShape(12.dp)
                                                        )
                                                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            selectedSeries = tpl.series
                                                            selectedGpu = tpl.gpuModel
                                                            selectedVram = tpl.vramGb
                                                            selectedCpu = tpl.cpuTier
                                                            selectedRam = tpl.ramGb
                                                        }
                                                        .padding(12.dp)
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Text(
                                                            text = Localization.t(tpl.titleKey, appLanguage),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isChosen) colors.accentLime else colors.accentCyan,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = tpl.subtitle,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = colors.text,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = Localization.t("or_pick_exact_gpu", appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GpuDatabase.SERIES_LIST.forEach { series ->
                                        val isSel = selectedSeries == series
                                        Box(
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSel) colors.accentLime else colors.surfaceElevated)
                                                .border(
                                                    1.dp,
                                                    if (isSel) colors.accentLime else colors.border,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    selectedSeries = series
                                                    GpuDatabase.getGpusForSeries(series).firstOrNull()?.let {
                                                        selectedGpu = it.name
                                                        selectedVram = it.defaultVramGb
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = series,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSel) colors.onAccent else colors.text,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surface)
                                            .border(1.2.dp, colors.border, RoundedCornerShape(12.dp))
                                            .clickable { isGpuDropdownOpen = true }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = selectedGpu,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = colors.text,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${selectedVram}GB VRAM · $selectedSeries",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentLime
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = Localization.t("select_gpu_cd", appLanguage),
                                            tint = colors.accentLime
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = isGpuDropdownOpen,
                                        onDismissRequest = { isGpuDropdownOpen = false },
                                        modifier = Modifier
                                            .background(colors.surfaceElevated)
                                            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                    ) {
                                        GpuDatabase.getGpusForSeries(selectedSeries).forEach { gpu ->
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = gpu.name,
                                                            color = if (selectedGpu == gpu.name) colors.accentLime else colors.text,
                                                            fontWeight = if (selectedGpu == gpu.name) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                        Text(
                                                            text = "${gpu.defaultVramGb}GB",
                                                            color = colors.textMuted,
                                                            modifier = Modifier.padding(start = 12.dp)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    selectedGpu = gpu.name
                                                    selectedVram = gpu.defaultVramGb
                                                    isGpuDropdownOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            1 -> {
                                StepHeader(
                                    icon = Icons.Default.DisplaySettings,
                                    title = Localization.t("calib_display_title", appLanguage),
                                    subtitle = Localization.t("calib_display_sub", appLanguage)
                                )

                                Text(
                                    text = Localization.t("monitor_res_label", appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "1080p" to Localization.t("res_sub_1080", appLanguage),
                                        "1440p" to Localization.t("res_sub_1440", appLanguage),
                                        "4K" to Localization.t("res_sub_4k", appLanguage)
                                    ).forEach { (res, sub) ->
                                        val isSel = selectedRes == res
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSel) colors.accentLime else colors.surface)
                                                .border(
                                                    1.2.dp,
                                                    if (isSel) colors.accentLime else colors.border,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable { selectedRes = res }
                                                .padding(vertical = 14.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = res,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (isSel) colors.onAccent else colors.text,
                                                    fontWeight = FontWeight.Black
                                                )
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSel) colors.onAccent.copy(alpha = 0.78f) else colors.textMuted,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = Localization.t("target_fps_label", appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(60, 90, 120, 144).forEach { fps ->
                                        val isSel = selectedFps == fps
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSel) colors.accentLime else colors.surface)
                                                .border(
                                                    1.2.dp,
                                                    if (isSel) colors.accentLime else colors.border,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable { selectedFps = fps }
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$fps FPS",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSel) colors.onAccent else colors.text,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = Localization.t("cpu_mem_class_label", appLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CpuTier.entries.forEach { tier ->
                                        val isSel = selectedCpu == tier
                                        val ramHint = when (tier) {
                                            CpuTier.BUDGET -> 8
                                            CpuTier.MID -> 16
                                            CpuTier.HIGH -> 32
                                        }
                                        val tierLabel = when (tier) {
                                            CpuTier.BUDGET -> Localization.t("cpu_budget", appLanguage)
                                            CpuTier.MID -> Localization.t("cpu_mid", appLanguage)
                                            CpuTier.HIGH -> Localization.t("cpu_high", appLanguage)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSel) colors.accentLime.copy(alpha = 0.14f) else colors.surface)
                                                .border(
                                                    1.2.dp,
                                                    if (isSel) colors.accentLime else colors.border,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    selectedCpu = tier
                                                    selectedRam = ramHint
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tierLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.text,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                            )
                                            if (isSel) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = colors.accentLime,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                StepHeader(
                                    icon = Icons.Default.Tune,
                                    title = Localization.t("calib_mode_title", appLanguage),
                                    subtitle = Localization.t("calib_mode_sub", appLanguage)
                                )

                                ModeChoiceCard(
                                    title = Localization.t("mode_balanced", appLanguage),
                                    badge = Localization.t("badge_recommended", appLanguage),
                                    description = Localization.t("mode_balanced_desc", appLanguage),
                                    accentColor = colors.accentLime,
                                    isSelected = selectedMode == PresetMode.BALANCED,
                                    onClick = { selectedMode = PresetMode.BALANCED }
                                )

                                ModeChoiceCard(
                                    title = Localization.t("mode_max_fps", appLanguage),
                                    badge = Localization.t("badge_lowest_latency", appLanguage),
                                    description = Localization.t("mode_max_fps_desc", appLanguage),
                                    accentColor = colors.accentCyan,
                                    isSelected = selectedMode == PresetMode.MAX_FPS,
                                    onClick = { selectedMode = PresetMode.MAX_FPS }
                                )

                                // Live Rig Rank Preview Card
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(colors.surfaceElevated, colors.surface)
                                            )
                                        )
                                        .border(1.2.dp, previewRank.composeColor.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = Localization.t("est_rig_class", appLanguage),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textMuted,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${previewRank.title.uppercase()} ${Localization.t("tier_suffix", appLanguage)}",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = previewRank.composeColor,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "${selectedGpu.replace("GeForce ", "")} · $selectedRes @ $selectedFps FPS",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(previewRank.composeColor.copy(alpha = 0.16f))
                                                .border(1.5.dp, previewRank.composeColor, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Speed,
                                                contentDescription = null,
                                                tint = previewRank.composeColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep -= 1 },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 52.dp)
                            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(14.dp)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colors.text
                        ),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                            brush = SolidColor(colors.border)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = Localization.t("back_btn", appLanguage),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(Localization.t("back_btn", appLanguage), fontWeight = FontWeight.SemiBold)
                    }
                }

                Button(
                    onClick = {
                        if (currentStep < 2) {
                            currentStep += 1
                        } else {
                            onComplete(draftConfig)
                        }
                    },
                    modifier = Modifier
                        .testTag(if (currentStep < 2) "calibration_next_button" else "calibration_finish_button")
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .accessibleFocusRing(colors.focusRing, RoundedCornerShape(14.dp)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = colors.onAccent
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (currentStep < 2) {
                            Localization.t("continue_btn", appLanguage)
                        } else {
                            Localization.t("enter_cockpit_btn", appLanguage)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (currentStep < 2) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentLime.copy(alpha = 0.14f))
                    .border(1.dp, colors.accentLime.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentLime,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun ModeChoiceCard(
    title: String,
    badge: String,
    description: String,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) accentColor.copy(alpha = 0.12f) else colors.surface)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accentColor else colors.border,
                shape = RoundedCornerShape(14.dp)
            )
            .accessibleFocusRing(colors.focusRing, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .border(0.8.dp, accentColor, RoundedCornerShape(5.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            lineHeight = 18.sp
        )
    }
}
