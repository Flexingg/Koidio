package com.koidio.app.model

import java.time.LocalDate

enum class FishVitalState(val label: String, val badgeText: String) {
    SLEEPING("Sleeping", "zzz"),
    SWIMMING("Awake", "alive"),
    THRIVING("Thriving", "★"),
    DEAD("Dead", "×_×")
}

/**
 * Lifecycle state computed from each fish's birth date forward.
 * - Positive [accumulatedBalance] = Surplus to work down (e.g. +350 kcal cutting surplus)
 * - Negative [accumulatedBalance] = Debt to make up (e.g. -1.5h sleep debt)
 * - Every completed day ending in [FishVitalState.THRIVING] makes the fish slightly bigger ([sizeScale]).
 * - After 24h dead, the fish is automatically moved to the Fish Graveyard so the pond stays clean.
 */
data class FishLifecycleStats(
    val bornDate: LocalDate = LocalDate.now(),
    val daysAlive: Int = 1,
    val thrivingDaysEnded: Int = 0,
    val bestLifeDays: Int = 1,
    val sizeScale: Float = 1.0f,
    val accumulatedBalance: Double = 0.0,
    val balanceSummary: String = "Balanced",
    /** 0f = safe, 1f = reached lethal debt or surplus limit. */
    val lethalMeterProgress: Float = 0f,
    val diedOnDate: LocalDate? = null,
    val deathReason: String? = null,
    val deadSinceEpochMillis: Long? = null,
    val hoursUntilGraveyard: Double? = null
)

data class FishSnapshot(
    val config: FishConfig,
    val currentValue: Double,
    val vitalState: FishVitalState,
    val statusReason: String,
    val progressToGoal: Float,
    val lifecycle: FishLifecycleStats
)

data class DailyMetricsRecord(
    val date: LocalDate,
    val values: Map<HealthMetricType, Double>
)

data class PondHarmonyStats(
    val pondAgeDays: Int = 1,
    val aliveFishCount: Int = 0,
    val thrivingFishCount: Int = 0,
    val totalThrivingDaysEnded: Int = 0,
    val lilyPadCount: Int = 1
)

data class PondSnapshot(
    val date: LocalDate,
    val pondStartDate: LocalDate,
    val isLiveToday: Boolean,
    val fish: List<FishSnapshot>,
    val awaitingHatchConfigs: List<FishConfig>,
    val harmonyStats: PondHarmonyStats,
    val lastUpdatedEpochMillis: Long
)
