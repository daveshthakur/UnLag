package com.example.data.model

data class GpuInfo(
    val name: String,
    val series: String,
    val defaultVramGb: Int,
    val tier: Int // 1 (entry) to 7 (enthusiast flagship)
)

object GpuDatabase {
    val SERIES_LIST = listOf(
        "GTX 16 Series",
        "RTX 20 Series",
        "RTX 30 Series",
        "RTX 40 Series",
        "RTX 50 Series"
    )

    val ALL_GPUS = listOf(
        // GTX 16 Series
        GpuInfo("GeForce GTX 1650", "GTX 16 Series", 4, 1),
        GpuInfo("GeForce GTX 1650 Super", "GTX 16 Series", 4, 2),
        GpuInfo("GeForce GTX 1660", "GTX 16 Series", 6, 2),
        GpuInfo("GeForce GTX 1660 Super", "GTX 16 Series", 6, 2),
        GpuInfo("GeForce GTX 1660 Ti", "GTX 16 Series", 6, 2),

        // RTX 20 Series
        GpuInfo("GeForce RTX 2060", "RTX 20 Series", 6, 2),
        GpuInfo("GeForce RTX 2060 Super", "RTX 20 Series", 8, 3),
        GpuInfo("GeForce RTX 2070", "RTX 20 Series", 8, 3),
        GpuInfo("GeForce RTX 2070 Super", "RTX 20 Series", 8, 4),
        GpuInfo("GeForce RTX 2080", "RTX 20 Series", 8, 4),
        GpuInfo("GeForce RTX 2080 Super", "RTX 20 Series", 8, 4),
        GpuInfo("GeForce RTX 2080 Ti", "RTX 20 Series", 11, 5),

        // RTX 30 Series
        GpuInfo("GeForce RTX 3050", "RTX 30 Series", 8, 2),
        GpuInfo("GeForce RTX 3060", "RTX 30 Series", 12, 3), // Default
        GpuInfo("GeForce RTX 3060 Ti", "RTX 30 Series", 8, 4),
        GpuInfo("GeForce RTX 3070", "RTX 30 Series", 8, 4),
        GpuInfo("GeForce RTX 3070 Ti", "RTX 30 Series", 8, 5),
        GpuInfo("GeForce RTX 3080", "RTX 30 Series", 10, 5),
        GpuInfo("GeForce RTX 3080 Ti", "RTX 30 Series", 12, 6),
        GpuInfo("GeForce RTX 3090", "RTX 30 Series", 24, 6),
        GpuInfo("GeForce RTX 3090 Ti", "RTX 30 Series", 24, 6),

        // RTX 40 Series
        GpuInfo("GeForce RTX 4060", "RTX 40 Series", 8, 4),
        GpuInfo("GeForce RTX 4060 Ti", "RTX 40 Series", 8, 4),
        GpuInfo("GeForce RTX 4060 Ti 16GB", "RTX 40 Series", 16, 4),
        GpuInfo("GeForce RTX 4070", "RTX 40 Series", 12, 5),
        GpuInfo("GeForce RTX 4070 Super", "RTX 40 Series", 12, 5),
        GpuInfo("GeForce RTX 4070 Ti", "RTX 40 Series", 12, 6),
        GpuInfo("GeForce RTX 4070 Ti Super", "RTX 40 Series", 16, 6),
        GpuInfo("GeForce RTX 4080", "RTX 40 Series", 16, 6),
        GpuInfo("GeForce RTX 4080 Super", "RTX 40 Series", 16, 6),
        GpuInfo("GeForce RTX 4090", "RTX 40 Series", 24, 7),

        // RTX 50 Series
        GpuInfo("GeForce RTX 5070", "RTX 50 Series", 12, 6),
        GpuInfo("GeForce RTX 5070 Ti", "RTX 50 Series", 16, 6),
        GpuInfo("GeForce RTX 5080", "RTX 50 Series", 16, 7),
        GpuInfo("GeForce RTX 5090", "RTX 50 Series", 32, 7)
    )

    fun getGpusForSeries(series: String): List<GpuInfo> =
        ALL_GPUS.filter { it.series == series }

    fun findGpu(name: String): GpuInfo =
        ALL_GPUS.find { it.name.equals(name, ignoreCase = true) }
            ?: ALL_GPUS.first { it.name == "GeForce RTX 3060" }
}
