package com.koidio.app.model

import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class HydrationUnit(val label: String, val litersPerUnit: Double) {
    LITERS("L", 1.0),
    FL_OZ("fl oz", 0.0295735),
    ML("mL", 0.001)
}

@Serializable
data class GraveyardFishEntry(
    val id: String,
    val fishName: String,
    val metric: HealthMetricType,
    val primaryColorArgb: Long,
    val accentColorArgb: Long,
    val bornDateIso: String,
    val diedDateIso: String,
    val buriedAtEpochMillis: Long,
    val daysAlive: Int,
    val thrivingDaysEnded: Int,
    val finalSizeScale: Float,
    val causeOfDeath: String
)

@Serializable
data class PondSettings(
    val fishConfigs: Map<HealthMetricType, FishConfig> = KoiColorPresets.defaultConfigs(),
    /** Date the user first opened Koidio — fish are never evaluated before this date. */
    val pondStartDateIso: String? = null,
    /** Individual birth date per fish (resets to today when hatching a new fish). */
    val fishBornDatesIso: Map<HealthMetricType, String> = emptyMap(),
    /** Timestamp (epoch millis) when a currently dead fish first died (auto-buried into graveyard after 24h). */
    val fishDeadSinceMillis: Map<HealthMetricType, Long> = emptyMap(),
    /** Metrics whose previous fish was buried in the graveyard and is awaiting a fresh hatch (so pond stays uncluttered). */
    val fishInGraveyardAwaitingHatch: Set<HealthMetricType> = emptySet(),
    /** Permanent memorial list of fallen koi moved out of the pond after 24 hours dead. */
    val graveyard: List<GraveyardFishEntry> = emptyList(),
    /** All-time longest life (days alive) recorded for each metric's koi. */
    val bestLifeDays: Map<HealthMetricType, Int> = emptyMap(),
    val showFishLabels: Boolean = true,
    val showLilyPads: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val liveRefreshSeconds: Int = 30,
    val hydrationUnit: HydrationUnit = HydrationUnit.LITERS,
    val useDemoMode: Boolean = true
) {
    fun pondStartDate(today: LocalDate = LocalDate.now()): LocalDate =
        pondStartDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today

    fun bornDateFor(metric: HealthMetricType, today: LocalDate = LocalDate.now()): LocalDate =
        fishBornDatesIso[metric]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: pondStartDate(today)

    fun configFor(metric: HealthMetricType): FishConfig =
        fishConfigs[metric] ?: KoiColorPresets.defaultConfigs().getValue(metric)

    fun enabledConfigs(): List<FishConfig> =
        HealthMetricType.entries.map { configFor(it) }.filter { it.enabled }

    fun activePondConfigs(): List<FishConfig> =
        enabledConfigs().filter { it.metric !in fishInGraveyardAwaitingHatch }
}
