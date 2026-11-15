package com.example.engine

import com.example.data.model.CpuTier
import com.example.data.model.GpuDatabase
import com.example.data.model.PresetMode
import com.example.data.model.UserPcConfig
import kotlin.math.roundToInt

data class CockpitTelemetry(
    val baseStockFps: Int,
    val projectedBalancedFps: Int,
    val projectedMaxFps: Int,
    val activeProjectedFps: Int,
    val boostPercentDelta: Int,
    val headroomStatus: String,
    val gaugeProgress: Float
)

object CockpitTelemetryEngine {

    private val FPS_TARGET_CYCLE = listOf(60, 90, 120, 144)

    fun nextTargetFps(currentFps: Int): Int {
        val idx = FPS_TARGET_CYCLE.indexOf(currentFps)
        return if (idx == -1) 60 else FPS_TARGET_CYCLE[(idx + 1) % FPS_TARGET_CYCLE.size]
    }

    fun computeTelemetry(pc: UserPcConfig): CockpitTelemetry {
        val gpu = GpuDatabase.findGpu(pc.gpuModel)
        val tierBaseFps = when (gpu.tier) {
            1 -> 44f
            2 -> 58f
            3 -> 74f
            4 -> 92f
            5 -> 114f
            6 -> 136f
            else -> 162f
        }

        val resScale = when {
            pc.resolution.equals("4K", ignoreCase = true) -> 0.50f
            pc.resolution.equals("1440p", ignoreCase = true) -> 0.76f
            else -> 1.0f
        }

        val cpuScale = when (pc.cpuTier) {
            CpuTier.BUDGET -> 0.88f
            CpuTier.MID -> 1.0f
            CpuTier.HIGH -> 1.12f
        }

        val baseStock = (tierBaseFps * resScale * cpuScale).roundToInt().coerceIn(28, 200)
        val balancedFps = (baseStock * 1.26f).roundToInt().coerceIn(36, 240)
        val maxFps = (baseStock * 1.56f).roundToInt().coerceIn(46, 260)

        val activeFps = if (pc.presetMode == PresetMode.BALANCED) balancedFps else maxFps
        val deltaPct = (((activeFps - baseStock).toFloat() / baseStock.toFloat()) * 100f)
            .roundToInt()
            .coerceAtLeast(10)

        val headroom = when {
            activeFps >= (pc.targetFps * 1.18f) -> "APEX HEADROOM"
            activeFps >= pc.targetFps -> "TARGET LOCKED"
            else -> "TUNE ADVISED"
        }

        val progress = (activeFps / 200f).coerceIn(0.18f, 1.0f)

        return CockpitTelemetry(
            baseStockFps = baseStock,
            projectedBalancedFps = balancedFps,
            projectedMaxFps = maxFps,
            activeProjectedFps = activeFps,
            boostPercentDelta = deltaPct,
            headroomStatus = headroom,
            gaugeProgress = progress
        )
    }
}
