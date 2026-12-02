package com.koidio.app.model

import java.time.LocalDate

enum class FishVitalState(val label: String, val badgeText: String) {
    SLEEPING("Sleeping", "Zzz"),
    SWIMMING("Swimming", "Awake"),
    THRIVING("Thriving", "Glowing"),
    DEAD("Fainted", "X_X")
}

/**
 * Long-term healthy lifestyle growth stage earned through sustained streaks and thriving days.
 */
enum class KoiMaturityStage(
    val title: String,
    val minStreakDays: Int,
    val sizeMultiplier: Float,
    val description: String
) {
    FRY("Koi Fry", 0, 0.78f, "Just hatched — build a 3-day streak to grow!"),
    JUVENILE("Young Koi", 3, 0.92f, "Growing strong with consistent daily habits"),
    ADULT("Mature Koi", 7, 1.05f, "A healthy, vibrant adult koi"),
    ELDER_KOI("Elder Butterfly Koi", 21, 1.18f, "Majestic flowing fins earned from 3 weeks of care"),
    DRAGON_KOI("Celestial Dragon Koi", 45, 1.30f, "Legendary golden-rimmed koi of lasting harmony");

    companion object {
        fun forStreak(streakDays: Int, totalThrivingDays: Int): KoiMaturityStage {
            val effectiveScore = maxOf(streakDays, totalThrivingDays / 2)
            return entries.lastOrNull { effectiveScore >= it.minStreakDays } ?: FRY
        }
    }
}

data class FishStreakStats(
    val currentAliveStreak: Int = 0,
    val currentThriveStreak: Int = 0,
    val bestAliveStreak: Int = 0,
    val totalThrivingDays: Int = 0,
    val maturityStage: KoiMaturityStage = KoiMaturityStage.FRY
)

data class FishSnapshot(
    val config: FishConfig,
    val currentValue: Double,
    val vitalState: FishVitalState,
    val statusReason: String,
    val progressToGoal: Float,
    val streakStats: FishStreakStats
)

data class DailyMetricsRecord(
    val date: LocalDate,
    val values: Map<HealthMetricType, Double>
)

data class PondHarmonyStats(
    val pondLevel: Int = 1,
    val harmonyStreakDays: Int = 0,
    val totalHealthyDays: Int = 0,
    val lilyPadCount: Int = 3,
    val lotusBloomCount: Int = 1,
    val waterClarity: Float = 0.8f
)

data class PondSnapshot(
    val date: LocalDate,
    val isLiveToday: Boolean,
    val fish: List<FishSnapshot>,
    val harmonyStats: PondHarmonyStats,
    val lastUpdatedEpochMillis: Long
)
