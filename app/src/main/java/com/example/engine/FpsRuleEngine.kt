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
                game.genre.contains("Hero Shooter", ignoreCase = true) ||
                game.genre.contains("Battle Royale", ignoreCase = true)

        val effectiveUpscalers: List<String> = game.supportedUpscalers ?: run {
            val joinedKeys = game.settings.joinToString(" ") { "${it.key} ${it.label}".lowercase() }
            buildList {
                if (joinedKeys.contains("dlss") || game.presets.any { it.upscaler.contains("DLSS", ignoreCase = true) }) add("DLSS")
                if (joinedKeys.contains("fsr") || joinedKeys.contains("fidelityfx") || game.presets.any { it.upscaler.contains("FSR", ignoreCase = true) }) add("FSR")
                if (joinedKeys.contains("xess")) add("XeSS")
                if (joinedKeys.contains("tsr")) add("TSR")
                if (joinedKeys.contains("taau")) add("TAAU")
                if (joinedKeys.contains("render_scale") || joinedKeys.contains("render scale")) add("Render Scale")
                if (isEmpty() && game.presets.isEmpty() && game.settings.none { it.key.contains("upscal") }) {
                    add("DLSS"); add("FSR")
                }
            }
        }
        val hasInGameUpscaler = effectiveUpscalers.isNotEmpty()
        val supportsDlss = effectiveUpscalers.any { it.equals("DLSS", ignoreCase = true) }
        val supportsFsr = effectiveUpscalers.any { it.equals("FSR", ignoreCase = true) }
        val supportsXess = effectiveUpscalers.any { it.equals("XeSS", ignoreCase = true) }
        val supportsTsr = effectiveUpscalers.any { it.equals("TSR", ignoreCase = true) || it.equals("TAAU", ignoreCase = true) }
        val supportsRenderScale = effectiveUpscalers.any { it.equals("Render Scale", ignoreCase = true) }

        val recommendedSettingsList = game.settings.map { setting ->
            buildSettingRecommendation(
                setting = setting,
                basePresetTierScore = effectiveTierScore,
                presetOverride = if (clampedOffset == 0) matchingPreset?.values?.get(setting.key) else null,
                tierOffset = clampedOffset,
                vramGb = pc.vramGb,
                isRtxCard = isRtxCard,
                isRtx30OrAbove = isRtx30OrAbove,
                isRtx40Or50 = isRtx40Or50,
                isCompetitiveGame = isCompetitiveGame,
                supportsFsr = supportsFsr,
                resolution = pc.resolution,
                targetFps = pc.targetFps,
                cpuTier = pc.cpuTier
            )
        }

        // Upscaler recommendation strictly grounded in the game's actual supported upscalers
        val upscaler = when {
            !hasInGameUpscaler -> "Native (No in-game upscaler)"
            isRtxCard && supportsDlss -> when {
                clampedOffset <= -2 || pc.resolution == "4K" -> "DLSS Performance"
                clampedOffset <= -1 -> "DLSS Balanced"
                clampedOffset >= 2 -> "DLSS Quality"
                else -> "DLSS Quality"
            }
            supportsFsr -> when {
                game.id == "cs2" -> if (clampedOffset <= -1) "FidelityFX Super Resolution: Balanced" else "FidelityFX Super Resolution: Quality"
                clampedOffset <= -1 || pc.resolution == "4K" -> "FSR Performance"
                else -> "FSR Quality"
            }
            supportsXess -> if (clampedOffset <= -1 || pc.resolution == "4K") "XeSS Performance" else "XeSS Quality"
            supportsTsr -> {
                val tech = effectiveUpscalers.first { it.equals("TSR", ignoreCase = true) || it.equals("TAAU", ignoreCase = true) }
                if (clampedOffset <= -1) "$tech Balanced" else "$tech Quality"
            }
            supportsRenderScale -> if (clampedOffset <= -1) "Render Scale: Balanced" else "Render Scale: Quality"
            supportsDlss -> "Native (In-game DLSS requires RTX GPU)"
            else -> "Native (No in-game upscaler)"
        }

        // Frame Generation recommendation strictly gated on whether the game actually has Frame Generation
        val frameGen = if (!game.supportsFrameGen) {
            null
        } else {
            when {
                isRtx40Or50 && isCompetitiveGame ->
                    "In-Game Frame Generation: Recommend OFF in competitive shooters to minimize input latency."
                isRtx40Or50 ->
                    "In-Game DLSS Frame Generation: Available for smoother frame pacing (best when base FPS >= 50)."
                supportsFsr ->
                    "In-Game Frame Generation: Use FSR 3 Frame Generation if supported on your GPU (best when base FPS >= 50)."
                else -> null
            }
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
            lastVerified = resolvedVerified,
            hasInGameUpscaler = hasInGameUpscaler
        )
    }

    private fun buildSettingRecommendation(
        setting: GameSettingDef,
        basePresetTierScore: Int,
        presetOverride: String?,
        tierOffset: Int,
        vramGb: Int,
        isRtxCard: Boolean,
        isRtx30OrAbove: Boolean,
        isRtx40Or50: Boolean,
        isCompetitiveGame: Boolean,
        supportsFsr: Boolean,
        resolution: String,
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

        val keyLower = setting.key.lowercase()
        val labelLower = setting.label.lowercase()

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

        val validOverride = presetOverride?.takeIf { ov -> options.any { it.equals(ov, ignoreCase = true) } }
        var chosenValue = validOverride ?: options[baseIndex]
        var why = when (setting.fpsImpact.lowercase()) {
            "high" -> "Noticeable frame rate impact; tuned to safeguard target frame pacing."
            "medium" -> "Balanced visual fidelity without steep performance cost."
            else -> "Negligible GPU load; kept high for visual clarity."
        }

        val isUpscalerSetting = keyLower.contains("dlss") || keyLower.contains("fsr") ||
                keyLower.contains("fidelityfx") || keyLower.contains("xess") ||
                keyLower.contains("upscal") || keyLower == "render_scale" ||
                keyLower == "super_resolution_mode" || keyLower == "resolution_scale"

        if (isUpscalerSetting && validOverride == null) {
            // Semantic matching for upscaling options regardless of ascending/descending option order
            val isDlssOnly = keyLower.contains("dlss") && !keyLower.contains("fsr") &&
                    !keyLower.contains("xess") && !labelLower.contains("fsr") && !labelLower.contains("xess")
            if (isDlssOnly && !isRtxCard) {
                chosenValue = options.firstOrNull {
                    it.equals("Off", ignoreCase = true) || it.equals("Disabled", ignoreCase = true) ||
                            it.contains("TAA", ignoreCase = true) || it.contains("Native", ignoreCase = true)
                } ?: options.first()
                why = "DLSS requires an RTX GPU; keeping native/standard anti-aliasing on your card."
            } else {
                chosenValue = when {
                    tierOffset <= -2 -> options.firstOrNull {
                        it.contains("Performance", ignoreCase = true) || it == "50%" || it == "70"
                    } ?: options.first()
                    tierOffset == -1 || resolution == "4K" -> options.firstOrNull {
                        it.contains("Balanced", ignoreCase = true) || it.contains("Performance", ignoreCase = true) || it == "75%" || it == "85"
                    } ?: options[baseIndex]
                    tierOffset >= 2 -> options.firstOrNull {
                        it.contains("Native", ignoreCase = true) || it.contains("DLAA", ignoreCase = true) ||
                                it.contains("TAA", ignoreCase = true) || it.equals("Off", ignoreCase = true) ||
                                it.contains("Disabled", ignoreCase = true) || it == "100%" || it == "100"
                    } ?: options.firstOrNull { it.contains("Quality", ignoreCase = true) } ?: options.last()
                    else -> options.firstOrNull {
                        it.contains("Quality", ignoreCase = true) || it.contains("66%", ignoreCase = true) || it == "100%" || it == "100"
                    } ?: options[baseIndex]
                }
            }
        }

        // Frame Generation setting in-game
        if (keyLower.contains("frame_gen")) {
            if (!isRtx40Or50 && !supportsFsr) {
                chosenValue = options.firstOrNull { it.equals("Off", ignoreCase = true) || it.equals("Disabled", ignoreCase = true) }
                    ?: options.first()
                why = "Requires RTX 40/50 hardware or supported FSR 3 interpolation."
            } else if (isCompetitiveGame) {
                chosenValue = options.firstOrNull { it.equals("Off", ignoreCase = true) || it.equals("Disabled", ignoreCase = true) }
                    ?: options.first()
                why = "Kept off in competitive matches to avoid added frame interpolation latency."
            }
        }

        // Rule 1: Ray tracing / Path tracing off below RTX 30-series class or when target FPS is 90+
        if (keyLower.contains("ray") || keyLower.contains("tracing") || keyLower.contains("lumen_hardware")) {
            if (!isRtx30OrAbove || targetFps >= 90) {
                chosenValue = options.firstOrNull { it.equals("Off", ignoreCase = true) || it.equals("Disabled", ignoreCase = true) }
                    ?: options.first()
                why = "Ray tracing is disabled to eliminate huge frame-time spikes and ensure rock-solid FPS."
            }
        }

        // Rule 2: Keep textures high if VRAM >= 8GB; lower if VRAM <= 6GB (never apply to texture filtering!)
        val isTexturePoolSetting = (keyLower.contains("texture") || keyLower.contains("vram") || keyLower.contains("streaming_memory")) &&
                !keyLower.contains("filtering") && !keyLower.contains("filter") && !keyLower.contains("aniso")
        if (isTexturePoolSetting) {
            if (vramGb >= 8) {
                val highOption = options.lastOrNull {
                    it.equals("High", ignoreCase = true) || it.equals("Very High", ignoreCase = true) ||
                            it.equals("Ultra", ignoreCase = true) || it.contains("8GB", ignoreCase = true) ||
                            it.contains("4GB", ignoreCase = true)
                } ?: options.last()
                chosenValue = highOption
                why = "Your ${vramGb}GB VRAM easily handles crisp textures with practically zero loss in GPU frames."
            } else if (vramGb <= 6) {
                val lowOption = options.firstOrNull {
                    it.contains("2GB", ignoreCase = true) || it.equals("Medium", ignoreCase = true) ||
                            it.equals("Normal", ignoreCase = true) || it.equals("Low", ignoreCase = true)
                } ?: options.first()
                chosenValue = lowOption
                why = "Restricted texture streaming prevents VRAM pool overflow and sudden camera-pan stuttering."
            }
        }

        // Keep Texture / Anisotropic Filtering crisp (negligible FPS cost on modern GPUs)
        if ((keyLower.contains("filtering") || keyLower.contains("aniso")) && validOverride == null) {
            chosenValue = options.lastOrNull {
                it.contains("8x", ignoreCase = true) || it.contains("16x", ignoreCase = true) || it.equals("High", ignoreCase = true)
            } ?: options.last()
            why = "Texture filtering keeps angled ground and wall textures sharp for virtually zero FPS cost."
        }

        // Keep NVIDIA Reflex & Multithreaded Rendering enabled for latency / CPU scaling
        if ((keyLower.contains("reflex") || keyLower.contains("multithreaded")) && validOverride == null) {
            chosenValue = if (isCompetitiveGame && tierOffset <= -1) {
                options.firstOrNull { it.contains("Boost", ignoreCase = true) }
                    ?: options.firstOrNull { it.equals("On", ignoreCase = true) || it.equals("Enabled", ignoreCase = true) }
                    ?: options.last()
            } else {
                options.firstOrNull { it.equals("On", ignoreCase = true) || it.equals("Enabled", ignoreCase = true) }
                    ?: options.last()
            }
            why = if (keyLower.contains("multithreaded")) {
                "Enables multi-core CPU rendering for noticeably higher and steadier frame rates."
            } else {
                "Reduces click-to-display system latency without sacrificing graphics quality."
            }
        }

        // Keep VSync Off by default unless overridden
        if (keyLower.contains("vsync") && validOverride == null) {
            chosenValue = options.firstOrNull { it.equals("Off", ignoreCase = true) || it.equals("Disabled", ignoreCase = true) }
                ?: options.first()
            why = "Disabled to prevent frame buffering input lag and sudden FPS halving."
        }

        // Rule 3: Shadows, volumetric effects, and ambient occlusion are the first to reduce
        if (keyLower.contains("shadow") || keyLower.contains("volumetric") || keyLower.contains("fog") ||
            keyLower.contains("ambient") || keyLower.contains("ssao") || keyLower.contains("hbao") || keyLower.contains("reflection")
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
                chosenValue = options.firstOrNull {
                    it.equals("Low", ignoreCase = true) || it.equals("Off", ignoreCase = true)
                } ?: options.first()
                why = "Tuned down to alleviate CPU draw call and game-thread bottlenecking on budget processors."
            }
        }

        // Plain-English description ("What does this setting actually do?")
        val simpleDescription = when {
            keyLower.contains("frame_gen") ->
                "Generates interpolated frames between real rendered frames for smoother motion when baseline FPS is already steady."
            isUpscalerSetting ->
                "Renders internally at a lower resolution and reconstructs crisp detail to boost FPS substantially."
            keyLower.contains("ray") || keyLower.contains("tracing") ->
                "Simulates real-world light bounces and reflections. Looks amazing, but cuts frame rates heavily on most graphics cards."
            keyLower.contains("nanite") ->
                "Virtualizes ultra-dense polygon geometry on meshes and terrain; GPU-heavy on older cards."
            keyLower.contains("lumen") || keyLower.contains("global_illumination") || keyLower.contains("indirect_lighting") ->
                "Calculates how light realistically bounces across rooms and outdoor terrain. Demands significant GPU compute."
            keyLower.contains("shadow") ->
                "Controls the sharpness and resolution of world shadows. High values heavily tax the GPU shading units."
            keyLower.contains("volumetric") || keyLower.contains("fog") || keyLower.contains("cloud") || keyLower.contains("atmospheric") ->
                "Renders dense 3D fog, mist, clouds, and atmospheric god rays. One of the heaviest graphics effects in modern games."
            isTexturePoolSetting ->
                "Determines surface sharpness on characters, weapons, and terrain. Heavy on GPU video memory (VRAM), with near-zero render speed cost if it fits."
            keyLower.contains("ambient") || keyLower.contains("ssao") || keyLower.contains("hbao") ->
                "Adds soft contact shadows in corners and crevices where objects meet. Adds depth with moderate GPU load."
            keyLower.contains("reflection") || keyLower == "ssr" || keyLower == "sss_quality" ->
                "Renders dynamic reflections on water puddles, glass windows, and shiny surfaces. Stresses GPU rasterization."
            keyLower.contains("crowd") || keyLower.contains("population") || keyLower.contains("traffic") ->
                "Governs how many background pedestrians, NPCs, or vehicles spawn. Taxes your CPU main thread rather than GPU."
            keyLower.contains("antialiasing") || keyLower.contains("anti_aliasing") || keyLower.contains("fxaa") || keyLower.contains("msaa") ->
                "Smooths out jagged staircase edges on fences, wires, and character silhouettes."
            keyLower.contains("filtering") || keyLower.contains("aniso") ->
                "Keeps ground and wall textures sharp when viewed at slanted angles in the distance. Practically free visual upgrade on modern GPUs."
            keyLower.contains("lighting") ->
                "Controls dynamic light sources and bounce lighting precision across the scene."
            keyLower.contains("hair") || keyLower.contains("fur") ->
                "Renders dynamic multi-strand hair and fur. Can cause heavy FPS drops in close-up character shots."
            keyLower.contains("vegetation") || keyLower.contains("grass") || keyLower.contains("foliage") || keyLower.contains("undergrowth") || keyLower.contains("tree") ->
                "Controls the density and draw distance of grass, bushes, and trees."
            keyLower.contains("view_distance") || keyLower.contains("draw_distance") || keyLower.contains("lod") || keyLower.contains("visibility") ->
                "Sets how far away buildings, terrain, and distant objects render at full geometric detail."
            keyLower.contains("effect") || keyLower.contains("particle") || keyLower.contains("vfx") ->
                "Controls visual density of explosions, fire, smoke, and combat particles during intense action."
            keyLower.contains("reflex") || keyLower.contains("latency") ->
                "Synchronizes CPU frame preparation with GPU rendering to reduce click-to-screen input lag."
            keyLower.contains("multithreaded") ->
                "Distributes rendering work across multiple CPU cores to boost frame rates in CPU-bound scenes."
            keyLower.contains("tessellation") || keyLower.contains("terrain") || keyLower.contains("mesh") || keyLower.contains("model") ->
                "Controls geometric polygon detail on terrain surfaces, characters, and world props."
            keyLower.contains("water") || keyLower.contains("ocean") ->
                "Controls wave simulation, refraction, and surface caustics on rivers, lakes, and oceans."
            keyLower.contains("mirror") ->
                "Controls rendering resolution inside vehicle or environment mirrors, which renders the scene twice."
            keyLower.contains("vsync") ->
                "Locks frame output to monitor refresh rate to stop tearing, at the cost of extra input latency."
            else -> "Tunes the rendering precision and detail level for this in-game setting."
        }

        // Hardware Impact Priority (GPU Heavy, VRAM Heavy, CPU Heavy, or Balanced)
        val hardwarePriority = when {
            isTexturePoolSetting -> "VRAM Heavy"
            keyLower.contains("crowd") || keyLower.contains("population") || keyLower.contains("ragdoll") ||
                    keyLower.contains("traffic") || keyLower.contains("multithreaded") || keyLower.contains("lod") -> "CPU Heavy"
            keyLower.contains("ray") || keyLower.contains("tracing") || keyLower.contains("shadow") ||
                    keyLower.contains("volumetric") || keyLower.contains("fog") || keyLower.contains("reflection") ||
                    keyLower.contains("ssao") || keyLower.contains("hbao") || keyLower.contains("ambient") ||
                    keyLower.contains("lighting") || keyLower.contains("global_illumination") || keyLower.contains("lumen") ||
                    keyLower.contains("nanite") || keyLower.contains("hair") || keyLower.contains("msaa") -> "GPU Heavy"
            else -> "Balanced"
        }

        // FPS Gain Estimate when tuned from native Ultra
        val fpsGainEstimate = when {
            isUpscalerSetting -> "+20% - 45% FPS"
            keyLower.contains("ray") || keyLower.contains("tracing") -> "+20% - 35% FPS"
            keyLower.contains("volumetric") || keyLower.contains("fog") || keyLower.contains("shadow") ||
                    keyLower.contains("reflection") || keyLower.contains("lumen") || keyLower.contains("nanite") -> "+10% - 16% FPS"
            keyLower.contains("ambient") || keyLower.contains("ssao") || keyLower.contains("hbao") ||
                    keyLower.contains("lighting") || keyLower.contains("hair") || keyLower.contains("crowd") -> "+6% - 10% FPS"
            isTexturePoolSetting -> "+1% - 3% FPS (Stutter Shield)"
            keyLower.contains("filtering") || keyLower.contains("aniso") -> "<2% FPS (Free Quality)"
            else -> "+3% - 6% FPS"
        }

        // Tweak Priority (1 = Top Tweak Priority, 2 = Medium, 3 = Minor / Quality Focus)
        val tweakPriority = when {
            isUpscalerSetting || keyLower.contains("ray") || keyLower.contains("tracing") ||
                    keyLower.contains("volumetric") || keyLower.contains("fog") || keyLower.contains("shadow") ||
                    keyLower.contains("reflection") || keyLower.contains("lumen") || keyLower.contains("nanite") -> 1
            keyLower.contains("ambient") || keyLower.contains("ssao") || keyLower.contains("hbao") ||
                    keyLower.contains("lighting") || keyLower.contains("hair") || keyLower.contains("crowd") ||
                    keyLower.contains("population") -> 2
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
