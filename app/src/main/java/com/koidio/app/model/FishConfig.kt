package com.koidio.app.model

import kotlinx.serialization.Serializable

/**
 * Defines how a metric accumulates Surplus or Debt across days:
 * - AT_LEAST: Falling below [debtThreshold] builds debt you must make up (e.g. Sleep, Water, Protein, Steps, Bulking Calories).
 * - AT_MOST: Going over [surplusThreshold] builds surplus you must work down (e.g. Cutting Calories).
 * - TARGET_RANGE: Tracks BOTH debt under [debtThreshold] and surplus over [surplusThreshold] (e.g. Maintenance Calories).
 */
@Serializable
enum class GoalDirection(val label: String, val shortHint: String) {
    AT_LEAST("Build Up (Debt)", "Under target builds debt to make up"),
    AT_MOST("Stay Under (Surplus)", "Over target builds surplus to work down"),
    TARGET_RANGE("Balanced Range", "Tracks both under-debt and over-surplus")
}

@Serializable
data class LedgerRules(
    val direction: GoalDirection = GoalDirection.AT_LEAST,
    /** Completed day below this accumulates debt (when AT_LEAST or TARGET_RANGE). */
    val debtThreshold: Double = 0.0,
    /** Completed day above this accumulates surplus (when AT_MOST or TARGET_RANGE). */
    val surplusThreshold: Double = 0.0,
    /** Total accumulated debt that kills the fish (0 = disabled). */
    val maxDebtBeforeDeath: Double = 0.0,
    /** Total accumulated surplus that kills the fish (0 = disabled). */
    val maxSurplusBeforeDeath: Double = 0.0,
    /** Single-day overdo ceiling that immediately kills the fish (0 = disabled). */
    val dailyOverKill: Double = 0.0,
    /** Single-day minimum floor that kills the fish after [deadlineHour]:[deadlineMinute] (0 = disabled). */
    val dailyUnderKill: Double = 0.0,
    val deadlineHour: Int = 21,
    val deadlineMinute: Int = 0
) {
    fun formatDeadline(): String {
        val amPm = if (deadlineHour < 12) "AM" else "PM"
        val hour12 = when {
            deadlineHour == 0 -> 12
            deadlineHour > 12 -> deadlineHour - 12
            else -> deadlineHour
        }
        return String.format("%d:%02d %s", hour12, deadlineMinute, amPm)
    }
}

@Serializable
enum class KoiPattern(val label: String) {
    SOLID("Solid"),
    SPOTTED("Speckled"),
    KOHAKU("Kohaku"),
    CALICO("Calico"),
    TANCHO("Tancho"),
    VEIL("Flowing Veil")
}

@Serializable
data class FishConfig(
    val metric: HealthMetricType,
    val enabled: Boolean = true,
    val fishName: String = metric.defaultFishName,
    val primaryColorArgb: Long,
    val accentColorArgb: Long,
    val pattern: KoiPattern = KoiPattern.SPOTTED,
    /** Below this wake point today, the fish sleeps quietly. */
    val sleepThreshold: Double,
    /** Reaching this point (or staying within healthy range for AT_MOST) makes the fish thrive & glow. */
    val thriveThreshold: Double,
    /** Target daily goal used for progress and paying down debt/surplus. */
    val goalTarget: Double,
    /** Configurable surplus/debt markers and lethal over/under ranges. */
    val ledgerRules: LedgerRules = LedgerRules()
)

data class KoiColorPreset(
    val name: String,
    val primaryArgb: Long,
    val accentArgb: Long
)

object KoiColorPresets {
    // Harmonious, crisp pastel-vibrant palette inspired by the minimalist dark pixel pond
    val palette: List<KoiColorPreset> = listOf(
        KoiColorPreset("Moon Lavender", 0xFFC5A3F7, 0xFF6B5D8C),
        KoiColorPreset("Terracotta Koi", 0xFFBC7457, 0xFF56C2C4),
        KoiColorPreset("Sakura Rose", 0xFFD96977, 0xFFF7D6DC),
        KoiColorPreset("Moss Sage", 0xFF83AD54, 0xFFD9ED92),
        KoiColorPreset("Pond Sky", 0xFF609BE8, 0xFF5CE1E6),
        KoiColorPreset("Honey Gold", 0xFFE8B954, 0xFFFFF3C4),
        KoiColorPreset("Coral Tangerine", 0xFFE87A56, 0xFFFFE4D6),
        KoiColorPreset("Mint Jade", 0xFF54B89B, 0xFFD8F7EC),
        KoiColorPreset("Pearl Mist", 0xFFD3DCE3, 0xFFE05D6F),
        KoiColorPreset("Orchid Plum", 0xFFD47AD4, 0xFFFFE5FA)
    )

    fun defaultConfigs(): Map<HealthMetricType, FishConfig> = mapOf(
        HealthMetricType.SLEEP to FishConfig(
            metric = HealthMetricType.SLEEP,
            enabled = true,
            fishName = "Yume",
            primaryColorArgb = 0xFFC5A3F7,
            accentColorArgb = 0xFF6B5D8C,
            pattern = KoiPattern.SPOTTED,
            sleepThreshold = 1.0,
            thriveThreshold = 7.0,
            goalTarget = 7.5,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 6.0,        // Under 6h accumulates sleep debt
                maxDebtBeforeDeath = 5.0,   // 5h total unrecovered sleep debt kills fish
                dailyOverKill = 13.0,       // Over 13h extreme oversleep
                dailyUnderKill = 3.0,       // Under 3h in a day kills fish
                deadlineHour = 13,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.CALORIES to FishConfig(
            metric = HealthMetricType.CALORIES,
            enabled = true,
            fishName = "Hi",
            primaryColorArgb = 0xFFBC7457,
            accentColorArgb = 0xFF56C2C4,
            pattern = KoiPattern.SPOTTED,
            sleepThreshold = 250.0,
            thriveThreshold = 1800.0,
            goalTarget = 2000.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_MOST, // Default: Cutting (over goal = surplus to work down)
                debtThreshold = 1400.0,
                surplusThreshold = 2000.0,
                maxDebtBeforeDeath = 2000.0,
                maxSurplusBeforeDeath = 1500.0, // Accumulating +1500 kcal surplus kills fish
                dailyOverKill = 3200.0,         // Extreme single-day overdo
                dailyUnderKill = 0.0,
                deadlineHour = 22,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.PROTEIN to FishConfig(
            metric = HealthMetricType.PROTEIN,
            enabled = true,
            fishName = "Kinu",
            primaryColorArgb = 0xFFD96977,
            accentColorArgb = 0xFFF7D6DC,
            pattern = KoiPattern.KOHAKU,
            sleepThreshold = 15.0,
            thriveThreshold = 100.0,
            goalTarget = 120.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 80.0,          // Under 80g builds protein debt
                maxDebtBeforeDeath = 160.0,    // 160g accumulated protein debt kills fish
                dailyOverKill = 320.0,
                dailyUnderKill = 25.0,
                deadlineHour = 21,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.STEPS to FishConfig(
            metric = HealthMetricType.STEPS,
            enabled = true,
            fishName = "Kaze",
            primaryColorArgb = 0xFF83AD54,
            accentColorArgb = 0xFFD9ED92,
            pattern = KoiPattern.VEIL,
            sleepThreshold = 500.0,
            thriveThreshold = 8000.0,
            goalTarget = 10000.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 5000.0,        // Under 5,000 steps builds step debt
                maxDebtBeforeDeath = 15000.0,  // 15,000 unrecovered step debt kills fish
                dailyOverKill = 0.0,
                dailyUnderKill = 2000.0,       // Under 2,000 steps past 7:00 PM kills fish
                deadlineHour = 19,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.HYDRATION to FishConfig(
            metric = HealthMetricType.HYDRATION,
            enabled = true,
            fishName = "Mizu",
            primaryColorArgb = 0xFF609BE8,
            accentColorArgb = 0xFF5CE1E6,
            pattern = KoiPattern.SPOTTED,
            sleepThreshold = 0.5,              // Below 0.5L sleeps
            thriveThreshold = 2.4,             // 2.4L thrives
            goalTarget = 2.8,                  // 2.8L daily goal
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 1.6,           // Under 1.6L builds hydration debt
                maxDebtBeforeDeath = 3.5,      // 3.5L accumulated dehydration kills fish
                dailyOverKill = 7.0,
                dailyUnderKill = 0.6,
                deadlineHour = 20,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.ACTIVE_CALORIES to FishConfig(
            metric = HealthMetricType.ACTIVE_CALORIES,
            enabled = false,
            fishName = "Kaen",
            primaryColorArgb = 0xFFE8B954,
            accentColorArgb = 0xFFFFF3C4,
            pattern = KoiPattern.SOLID,
            sleepThreshold = 50.0,
            thriveThreshold = 400.0,
            goalTarget = 500.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 250.0,
                maxDebtBeforeDeath = 900.0,
                dailyOverKill = 0.0,
                dailyUnderKill = 0.0,
                deadlineHour = 20,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.EXERCISE to FishConfig(
            metric = HealthMetricType.EXERCISE,
            enabled = false,
            fishName = "Ryu",
            primaryColorArgb = 0xFF54B89B,
            accentColorArgb = 0xFFD8F7EC,
            pattern = KoiPattern.KOHAKU,
            sleepThreshold = 5.0,
            thriveThreshold = 30.0,
            goalTarget = 45.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 15.0,
                maxDebtBeforeDeath = 60.0,
                dailyOverKill = 0.0,
                dailyUnderKill = 0.0,
                deadlineHour = 21,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.HEART_RATE to FishConfig(
            metric = HealthMetricType.HEART_RATE,
            enabled = false,
            fishName = "Shin",
            primaryColorArgb = 0xFFD47AD4,
            accentColorArgb = 0xFFFFE5FA,
            pattern = KoiPattern.TANCHO,
            sleepThreshold = 35.0,
            thriveThreshold = 55.0,
            goalTarget = 68.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.TARGET_RANGE,
                debtThreshold = 45.0,
                surplusThreshold = 90.0,
                maxDebtBeforeDeath = 40.0,
                maxSurplusBeforeDeath = 60.0,
                dailyOverKill = 125.0,
                dailyUnderKill = 0.0,
                deadlineHour = 22,
                deadlineMinute = 0
            )
        )
    )
}
