package com.koidio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class HydrationUnit(val label: String, val litersPerUnit: Double) {
    FL_OZ("fl oz", 0.0295735),
    ML("mL", 0.001)
}

@Serializable
data class PondSettings(
    val fishConfigs: Map<HealthMetricType, FishConfig> = KoiColorPresets.defaultConfigs(),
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
