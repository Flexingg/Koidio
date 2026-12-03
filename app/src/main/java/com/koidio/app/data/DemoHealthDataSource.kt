package com.koidio.app.data

import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.HealthMetricType
import java.time.LocalDate

/**
 * Interactive Demo Mode data source.
 * Respects the "fish are born when the user first opens the app" rule:
 * starts strictly on [startDate] (Day 1 by default), with clean initial readings
 * matching the minimalist reference aesthetic (sleep 7.3h ★, 1226 kcal, protein 82g,
 * 6406 steps, water 1.8L) and optional day-by-day simulation.
 */
class DemoHealthDataSource {

    private val recordsByDate = mutableMapOf<LocalDate, MutableMap<HealthMetricType, Double>>()

    private fun defaultTodayValues(): MutableMap<HealthMetricType, Double> = mutableMapOf(
        HealthMetricType.SLEEP to 7.3,
        HealthMetricType.CALORIES to 1226.0,
        HealthMetricType.PROTEIN to 82.0,
        HealthMetricType.STEPS to 6406.0,
        HealthMetricType.HYDRATION to 1.8,
        HealthMetricType.ACTIVE_CALORIES to 310.0,
        HealthMetricType.EXERCISE to 28.0,
        HealthMetricType.HEART_RATE to 64.0
    )

    fun setLiveOverride(date: LocalDate, metric: HealthMetricType, value: Double) {
        val dayMap = recordsByDate.getOrPut(date) { defaultTodayValues() }
        dayMap[metric] = value.coerceAtLeast(0.0)
    }

    fun getRecordsInRange(startDate: LocalDate, endDate: LocalDate): List<DailyMetricsRecord> {
        val safeStart = if (startDate.isAfter(endDate)) endDate else startDate
        val list = mutableListOf<DailyMetricsRecord>()
        var cursor = safeStart
        while (!cursor.isAfter(endDate)) {
            val map = recordsByDate.getOrPut(cursor) { defaultTodayValues() }
            list.add(DailyMetricsRecord(date = cursor, values = map.toMap()))
            cursor = cursor.plusDays(1)
        }
        return list
    }
}
