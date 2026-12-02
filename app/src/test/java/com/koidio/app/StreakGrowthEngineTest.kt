package com.koidio.app

import com.koidio.app.engine.StreakGrowthEngine
import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiMaturityStage
import com.koidio.app.model.PondSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class StreakGrowthEngineTest {

    @Test
    fun tenDayThrivingStreakEvolvesFishToAdultAndRaisesPondLevel() {
        val settings = PondSettings()
        val today = LocalDate.of(2026, 12, 2)
        val now = LocalDateTime.of(2026, 12, 2, 18, 0)

        val history = (9 downTo 0).map { offset ->
            DailyMetricsRecord(
                date = today.minusDays(offset.toLong()),
                values = mapOf(
                    HealthMetricType.HYDRATION to 110.0,
                    HealthMetricType.STEPS to 10500.0,
                    HealthMetricType.CALORIES to 1950.0,
                    HealthMetricType.ACTIVE_CALORIES to 480.0,
                    HealthMetricType.SLEEP to 7.8,
                    HealthMetricType.EXERCISE to 40.0
                )
            )
        }

        val streaks = StreakGrowthEngine.computeFishStreaks(history, settings, today, now)
        val hydrationStats = streaks.getValue(HealthMetricType.HYDRATION)

        assertEquals(10, hydrationStats.currentAliveStreak)
        assertEquals(10, hydrationStats.totalThrivingDays)
        assertEquals(KoiMaturityStage.ADULT, hydrationStats.maturityStage)

        val harmony = StreakGrowthEngine.computePondHarmony(history, settings, today, now)
        assertEquals(10, harmony.harmonyStreakDays)
        assertTrue(harmony.pondLevel >= 3)
        assertTrue(harmony.lotusBloomCount >= 3)
    }

    @Test
    fun deadDayResetsCurrentStreakWhilePreservingBestStreak() {
        val settings = PondSettings()
        val today = LocalDate.of(2026, 12, 2)
        val now = LocalDateTime.of(2026, 12, 2, 18, 0)

        val history = listOf(
            DailyMetricsRecord(today.minusDays(4), mapOf(HealthMetricType.STEPS to 9000.0)),
            DailyMetricsRecord(today.minusDays(3), mapOf(HealthMetricType.STEPS to 9200.0)),
            DailyMetricsRecord(today.minusDays(2), mapOf(HealthMetricType.STEPS to 9500.0)),
            // Dead day: under 3,000 steps
            DailyMetricsRecord(today.minusDays(1), mapOf(HealthMetricType.STEPS to 1200.0)),
            DailyMetricsRecord(today, mapOf(HealthMetricType.STEPS to 8500.0))
        )

        val streaks = StreakGrowthEngine.computeFishStreaks(history, settings, today, now)
        val stepsStats = streaks.getValue(HealthMetricType.STEPS)

        assertEquals(1, stepsStats.currentAliveStreak)
        assertEquals(3, stepsStats.bestAliveStreak)
        assertEquals(4, stepsStats.totalThrivingDays)
    }
}
