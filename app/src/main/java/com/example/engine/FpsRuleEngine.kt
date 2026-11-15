package com.example.engine

import com.example.data.model.CpuTier
import com.example.data.model.Game
import com.example.data.model.GamePresetDef
import com.example.data.model.GameSettingDef
import com.example.data.model.GpuDatabase
import com.example.data.model.PresetMode
import com.example.data.model.RecommendedPresetResult
import com.example.data.model.RecommendedSetting
import com.example.data.model.UserPcConfig

object FpsRuleEngine {

    fun generateRecommendedSettings(
        game: Game,
        pc: UserPcConfig,
        tierOffset: Int = 0
    ): RecommendedPresetResult {
        val gpuInfo = GpuDatabase.findGpu(pc.gpuModel)
        val gpuTier = gpuInfo.tier

        // Resolution impact
        val resPenalty = when (pc.resolution) {
            "4K" -> 2
            "1440p" -> 1
            else -> 0
        }

        // FPS impact
        val fpsPenalty = when {
            pc.targetFps >= 120 -> 2
            pc.targetFps >= 90 -> 1
            else -> 0
        }

        // CPU tier impact
        val cpuPenalty = if (pc.cpuTier == CpuTier.BUDGET) 1 else 0

        // Preset mode adjustment (Max FPS lowers settings 1 notch for responsiveness)
        val modePenalty = if (pc.presetMode == PresetMode.MAX_FPS) 1 else 0

        val clampedOffset = tierOffset.coerceIn(-2, 2)
        val effectiveTierScore = (gpuTier - resPenalty - fpsPenalty - cpuPenalty - modePenalty + clampedOffset).coerceIn(1, 4)

        val basePresetName = when (effectiveTierScore) {
            1 -> "Low"
            2 -> "Medium"
            3 -> "High"
            else -> "Ultra"
        }

        // Estimated overall boost vs native ultra (more performance bias = larger FPS uplift)
        val totalFpsBoost = when (effectiveTierScore) {
            1 -> "+45% - 65% FPS Uplift"
            2 -> "+30% - 45% FPS Uplift"
            3 -> "+18% - 28% FPS Uplift"
            else -> "+10% - 15% FPS Uplift"
        }

        // Find exact or closest preset override in game JSON
        val matchingPreset: GamePresetDef? = game.presets.firstOrNull {
            it.tier == gpuTier &&
            it.resolution.equals(pc.resolution, ignoreCase = true) &&
            it.targetFps == pc.targetFps
        } ?: game.presets.firstOrNull {
            it.tier == gpuTier && it.resolution.equals(pc.resolution, ignoreCase = true)
        } ?: game.presets.firstOrNull()

        val isRtxCard = gpuInfo.series.startsWith("RTX", ignoreCase = true)
        val isRtx30OrAbove = gpuInfo.series in listOf("RTX 30 Series", "RTX 40 Series", "RTX 50 Series")
        val isRtx40Or50 = gpuInfo.series in listOf("RTX 40 Series", "RTX 50 Series")
        val isCompetitiveGame = game.genre.contains("Competitive", ignoreCase = true) ||
                game.genre.contains("Shooter", ignoreCase = true) ||
                game.genre.contains("Battle Royale", ignoreCase = true)

        val recommendedSettingsList = game.settings.map { setting ->
            buildSettingRecommendation(
                setting = setting,
                basePresetTierScore = effectiveTierScore,
                presetOverride = if (clampedOffset == 0) matchingPreset?.values?.get(setting.key) else null,
                tierOffset = clampedOffset,
                vramGb = pc.vramGb,
                isRtx30OrAbove = isRtx30OrAbove,
                targetFps = pc.targetFps,
                cpuTier = pc.cpuTier
            )
        }

        // Upscaler recommendation shifts naturally across Tune Dial detents
        val upscaler = when {
            isRtxCard && (pc.resolution == "4K" || clampedOffset <= -1) ->
                if (clampedOffset <= -2) "DLSS Performance" else if (pc.resolution == "4K") "DLSS Performance" else "DLSS Balanced"
            isRtxCard && clampedOffset >= 2 -> "DLSS Quality (or DLAA if headroom allows)"
            isRtxCard -> "DLSS Quality"
            clampedOffset <= -1 -> "FSR 2/3 Performance or Resolution Scale (75%)"
            else -> "FSR 2/3 Quality or Resolution Scale (85%)"
        }

        // Frame Generation recommendation
        val frameGen = when {
            isRtx40Or50 && isCompetitiveGame ->
                "Frame Generation: Available on your GPU, but recommend OFF in competitive shooters due to added input latency."
            isRtx40Or50 ->
                "DLSS Frame Generation: Recommended for smooth pacing (ensures fluid frames when base FPS >= 40)."
            isRtxCard ->
                "Frame Generation: Not supported natively on RTX 20/30 series. Use DLSS Super Resolution."
            else ->
                "Frame Generation: Not supported on GTX hardware. Use FSR 3 frame interpolation where available."
        }

        val antiCheatNote = if (game.antiCheat) {
            "Only change settings from inside the game."
        } else null

        val confidence = matchingPreset?.confidence?.takeIf { it.isNotBlank() } ?: "estimated"
        val source = matchingPreset?.source?.takeIf { it.isNotBlank() } ?: "https://unlag.app/methodology#estimated"
        val testedOn = matchingPreset?.testedOn?.trim() ?: ""
        val resolvedVersion = matchingPreset?.gameVersion?.takeIf { it.isNotBlank() } ?: game.gameVersion
        val resolvedVerified = matchingPreset?.lastVerified?.takeIf { it.isNotBlank() } ?: game.lastUpdated
        val generalNote = matchingPreset?.note?.takeIf { it.isNotBlank() }
            ?: "Tailored for ${pc.gpuModel} at ${pc.resolution} targeting ${pc.targetFps} FPS (${pc.presetMode.label})."

        // Calculate expected FPS range based on target FPS, hardware balance, and tune offset
        val target = pc.targetFps
        val baseLow = when (effectiveTierScore) {
            4 -> target - 5
            3 -> target - 10
            2 -> (target * 0.85).toInt()
            else -> (target * 0.70).toInt()
        }
        val baseHigh = when (effectiveTierScore) {
            4 -> target + 15
            3 -> target + 5
            2 -> target
            else -> (target * 0.90).toInt()
        }
        // Negative tierOffset favors FPS (higher range); positive favors visuals (slightly tighter FPS)
        val dialScale = 1f - (clampedOffset * 0.06f)
        val rangeLow = (baseLow * dialScale).toInt().coerceAtLeast(24)
        val rangeHigh = (baseHigh * dialScale).toInt().coerceAtLeast(rangeLow + 8)
        val expectedFpsRange = "likely $rangeLow-$rangeHigh FPS, estimated"

        return RecommendedPresetResult(
            basePresetTierName = basePresetName,
            settings = recommendedSettingsList,
            upscalerRecommendation = upscaler,
            frameGenRecommendation = frameGen,
            antiCheatNote = antiCheatNote,
            confidence = confidence,
            note = generalNote,
            estimatedTotalFpsBoost = totalFpsBoost,
            expectedFpsRange = expectedFpsRange,
            source = source,
            testedOn = testedOn,
            gameVersion = resolvedVersion,
            lastVerified = resolvedVerified
        )
    }

    private fun buildSettingRecommendation(
        setting: GameSettingDef,
        basePresetTierScore: Int,
        presetOverride: String?,
        tierOffset: Int,
        vramGb: Int,
        isRtx30OrAbove: Boolean,
        targetFps: Int,
        cpuTier: CpuTier
    ): RecommendedSetting {
        val options = setting.options
        if (options.isEmpty()) {
            return RecommendedSetting(
                key = setting.key,
                label = setting.label,
                recommendedValue = "Default",
                why = "Default setting value.",
                fpsImpact = setting.fpsImpact,
                simpleDescription = "Default graphical parameter.",
                fpsGainEstimate = "+0% FPS",
                hardwarePriority = "Balanced",
                tweakPriority = 3
            )
        }

        // Index in options array based on tier (1=low, 2=med, 3=high, 4=ultra) + fine dial bias
        val tierBaseIndex = when (basePresetTierScore) {
            1 -> 0
            2 -> (options.size * 0.35).toInt().coerceIn(0, options.lastIndex)
            3 -> (options.size * 0.70).toInt().coerceIn(0, options.lastIndex)
            else -> options.lastIndex
        }
        val baseIndex = when {
            tierOffset <= -2 -> 0
            tierOffset >= 2 -> options.lastIndex
            else -> (tierBaseIndex + if (tierOffset < 0) -1 else if (tierOffset > 0) 1 else 0)
                .coerceIn(0, options.lastIndex)
        }

        var chosenValue = presetOverride ?: options[baseIndex]
        var why = when (setting.fpsImpact.lowercase()) {
            "high" -> "Noticeable frame rate impact; tuned to safeguard target frame pacing."
            "medium" -> "Balanced visual fidelity without steep performance cost."
            else -> "Negligible GPU load; kept high for visual clarity."
        }

        val keyLower = setting.key.lowercase()

        // Rule 1: Ray tracing off below RTX 30-series class or when target FPS is 90+
        if (keyLower.contains("ray") || keyLower.contains("tracing")) {
            if (!isRtx30OrAbove || targetFps >= 90) {
                chosenValue = options.firstOrNull { it.equals("Off", ignoreCase = true) || it.equals("Disabled", ignoreCase = true) }
                    ?: options.first()
                why = "Ray tracing is disabled to eliminate huge frame-time spikes and ensure rock-solid FPS."
            }
        }

        // Rule 2: Keep textures high if VRAM >= 8GB; lower if VRAM <= 6GB
        if (keyLower.contains("texture") || keyLower.contains("vram")) {
            if (vramGb >= 8) {
                val highOption = options.firstOrNull { it.equals("High", ignoreCase = true) || it.equals("Very High", ignoreCase = true) || it.equals("Ultra", ignoreCase = true) }
                    ?: options.last()
                chosenValue = highOption
                why = "Your ${vramGb}GB VRAM easily handles crisp textures with practically zero loss in GPU frames."
            } else if (vramGb <= 6) {
                val lowOption = options.firstOrNull { it.equals("Medium", ignoreCase = true) || it.equals("Normal", ignoreCase = true) || it.equals("Low", ignoreCase = true) }
                    ?: options.first()
                chosenValue = lowOption
                why = "Restricted texture streaming prevents VRAM pool overflow and sudden camera-pan stuttering."
            }
        }

        // Rule 3: Shadows, volumetric effects, and ambient occlusion are the first to reduce
        if (keyLower.contains("shadow") || keyLower.contains("volumetric") || keyLower.contains("fog") ||
            keyLower.contains("ambient") || keyLower.contains("ssao") || keyLower.contains("reflection")
        ) {
            if (basePresetTierScore <= 2) {
                val safeOption = options.firstOrNull {
                    it.equals("Low", ignoreCase = true) || it.equals("Medium", ignoreCase = true) ||
                            it.equals("Disabled", ignoreCase = true) || it.equals("Off", ignoreCase = true)
                } ?: options.first()
                chosenValue = safeOption
                why = "Heavy compute shader load; dropping this setting delivers immediate double-digit FPS recovery."
            }
        }

        // CPU-bound settings (crowd, population, physics)
        if (keyLower.contains("crowd") || keyLower.contains("population") || keyLower.contains("ragdoll")) {
            if (cpuTier == CpuTier.BUDGET) {
                chosenValue = options.firstOrNull { it.equals("Low", ignoreCase = true) } ?: options.first()
                why = "Tuned down to alleviate CPU draw call and game-thread bottlenecking on budget processors."
            }
        }

        // Plain-English description ("What does this setting actually do?")
        val simpleDescription = when {
            keyLower.contains("ray") || keyLower.contains("tracing") ->
                "Simulates real-world light bounces and reflections. Looks amazing, but cuts frame rates in half on most graphics cards."
            keyLower.contains("shadow") ->
                "Controls the sharpness and resolution of world shadows. High values heavily tax the GPU shading units."
            keyLower.contains("volumetric") || keyLower.contains("fog") || keyLower.contains("cloud") ->
                "Renders dense 3D fog, mist, and atmospheric god rays. One of the single heaviest graphics effects in modern games."
            keyLower.contains("texture") || keyLower.contains("vram") ->
                "Determines surface sharpness on characters, weapons, and terrain. Heavy on GPU video memory (VRAM), but has almost zero impact on rendering speed."
            keyLower.contains("ambient") || keyLower.contains("ssao") ->
                "Adds soft contact shadows in corners and crevices where objects meet. Adds depth with moderate GPU load."
            keyLower.contains("reflection") ->
                "Renders dynamic reflections on water puddles, glass windows, and shiny weapons. Stresses GPU rasterization."
            keyLower.contains("crowd") || keyLower.contains("population") ->
                "Governs how many background pedestrians and animals spawn in streets. Taxes your CPU main thread rather than GPU."
            keyLower.contains("antialiasing") || keyLower.contains("anti_aliasing") || keyLower.contains("fxaa") || keyLower.contains("msaa") ->
                "Smooths out jagged staircase edges on fences, wires, and character silhouettes."
            keyLower.contains("filtering") || keyLower.contains("anisotropic") ->
                "Keeps ground and wall textures sharp when viewed at slanted angles in the distance. Free visual upgrade on modern GPUs."
            keyLower.contains("lighting") || keyLower.contains("global_illumination") ->
                "Calculates how light realistically bounces across rooms and outdoor terrain. Demands significant GPU compute."
            keyLower.contains("hair") ->
                "Renders dynamic multi-strand physics for hair and fur. Can cause heavy FPS drops in close-up character shots."
            keyLower.contains("vegetation") || keyLower.contains("grass") || keyLower.contains("foliage") ->
                "Controls the thickness and draw distance of grass, bushes, and trees."
            keyLower.contains("view_distance") ->
                "Sets how far away buildings, terrain, and distant enemies appear before fading into the distance."
            keyLower.contains("effect") || keyLower.contains("particle") ->
                "Controls visual density of explosions, fire, smoke, and magical spell particles during intense action."
            keyLower.contains("reflex") || keyLower.contains("latency") ->
                "Synchronizes CPU frame preparation with GPU rendering to eliminate click-to-screen input lag."
            else -> "Fine-tunes the rendering precision and detail level for this specific graphical component."
        }

        // Hardware Impact Priority (GPU Heavy, VRAM Heavy, CPU Heavy, or Balanced)
        val hardwarePriority = when {
            keyLower.contains("texture") || keyLower.contains("vram") -> "VRAM Heavy"
            keyLower.contains("crowd") || keyLower.contains("population") || keyLower.contains("ragdoll") -> "CPU Heavy"
            keyLower.contains("ray") || keyLower.contains("tracing") || keyLower.contains("shadow") ||
                    keyLower.contains("volumetric") || keyLower.contains("fog") || keyLower.contains("reflection") ||
                    keyLower.contains("ssao") || keyLower.contains("ambient") || keyLower.contains("lighting") ||
                    keyLower.contains("global_illumination") || keyLower.contains("hair") -> "GPU Heavy"
            else -> "Balanced"
        }

        // FPS Gain Estimate when tuned from native Ultra
        val fpsGainEstimate = when {
            keyLower.contains("ray") || keyLower.contains("tracing") -> "+20% - 35% FPS"
            keyLower.contains("volumetric") || keyLower.contains("fog") || keyLower.contains("shadow") || keyLower.contains("reflection") -> "+10% - 16% FPS"
            keyLower.contains("ambient") || keyLower.contains("ssao") || keyLower.contains("lighting") || keyLower.contains("hair") || keyLower.contains("crowd") -> "+6% - 10% FPS"
            keyLower.contains("texture") || keyLower.contains("vram") -> "+1% - 3% FPS (Stutter Shield)"
            keyLower.contains("filtering") || keyLower.contains("anisotropic") -> "<2% FPS (Free Quality)"
            else -> "+3% - 6% FPS"
        }

        // Tweak Priority (1 = Top Tweak Priority, 2 = Medium, 3 = Minor / Quality Focus)
        val tweakPriority = when {
            keyLower.contains("ray") || keyLower.contains("tracing") || keyLower.contains("volumetric") ||
                    keyLower.contains("fog") || keyLower.contains("shadow") || keyLower.contains("reflection") -> 1
            keyLower.contains("ambient") || keyLower.contains("ssao") || keyLower.contains("lighting") ||
                    keyLower.contains("hair") || keyLower.contains("crowd") || keyLower.contains("population") -> 2
            else -> 3
        }

        return RecommendedSetting(
            key = setting.key,
            label = setting.label,
            recommendedValue = chosenValue,
            why = why,
            fpsImpact = setting.fpsImpact,
            simpleDescription = simpleDescription,
            fpsGainEstimate = fpsGainEstimate,
            hardwarePriority = hardwarePriority,
            tweakPriority = tweakPriority
        )
    }
}
