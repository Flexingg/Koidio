package com.koidio.app.engine

import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.FishStreakStats
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiMaturityStage
import com.koidio.app.model.PondHarmonyStats
import com.koidio.app.model.PondSettings
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Calculates per-fish streaks, growth/maturity stages, and overall pond ecosystem harmony
 * to reward long-term healthy habits.
 */
object StreakGrowthEngine {

    fun computeFishStreaks(
        history: List<DailyMetricsRecord>,
        settings: PondSettings,
        referenceDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now()
    ): Map<HealthMetricType, FishStreakStats> {
        val sorted = history
            .filter { !it.date.isAfter(referenceDate) }
            .sortedBy { it.date }

        return HealthMetricType.entries.associateWith { metric ->
            val config = settings.configFor(metric)
            val unitOverride = if (metric == HealthMetricType.HYDRATION) settings.hydrationUnit.label else null

            var currentAlive = 0
            var currentThrive = 0
            var bestAlive = 0
            var totalThriving = 0

            for (record in sorted) {
                val value = record.values[metric] ?: 0.0
                val eval = FishVitalityEngine.evaluate(
                    config = config,
                    value = value,
                    recordDate = record.date,
                    now = now,
                    unitOverride = unitOverride
                )

                val isToday = record.date == now.toLocalDate()
                when (eval.state) {
                    FishVitalState.THRIVING -> {
                        currentAlive++
                        currentThrive++
                        totalThriving++
                        if (currentAlive > bestAlive) bestAlive = currentAlive
                    }
                    FishVitalState.SWIMMING -> {
                        currentAlive++
                        if (!isToday) currentThrive = 0
                        if (currentAlive > bestAlive) bestAlive = currentAlive
                    }
                    FishVitalState.SLEEPING -> {
                        // On the current live day, sleeping hasn't broken a streak yet
                        if (!isToday) {
                            currentAlive = 0
                            currentThrive = 0
                        }
                    }
                    FishVitalState.DEAD -> {
                        currentAlive = 0
                        currentThrive = 0
                    }
                }
            }

            FishStreakStats(
                currentAliveStreak = currentAlive,
                currentThriveStreak = currentThrive,
                bestAliveStreak = bestAlive,
                totalThrivingDays = totalThriving,
                maturityStage = KoiMaturityStage.forStreak(currentAlive, totalThriving)
            )
        }
    }

    fun computePondHarmony(
        history: List<DailyMetricsRecord>,
        settings: PondSettings,
        referenceDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now()
    ): PondHarmonyStats {
        val enabledConfigs = settings.enabledConfigs()
        if (enabledConfigs.isEmpty()) return PondHarmonyStats()

        val sorted = history
            .filter { !it.date.isAfter(referenceDate) }
            .sortedBy { it.date }

        var harmonyStreak = 0
        var totalHealthyDays = 0

        for (record in sorted) {
            val isToday = record.date == now.toLocalDate()
            val states = enabledConfigs.map { config ->
                val unitOverride = if (config.metric == HealthMetricType.HYDRATION) settings.hydrationUnit.label else null
                FishVitalityEngine.evaluate(
                    config = config,
                    value = record.values[config.metric] ?: 0.0,
                    recordDate = record.date,
                    now = now,
                    unitOverride = unitOverride
                ).state
            }

            val anyDead = states.any { it == FishVitalState.DEAD }
            val thrivingCount = states.count { it == FishVitalState.THRIVING }
            val awakeCount = states.count { it == FishVitalState.SWIMMING || it == FishVitalState.THRIVING }

            if (!anyDead && (awakeCount >= (enabledConfigs.size + 1) / 2 || (isToday && !anyDead))) {
                if (!isToday || thrivingCount > 0) {
                    harmonyStreak++
                    totalHealthyDays++
                }
            } else if (!isToday) {
                harmonyStreak = 0
            }
        }

        val pondLevel = 1 + (totalHealthyDays / 5) + (harmonyStreak / 7)
        val lilyPadCount = (3 + pondLevel).coerceAtMost(10)
        val lotusBloomCount = (1 + (harmonyStreak / 3)).coerceAtMost(6)
        val clarity = (0.65f + (harmonyStreak * 0.025f)).coerceIn(0.65f, 1.0f)

        return PondHarmonyStats(
            pondLevel = pondLevel,
            harmonyStreakDays = harmonyStreak,
            totalHealthyDays = totalHealthyDays,
            lilyPadCount = lilyPadCount,
            lotusBloomCount = lotusBloomCount,
            waterClarity = clarity
        )
    }
}
