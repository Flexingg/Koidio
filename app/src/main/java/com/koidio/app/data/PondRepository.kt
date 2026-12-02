package com.koidio.app.data

import com.koidio.app.engine.FishVitalityEngine
import com.koidio.app.engine.StreakGrowthEngine
import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishStreakStats
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.PondSettings
import com.koidio.app.model.PondSnapshot
import java.time.LocalDate
import java.time.LocalDateTime

class PondRepository(
    val preferencesRepository: PreferencesRepository,
    val healthConnectManager: HealthConnectManager,
    val demoDataSource: DemoHealthDataSource = DemoHealthDataSource()
) {

    suspend fun loadHistory(
        settings: PondSettings,
        daysBack: Int = 30,
        today: LocalDate = LocalDate.now()
    ): List<DailyMetricsRecord> {
        return if (settings.useDemoMode) {
            demoDataSource.generateHistory(daysBack = daysBack, today = today)
        } else {
            val start = today.minusDays(daysBack.toLong())
            healthConnectManager.readHistoricalMetrics(
                startDate = start,
                endDate = today,
                hydrationUnit = settings.hydrationUnit
            )
        }
    }

    fun buildPondSnapshot(
        history: List<DailyMetricsRecord>,
        settings: PondSettings,
        selectedDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now()
    ): PondSnapshot {
        val today = now.toLocalDate()
        val dayRecord = history.find { it.date == selectedDate }
            ?: DailyMetricsRecord(selectedDate, emptyMap())

        val streaksByMetric = StreakGrowthEngine.computeFishStreaks(
            history = history,
            settings = settings,
            referenceDate = selectedDate,
            now = now
        )

        val harmonyStats = StreakGrowthEngine.computePondHarmony(
            history = history,
            settings = settings,
            referenceDate = selectedDate,
            now = now
        )

        val fishSnapshots = settings.enabledConfigs().map { config ->
            val value = dayRecord.values[config.metric] ?: 0.0
            val unitOverride = if (config.metric == HealthMetricType.HYDRATION) {
                settings.hydrationUnit.label
            } else {
                null
            }
            val evaluation = FishVitalityEngine.evaluate(
                config = config,
                value = value,
                recordDate = selectedDate,
                now = now,
                unitOverride = unitOverride
            )
            FishSnapshot(
                config = config,
                currentValue = value,
                vitalState = evaluation.state,
                statusReason = evaluation.reason,
                progressToGoal = evaluation.progressToGoal,
                streakStats = streaksByMetric[config.metric] ?: FishStreakStats()
            )
        }

        return PondSnapshot(
            date = selectedDate,
            isLiveToday = selectedDate == today,
            fish = fishSnapshots,
            harmonyStats = harmonyStats,
            lastUpdatedEpochMillis = System.currentTimeMillis()
        )
    }
}
