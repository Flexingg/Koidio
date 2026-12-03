package com.koidio.app

import com.koidio.app.engine.FishVitalityEngine
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.GoalDirection
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.LedgerRules
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FishVitalityEngineTest {

    private val defaults = KoiColorPresets.defaultConfigs()

    @Test
    fun waterBelowWakePointIsSleeping() {
        val water = defaults.getValue(HealthMetricType.HYDRATION) // wake = 0.5L
        val today = LocalDate.of(2026, 12, 3)
        val morning = LocalDateTime.of(2026, 12, 3, 10, 0)

        val eval = FishVitalityEngine.evaluateDaily(water, 0.2, today, morning)
        assertEquals(FishVitalState.SLEEPING, eval.state)
    }

    @Test
    fun sleepAt7_3HoursIsThriving() {
        val sleep = defaults.getValue(HealthMetricType.SLEEP) // thrive = 7.0h
        val today = LocalDate.of(2026, 12, 3)
        val afternoon = LocalDateTime.of(2026, 12, 3, 14, 0)

        val eval = FishVitalityEngine.evaluateDaily(sleep, 7.3, today, afternoon)
        assertEquals(FishVitalState.THRIVING, eval.state)
    }

    @Test
    fun cuttingCaloriesWithinTargetThrivesAndOverDailyKillDies() {
        val calories = defaults.getValue(HealthMetricType.CALORIES) // cutting: thrive <= 1800, kill >= 3200
        val today = LocalDate.of(2026, 12, 3)
        val evening = LocalDateTime.of(2026, 12, 3, 19, 0)

        assertEquals(
            FishVitalState.THRIVING,
            FishVitalityEngine.evaluateDaily(calories, 1650.0, today, evening).state
        )
        assertEquals(
            FishVitalState.DEAD,
            FishVitalityEngine.evaluateDaily(calories, 3300.0, today, evening).state
        )
    }

    @Test
    fun stepsUnderDailyKillFloorBeforeVsAfterDeadline() {
        val steps = defaults.getValue(HealthMetricType.STEPS) // dailyUnderKill = 2000 @ 19:00
        val today = LocalDate.of(2026, 12, 3)

        val before = FishVitalityEngine.evaluateDaily(
            steps, 1200.0, today, LocalDateTime.of(2026, 12, 3, 15, 0)
        )
        assertEquals(FishVitalState.SWIMMING, before.state)

        val after = FishVitalityEngine.evaluateDaily(
            steps, 1200.0, today, LocalDateTime.of(2026, 12, 3, 19, 15)
        )
        assertEquals(FishVitalState.DEAD, after.state)
    }

    @Test
    fun bulkingCaloriesModeThrivesAtGoal() {
        val bulkCalories = defaults.getValue(HealthMetricType.CALORIES).copy(
            thriveThreshold = 2700.0,
            goalTarget = 2800.0,
            ledgerRules = LedgerRules(
                direction = GoalDirection.AT_LEAST,
                debtThreshold = 2500.0,
                maxDebtBeforeDeath = 1800.0
            )
        )
        val today = LocalDate.of(2026, 12, 3)
        val evening = LocalDateTime.of(2026, 12, 3, 20, 0)

        assertEquals(
            FishVitalState.THRIVING,
            FishVitalityEngine.evaluateDaily(bulkCalories, 2850.0, today, evening).state
        )
    }
}
