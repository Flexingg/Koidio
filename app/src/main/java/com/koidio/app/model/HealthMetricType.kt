package com.koidio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class HealthMetricType(
    val displayName: String,
    val shortLabel: String,
    val defaultFishName: String,
    val defaultUnit: String,
    val description: String,
    val maxSliderBound: Double,
    val stepIncrement: Double
) {
    SLEEP(
        displayName = "Sleep",
        shortLabel = "sleep",
        defaultFishName = "Yume",
        defaultUnit = "h",
        description = "Daily sleep duration — under threshold accumulates sleep debt",
        maxSliderBound = 12.0,
        stepIncrement = 0.5
    ),
    CALORIES(
        displayName = "Calories",
        shortLabel = "kcal",
        defaultFishName = "Hi",
        defaultUnit = "kcal",
        description = "Dietary intake — configure for cutting (surplus), bulking (debt), or maintenance",
        maxSliderBound = 4000.0,
        stepIncrement = 50.0
    ),
    PROTEIN(
        displayName = "Protein",
        shortLabel = "protein",
        defaultFishName = "Kinu",
        defaultUnit = "g",
        description = "Daily dietary protein from Health Connect nutrition logs",
        maxSliderBound = 250.0,
        stepIncrement = 5.0
    ),
    STEPS(
        displayName = "Steps",
        shortLabel = "steps",
        defaultFishName = "Kaze",
        defaultUnit = "steps",
        description = "Total daily step count",
        maxSliderBound = 20000.0,
        stepIncrement = 250.0
    ),
    HYDRATION(
        displayName = "Water",
        shortLabel = "water",
        defaultFishName = "Mizu",
        defaultUnit = "L",
        description = "Daily water intake logged in Health Connect",
        maxSliderBound = 4.5,
        stepIncrement = 0.1
    ),
    ACTIVE_CALORIES(
        displayName = "Active Burn",
        shortLabel = "burn",
        defaultFishName = "Kaen",
        defaultUnit = "kcal",
        description = "Active calories burned through movement",
        maxSliderBound = 1200.0,
        stepIncrement = 25.0
    ),
    EXERCISE(
        displayName = "Exercise",
        shortLabel = "exercise",
        defaultFishName = "Ryu",
        defaultUnit = "min",
        description = "Active exercise session minutes",
        maxSliderBound = 120.0,
        stepIncrement = 5.0
    ),
    HEART_RATE(
        displayName = "Heart Rate",
        shortLabel = "hr",
        defaultFishName = "Shin",
        defaultUnit = "bpm",
        description = "Daily average heart rate from Health Connect",
        maxSliderBound = 160.0,
        stepIncrement = 5.0
    );

    fun formatValue(value: Double, customUnit: String? = null): String {
        val unit = customUnit ?: defaultUnit
        return when (this) {
            SLEEP -> String.format("%.1f%s", value, unit)
            HYDRATION -> when (unit) {
                "L" -> String.format("%.1f%s", value, unit)
                else -> if (value % 1.0 == 0.0) String.format("%.0f %s", value, unit)
                else String.format("%.1f %s", value, unit)
            }
            PROTEIN -> String.format("%.0f%s", value, unit)
            CALORIES, ACTIVE_CALORIES -> String.format("%.0f %s", value, unit)
            STEPS, EXERCISE, HEART_RATE -> String.format("%.0f %s", value, unit)
        }
    }

    fun formatCompactStrip(value: Double, customUnit: String? = null): String {
        val unit = customUnit ?: defaultUnit
        return when (this) {
            SLEEP -> "sleep ${String.format("%.1fh", value)}"
            CALORIES -> "${String.format("%.0f", value)} kcal"
            PROTEIN -> "protein ${String.format("%.0fg", value)}"
            STEPS -> "${String.format("%.0f", value)} steps"
            HYDRATION -> if (unit == "L") "water ${String.format("%.1fL", value)}" else "water ${String.format("%.0f%s", value, unit)}"
            ACTIVE_CALORIES -> "burn ${String.format("%.0f", value)}"
            EXERCISE -> "move ${String.format("%.0fm", value)}"
            HEART_RATE -> "${String.format("%.0f", value)} bpm"
        }
    }
}
