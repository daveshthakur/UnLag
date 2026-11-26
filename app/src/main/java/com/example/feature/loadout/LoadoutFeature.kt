package com.example.feature.loadout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.core.FeatureErrorBoundary
import com.example.core.FeatureFlags
import com.example.data.model.RecommendedSetting
import com.example.util.AppLanguage

data class PartitionedLoadoutSlots(
    val displaySettings: List<RecommendedSetting>,
    val qualitySettings: List<RecommendedSetting>,
    val upscalingSettings: List<RecommendedSetting>
)

/**
 * Isolated Loadout Card feature module.
 * Owns slot partitioning and wraps loadout rendering behind an independent FeatureErrorBoundary.
 */
object LoadoutSlotPartitioner {
    fun partition(settings: List<RecommendedSetting>): PartitionedLoadoutSlots {
        val display = settings.filter { s ->
            val key = s.key.lowercase()
            val label = s.label.lowercase()
            key.contains("resolution") && !key.contains("super_resolution") && !key.contains("render_resolution") && !key.contains("texture_resolution") ||
                key.contains("vsync") || key.contains("display") ||
                key.contains("window") || key.contains("refresh") || key.contains("directx") ||
                key.contains("hdr") || key.contains("high_dynamic_range") ||
                key.contains("reflex") || key.contains("multithreaded") ||
                key == "rendering_mode" ||
                label.contains("v-sync") || label.contains("display mode") || label.contains("aspect") ||
                label.contains("rendering mode") || label.contains("directx") || label.contains("reflex")
        }

        val upscaling = settings.filter { s ->
            val key = s.key.lowercase()
            val label = s.label.lowercase()
            key.contains("dlss") || key.contains("fsr") || key.contains("fidelityfx") || key.contains("xess") ||
                key.contains("upscal") || key.contains("frame_gen") || key.contains("dynamic_res") ||
                key == "render_scale" || key == "super_resolution_mode" || key == "render_resolution" ||
                key == "resolution_scale" ||
                label.contains("dlss") || label.contains("fsr") || label.contains("xess") ||
                label.contains("upscal") || label.contains("frame generation") ||
                label.contains("render scale") || label.contains("super resolution")
        }

        val excludeKeys = (display + upscaling).map { it.key }.toSet()
        val quality = settings.filter { !excludeKeys.contains(it.key) }

        return PartitionedLoadoutSlots(
            displaySettings = display,
            qualitySettings = quality,
            upscalingSettings = upscaling
        )
    }
}

@Composable
fun LoadoutCardFeatureSlot(
    settings: List<RecommendedSetting>,
    appLanguage: AppLanguage,
    modifier: Modifier = Modifier,
    content: @Composable (PartitionedLoadoutSlots) -> Unit
) {
    if (!FeatureFlags.loadoutCard) return

    val prepareSlots = remember(settings) {
        { LoadoutSlotPartitioner.partition(settings) }
    }

    FeatureErrorBoundary(
        featureKey = "loadout_card",
        appLanguage = appLanguage,
        modifier = modifier,
        prepareState = prepareSlots
    ) { partitioned ->
        content(partitioned)
    }
}
