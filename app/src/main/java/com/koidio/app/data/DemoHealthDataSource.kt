package com.koidio.app.data

import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.HealthMetricType
import java.time.LocalDate
import kotlin.math.sin

/**
 * Generates realistic 30-day historical health records and supports live overrides
 * so users can explore all fish behaviors (sleeping, swimming, thriving, dead, and
 * multi-week growth) even before connecting Health Connect.
 */
class DemoHealthDataSource {

    private val liveOverrides = mutableMapOf<HealthMetricType, Double>(
        // Showcase all 4 states immediately in Demo Mode:
        HealthMetricType.HYDRATION to 12.0,        // < 20 oz wake point -> SLEEPING at bottom
        HealthMetricType.STEPS to 10450.0,         // >= 8,000 thrive -> THRIVING & glowing
        HealthMetricType.CALORIES to 2680.0,       // >= 2,500 overdo -> DEAD (upside-down, red X eyes)
        HealthMetricType.ACTIVE_CALORIES to 290.0, // SWIMMING normally
        HealthMetricType.SLEEP to 7.6,             // >= 7.0 thrive -> THRIVING & glowing
        HealthMetricType.EXERCISE to 22.0,         // SWIMMING normally
        HealthMetricType.HEART_RATE to 64.0        // THRIVING
    )

    fun setLiveOverride(metric: HealthMetricType, value: Double) {
        liveOverrides[metric] = value.coerceAtLeast(0.0)
    }

    fun getLiveOverrides(): Map<HealthMetricType, Double> = liveOverrides.toMap()

    fun generateHistory(daysBack: Int = 30, today: LocalDate = LocalDate.now()): List<DailyMetricsRecord> {
        val result = mutableListOf<DailyMetricsRecord>()
        for (offset in daysBack downTo 0) {
            val date = today.minusDays(offset.toLong())
            if (offset == 0) {
                result.add(DailyMetricsRecord(date = date, values = liveOverrides.toMap()))
            } else {
                result.add(generatePastDay(date, offset))
            }
        }
        return result
    }

    private fun generatePastDay(date: LocalDate, daysAgo: Int): DailyMetricsRecord {
        val wave = sin(daysAgo * 0.7)
        val wave2 = sin(daysAgo * 1.3 + 1.0)
        // Create mostly healthy days with an occasional tough day for realistic history
        val isToughDay = (daysAgo == 9 || daysAgo == 19)

        val hydration = if (isToughDay) 32.0 else (96.0 + wave * 24.0).coerceIn(55.0, 130.0)
        val steps = if (isToughDay) 2400.0 else (8800.0 + wave2 * 2600.0).coerceIn(4500.0, 14500.0)
        val calories = if (daysAgo == 14) 2720.0 else (1880.0 + wave * 280.0).coerceIn(1450.0, 2320.0)
        val activeCal = if (isToughDay) 120.0 else (420.0 + wave2 * 130.0).coerceIn(220.0, 650.0)
        val sleep = if (isToughDay) 5.2 else (7.3 + wave * 0.9).coerceIn(5.8, 8.8)
        val exercise = if (isToughDay) 8.0 else (34.0 + wave2 * 16.0).coerceIn(15.0, 60.0)
        val heartRate = (66.0 + wave * 8.0).coerceIn(54.0, 82.0)

        return DailyMetricsRecord(
            date = date,
            values = mapOf(
                HealthMetricType.HYDRATION to hydration,
                HealthMetricType.STEPS to steps,
                HealthMetricType.CALORIES to calories,
                HealthMetricType.ACTIVE_CALORIES to activeCal,
                HealthMetricType.SLEEP to sleep,
                HealthMetricType.EXERCISE to exercise,
                HealthMetricType.HEART_RATE to heartRate
            )
        )
    }
}
