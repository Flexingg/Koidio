package com.koidio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class DieRuleMode(val label: String, val subtitle: String) {
    NONE("Disabled", "This fish never dies"),
    OVER_THRESHOLD("Overdo Ceiling", "Dies when value exceeds a maximum (e.g. calories)"),
    UNDER_BY_TIME("Under by Deadline", "Dies if below threshold after a set time of day"),
    BOTH("Ceiling + Deadline", "Dies if over maximum OR below minimum after deadline")
}

@Serializable
data class DieRule(
    val mode: DieRuleMode = DieRuleMode.NONE,
    val overThreshold: Double = 0.0,
    val underThreshold: Double = 0.0,
    val deadlineHour: Int = 15, // 24-hour format (e.g. 15 = 3:00 PM)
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
    SOLID("Solid Ogon"),
    KOHAKU("Kohaku Spots"),
    CALICO("Sanke Calico"),
    TANCHO("Tancho Crown"),
    METALLIC("Metallic Shimmer"),
    BUTTERFLY("Butterfly Veil")
}

@Serializable
data class FishConfig(
    val metric: HealthMetricType,
    val enabled: Boolean = true,
    val fishName: String = metric.defaultFishName,
    val primaryColorArgb: Long,
    val accentColorArgb: Long,
    val pattern: KoiPattern = KoiPattern.KOHAKU,
    /** Anything below this wake point causes the fish to sleep at the bottom of the pond. */
    val sleepThreshold: Double,
    /** Reaching or exceeding this point makes the fish thrive (glow, sparkle, lively). */
    val thriveThreshold: Double,
    /** The user's ultimate daily goal for progress tracking. */
    val goalTarget: Double,
    /** Configurable death rule (overdo ceiling and/or under-by-time deadline). */
    val dieRule: DieRule
)

data class KoiColorPreset(
    val name: String,
    val primaryArgb: Long,
    val accentArgb: Long
)

object KoiColorPresets {
    val palette: List<KoiColorPreset> = listOf(
        KoiColorPreset("Vermilion Kohaku", 0xFFFF5A36, 0xFFFFF8F0),
        KoiColorPreset("Azure Aqua", 0xFF29B6F6, 0xFFE1F5FE),
        KoiColorPreset("Imperial Gold", 0xFFFFCA28, 0xFFFFF3C4),
        KoiColorPreset("Sakura Blossom", 0xFFF48FB1, 0xFFFFF0F5),
        KoiColorPreset("Jade Lotus", 0xFF26A69A, 0xFFE0F2F1),
        KoiColorPreset("Amethyst Dream", 0xFFAB47BC, 0xFFF3E5F5),
        KoiColorPreset("Crimson Showa", 0xFFE53935, 0xFF212121),
        KoiColorPreset("Tangerine Ogon", 0xFFFF9100, 0xFFFFE0B2),
        KoiColorPreset("Pearl Platinum", 0xFFCFD8DC, 0xFFFFFFFF),
        KoiColorPreset("Indigo Asagi", 0xFF5C6BC0, 0xFFFF7043)
    )

    fun defaultConfigs(): Map<HealthMetricType, FishConfig> = mapOf(
        HealthMetricType.HYDRATION to FishConfig(
            metric = HealthMetricType.HYDRATION,
            enabled = true,
            fishName = "Mizu",
            primaryColorArgb = 0xFF29B6F6,
            accentColorArgb = 0xFFE1F5FE,
            pattern = KoiPattern.KOHAKU,
            sleepThreshold = 20.0,    // Below 20 oz -> sleeping at bottom
            thriveThreshold = 100.0,  // At/above 100 oz -> thriving & glowing
            goalTarget = 120.0,       // Ultimate goal 120 oz
            dieRule = DieRule(
                mode = DieRuleMode.UNDER_BY_TIME,
                underThreshold = 40.0,
                deadlineHour = 17,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.STEPS to FishConfig(
            metric = HealthMetricType.STEPS,
            enabled = true,
            fishName = "Kaze",
            primaryColorArgb = 0xFFFF5A36,
            accentColorArgb = 0xFFFFF8F0,
            pattern = KoiPattern.CALICO,
            sleepThreshold = 500.0,
            thriveThreshold = 8000.0,
            goalTarget = 10000.0,
            dieRule = DieRule(
                mode = DieRuleMode.UNDER_BY_TIME,
                underThreshold = 3000.0, // Under 3,000 steps by 3:00 PM -> dead
                deadlineHour = 15,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.CALORIES to FishConfig(
            metric = HealthMetricType.CALORIES,
            enabled = true,
            fishName = "Hi",
            primaryColorArgb = 0xFFFFCA28,
            accentColorArgb = 0xFFFFF3C4,
            pattern = KoiPattern.TANCHO,
            sleepThreshold = 250.0,
            thriveThreshold = 1500.0,
            goalTarget = 2000.0,
            dieRule = DieRule(
                mode = DieRuleMode.OVER_THRESHOLD,
                overThreshold = 2500.0 // Overdo ceiling
            )
        ),
        HealthMetricType.ACTIVE_CALORIES to FishConfig(
            metric = HealthMetricType.ACTIVE_CALORIES,
            enabled = true,
            fishName = "Kaen",
            primaryColorArgb = 0xFFFF9100,
            accentColorArgb = 0xFFFFE0B2,
            pattern = KoiPattern.METALLIC,
            sleepThreshold = 50.0,
            thriveThreshold = 400.0,
            goalTarget = 500.0,
            dieRule = DieRule(
                mode = DieRuleMode.UNDER_BY_TIME,
                underThreshold = 150.0,
                deadlineHour = 18,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.SLEEP to FishConfig(
            metric = HealthMetricType.SLEEP,
            enabled = true,
            fishName = "Yume",
            primaryColorArgb = 0xFFAB47BC,
            accentColorArgb = 0xFFF3E5F5,
            pattern = KoiPattern.BUTTERFLY,
            sleepThreshold = 1.0,
            thriveThreshold = 7.0,
            goalTarget = 8.0,
            dieRule = DieRule(
                mode = DieRuleMode.UNDER_BY_TIME,
                underThreshold = 4.5,
                deadlineHour = 12,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.EXERCISE to FishConfig(
            metric = HealthMetricType.EXERCISE,
            enabled = true,
            fishName = "Ryu",
            primaryColorArgb = 0xFF26A69A,
            accentColorArgb = 0xFFE0F2F1,
            pattern = KoiPattern.KOHAKU,
            sleepThreshold = 5.0,
            thriveThreshold = 30.0,
            goalTarget = 45.0,
            dieRule = DieRule(
                mode = DieRuleMode.UNDER_BY_TIME,
                underThreshold = 10.0,
                deadlineHour = 19,
                deadlineMinute = 0
            )
        ),
        HealthMetricType.HEART_RATE to FishConfig(
            metric = HealthMetricType.HEART_RATE,
            enabled = false,
            fishName = "Shin",
            primaryColorArgb = 0xFFF48FB1,
            accentColorArgb = 0xFFFFF0F5,
            pattern = KoiPattern.SOLID,
            sleepThreshold = 35.0,
            thriveThreshold = 55.0,
            goalTarget = 68.0,
            dieRule = DieRule(
                mode = DieRuleMode.OVER_THRESHOLD,
                overThreshold = 115.0
            )
        )
    )
}
