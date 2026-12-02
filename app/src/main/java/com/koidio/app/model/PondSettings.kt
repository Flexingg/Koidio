package com.koidio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class PondTheme(
    val displayName: String,
    val subtitle: String,
    val deepWaterArgb: Long,
    val midWaterArgb: Long,
    val surfaceGlowArgb: Long,
    val lilyPadArgb: Long,
    val lotusPetalArgb: Long,
    val pebbleArgb: Long,
    val unlockLevel: Int = 1
) {
    ZEN_GARDEN(
        displayName = "Zen Garden",
        subtitle = "Tranquil teal pond with mossy pebbles",
        deepWaterArgb = 0xFF072A34,
        midWaterArgb = 0xFF0E4A5A,
        surfaceGlowArgb = 0xFF237A8A,
        lilyPadArgb = 0xFF2E7D32,
        lotusPetalArgb = 0xFFF8BBD0,
        pebbleArgb = 0xFF1A3A44,
        unlockLevel = 1
    ),
    SAKURA_SPRING(
        displayName = "Sakura Spring",
        subtitle = "Soft cerulean water with drifting cherry petals",
        deepWaterArgb = 0xFF16324F,
        midWaterArgb = 0xFF23527A,
        surfaceGlowArgb = 0xFF4A8BB8,
        lilyPadArgb = 0xFF43A047,
        lotusPetalArgb = 0xFFFFCDD2,
        pebbleArgb = 0xFF2B4A66,
        unlockLevel = 1
    ),
    TWILIGHT_LANTERN(
        displayName = "Twilight Lantern",
        subtitle = "Warm indigo dusk reflecting amber lanterns",
        deepWaterArgb = 0xFF12102B,
        midWaterArgb = 0xFF241E4E,
        surfaceGlowArgb = 0xFF4A3B7A,
        lilyPadArgb = 0xFF1B5E4B,
        lotusPetalArgb = 0xFFFFCC80,
        pebbleArgb = 0xFF272245,
        unlockLevel = 1
    ),
    MIDNIGHT_BIOLUME(
        displayName = "Midnight Biolume",
        subtitle = "Deep obsidian water where thriving koi radiate",
        deepWaterArgb = 0xFF050B14,
        midWaterArgb = 0xFF0B1C2E,
        surfaceGlowArgb = 0xFF153A57,
        lilyPadArgb = 0xFF0D4F4F,
        lotusPetalArgb = 0xFF80DEEA,
        pebbleArgb = 0xFF112233,
        unlockLevel = 1
    ),
    JADE_BAMBOO(
        displayName = "Jade Bamboo",
        subtitle = "Emerald mountain spring surrounded by bamboo",
        deepWaterArgb = 0xFF072920,
        midWaterArgb = 0xFF0F4C3A,
        surfaceGlowArgb = 0xFF1E7A5F,
        lilyPadArgb = 0xFF388E3C,
        lotusPetalArgb = 0xFFFFF59D,
        pebbleArgb = 0xFF163D32,
        unlockLevel = 1
    )
}

@Serializable
enum class HydrationUnit(val label: String, val litersPerUnit: Double) {
    FL_OZ("fl oz", 0.0295735),
    ML("mL", 0.001)
}

@Serializable
data class PondSettings(
    val fishConfigs: Map<HealthMetricType, FishConfig> = KoiColorPresets.defaultConfigs(),
    val pondTheme: PondTheme = PondTheme.ZEN_GARDEN,
    val showFishLabels: Boolean = true,
    val showLilyPads: Boolean = true,
    val showFloatingPetals: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val liveRefreshSeconds: Int = 30,
    val hydrationUnit: HydrationUnit = HydrationUnit.FL_OZ,
    val useDemoMode: Boolean = true
) {
    fun configFor(metric: HealthMetricType): FishConfig =
        fishConfigs[metric] ?: KoiColorPresets.defaultConfigs().getValue(metric)

    fun enabledConfigs(): List<FishConfig> =
        HealthMetricType.entries.map { configFor(it) }.filter { it.enabled }
}
