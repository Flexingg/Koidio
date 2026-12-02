package com.koidio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class HealthMetricType(
    val displayName: String,
    val defaultFishName: String,
    val defaultUnit: String,
    val description: String,
    val maxSliderBound: Double,
    val stepIncrement: Double
) {
    HYDRATION(
        displayName = "Hydration",
        defaultFishName = "Mizu",
        defaultUnit = "fl oz",
        description = "Daily water intake logged in Health Connect",
        maxSliderBound = 160.0,
        stepIncrement = 4.0
    ),
    STEPS(
        displayName = "Steps",
        defaultFishName = "Kaze",
        defaultUnit = "steps",
        description = "Total daily step count",
        maxSliderBound = 20000.0,
        stepIncrement = 500.0
    ),
    CALORIES(
        displayName = "Calories Consumed",
        defaultFishName = "Hi",
        defaultUnit = "kcal",
        description = "Dietary energy intake from nutrition logs",
        maxSliderBound = 4000.0,
        stepIncrement = 100.0
    ),
    ACTIVE_CALORIES(
        displayName = "Active Burn",
        defaultFishName = "Kaen",
        defaultUnit = "kcal",
        description = "Active calories burned through movement",
        maxSliderBound = 1200.0,
        stepIncrement = 25.0
    ),
    SLEEP(
        displayName = "Sleep",
        defaultFishName = "Yume",
        defaultUnit = "hrs",
        description = "Total sleep duration for the day",
        maxSliderBound = 12.0,
        stepIncrement = 0.5
    ),
    EXERCISE(
        displayName = "Exercise",
        defaultFishName = "Ryu",
        defaultUnit = "min",
        description = "Active exercise session minutes",
        maxSliderBound = 120.0,
        stepIncrement = 5.0
    ),
    HEART_RATE(
        displayName = "Avg Heart Rate",
        defaultFishName = "Shin",
        defaultUnit = "bpm",
        description = "Daily average heart rate from Health Connect",
        maxSliderBound = 160.0,
        stepIncrement = 5.0
    );

    fun formatValue(value: Double, customUnit: String? = null): String {
        val unit = customUnit ?: defaultUnit
        return when (this) {
            SLEEP -> String.format("%.1f %s", value, unit)
            STEPS, CALORIES, ACTIVE_CALORIES, EXERCISE, HEART_RATE ->
                String.format("%,.0f %s", value, unit)
            HYDRATION ->
                if (value % 1.0 == 0.0) String.format("%.0f %s", value, unit)
                else String.format("%.1f %s", value, unit)
        }
    }
}
