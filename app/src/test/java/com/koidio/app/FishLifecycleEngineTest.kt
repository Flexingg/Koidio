package com.koidio.app

import com.koidio.app.engine.FishLifecycleEngine
import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.GoalDirection
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.LedgerRules
import com.koidio.app.model.PondSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FishLifecycleEngineTest {

    @Test
    fun ignoresDaysBeforeFishBirthDate() {
        val born = LocalDate.of(2026, 12, 3)
        val settings = PondSettings(pondStartDateIso = born.toString())
        val sleepConfig = settings.configFor(HealthMetricType.SLEEP)

        // Lethal bad days BEFORE the user ever opened the app must be ignored!
        val history = mapOf(
            born.minusDays(2) to DailyMetricsRecord(born.minusDays(2), mapOf(HealthMetricType.SLEEP to 0.0)),
            born.minusDays(1) to DailyMetricsRecord(born.minusDays(1), mapOf(HealthMetricType.SLEEP to 0.0)),
            born to DailyMetricsRecord(born, mapOf(HealthMetricType.SLEEP to 7.3))
        )

        val snap = FishLifecycleEngine.evaluateFish(
            config = sleepConfig,
            historyByDate = history,
            settings = settings,
            selectedDate = born,
            now = LocalDateTime.of(2026, 12, 3, 14, 0)
        )

        assertEquals(FishVitalState.THRIVING, snap.vitalState)
        assertEquals(1, snap.lifecycle.daysAlive)
        assertEquals(0.0, snap.lifecycle.accumulatedBalance, 0.01)
    }

    @Test
    fun sleepDebtAccumulatesUnder6HoursAndCanBePaidBack() {
        val day1 = LocalDate.of(2026, 12, 1)
        val day2 = LocalDate.of(2026, 12, 2)
        val day3 = LocalDate.of(2026, 12, 3)
        val settings = PondSettings(pondStartDateIso = day1.toString())
        val sleepConfig = settings.configFor(HealthMetricType.SLEEP) // debt < 6.0h, goal 7.5h

        val history = mapOf(
            // Day 1: 4.5h -> 1.5h debt
            day1 to DailyMetricsRecord(day1, mapOf(HealthMetricType.SLEEP to 4.5)),
            // Day 2: 8.5h -> +1.0h above 7.5h goal -> debt reduces to -0.5h (and thrives -> grows!)
            day2 to DailyMetricsRecord(day2, mapOf(HealthMetricType.SLEEP to 8.5)),
            // Day 3 (today): 7.5h -> alive, remaining debt -0.5h
            day3 to DailyMetricsRecord(day3, mapOf(HealthMetricType.SLEEP to 7.5))
        )

        val snap = FishLifecycleEngine.evaluateFish(
            config = sleepConfig,
            historyByDate = history,
            settings = settings,
            selectedDate = day3,
            now = LocalDateTime.of(2026, 12, 3, 12, 0)
        )

        assertEquals(FishVitalState.THRIVING, snap.vitalState)
        assertEquals(-0.5, snap.lifecycle.accumulatedBalance, 0.01)
        assertEquals(3, snap.lifecycle.daysAlive)
        assertEquals(1, snap.lifecycle.thrivingDaysEnded)
        assertTrue("Thriving day should grow koi bigger", snap.lifecycle.sizeScale > 1.0f)
    }

    @Test
    fun cuttingCaloriesSurplusOverLimitKillsFish() {
        val day1 = LocalDate.of(2026, 12, 1)
        val day2 = LocalDate.of(2026, 12, 2)
        val day3 = LocalDate.of(2026, 12, 3)
        val settings = PondSettings(pondStartDateIso = day1.toString())
        val calConfig = settings.configFor(HealthMetricType.CALORIES) // cutting: >2000 builds surplus, kill at +1500

        val history = mapOf(
            day1 to DailyMetricsRecord(day1, mapOf(HealthMetricType.CALORIES to 2800.0)), // +800 surplus
            day2 to DailyMetricsRecord(day2, mapOf(HealthMetricType.CALORIES to 2800.0)), // +1600 -> LETHAL!
            day3 to DailyMetricsRecord(day3, mapOf(HealthMetricType.CALORIES to 1500.0))
        )

        val snap = FishLifecycleEngine.evaluateFish(
            config = calConfig,
            historyByDate = history,
            settings = settings,
            selectedDate = day3,
            now = LocalDateTime.of(2026, 12, 3, 12, 0)
        )

        assertEquals(FishVitalState.DEAD, snap.vitalState)
        assertEquals(day2, snap.lifecycle.diedOnDate)
    }

    @Test
    fun graveyardAutoBurialTriggersAt24Hours() {
        val deathTime = 1_000_000_000L
        assertFalse(FishLifecycleEngine.isReadyForGraveyard(deathTime, deathTime + 23L * 3600_000L))
        assertTrue(FishLifecycleEngine.isReadyForGraveyard(deathTime, deathTime + 24L * 3600_000L))
    }

    @Test
    fun bulkingCaloriesAccumulatesDebtWhenUnderEating() {
        val day1 = LocalDate.of(2026, 12, 2)
        val day2 = LocalDate.of(2026, 12, 3)
        val bulkCfg = KoiColorPresets.defaultConfigs().getValue(HealthMetricType.CALORIES).copy(
            goalTarget = 2800.0,
            thriveThreshold = 2700.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 2500.0,
                maxDebtBeforeDeath = 1500.0
            )
        )
        val settings = PondSettings(pondStartDateIso = day1.toString())
        val history = mapOf(
            day1 to DailyMetricsRecord(day1, mapOf(HealthMetricType.CALORIES to 2100.0)), // -400 debt
            day2 to DailyMetricsRecord(day2, mapOf(HealthMetricType.CALORIES to 2800.0))
        )

        val snap = FishLifecycleEngine.evaluateFish(
            config = bulkCfg,
            historyByDate = history,
            settings = settings,
            selectedDate = day2,
            now = LocalDateTime.of(2026, 12, 3, 18, 0)
        )

        assertEquals(-400.0, snap.lifecycle.accumulatedBalance, 0.01)
        assertEquals(FishVitalState.THRIVING, snap.vitalState)
    }
}
