package com.koidio.app

import com.koidio.app.engine.FishVitalityEngine
import com.koidio.app.model.DieRule
import com.koidio.app.model.DieRuleMode
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FishVitalityEngineTest {

    private val defaults = KoiColorPresets.defaultConfigs()

    @Test
    fun hydrationBelowWakePointIsSleeping() {
        val hydrationConfig = defaults.getValue(HealthMetricType.HYDRATION) // sleep=20, thrive=100, goal=120
        val today = LocalDate.of(2026, 12, 2)
        val morning = LocalDateTime.of(2026, 12, 2, 10, 0)

        val eval = FishVitalityEngine.evaluate(
            config = hydrationConfig,
            value = 15.0,
            recordDate = today,
            now = morning
        )

        assertEquals(FishVitalState.SLEEPING, eval.state)
    }

    @Test
    fun hydrationAtThrivePointIsThriving() {
        val hydrationConfig = defaults.getValue(HealthMetricType.HYDRATION)
        val today = LocalDate.of(2026, 12, 2)
        val afternoon = LocalDateTime.of(2026, 12, 2, 14, 0)

        val eval = FishVitalityEngine.evaluate(
            config = hydrationConfig,
            value = 100.0,
            recordDate = today,
            now = afternoon
        )

        assertEquals(FishVitalState.THRIVING, eval.state)
    }

    @Test
    fun caloriesOverCeilingIsDead() {
        val caloriesConfig = defaults.getValue(HealthMetricType.CALORIES) // overThreshold=2500
        val today = LocalDate.of(2026, 12, 2)
        val evening = LocalDateTime.of(2026, 12, 2, 19, 0)

        val eval = FishVitalityEngine.evaluate(
            config = caloriesConfig,
            value = 2650.0,
            recordDate = today,
            now = evening
        )

        assertEquals(FishVitalState.DEAD, eval.state)
    }

    @Test
    fun stepsUnder3000Before3PmIsNotDeadYet() {
        val stepsConfig = defaults.getValue(HealthMetricType.STEPS) // die < 3000 by 15:00
        val today = LocalDate.of(2026, 12, 2)
        val beforeDeadline = LocalDateTime.of(2026, 12, 2, 14, 30)

        val eval = FishVitalityEngine.evaluate(
            config = stepsConfig,
            value = 2200.0,
            recordDate = today,
            now = beforeDeadline
        )

        assertEquals(FishVitalState.SWIMMING, eval.state)
    }

    @Test
    fun stepsUnder3000AtOrAfter3PmIsDead() {
        val stepsConfig = defaults.getValue(HealthMetricType.STEPS) // die < 3000 by 15:00
        val today = LocalDate.of(2026, 12, 2)
        val afterDeadline = LocalDateTime.of(2026, 12, 2, 15, 5)

        val eval = FishVitalityEngine.evaluate(
            config = stepsConfig,
            value = 2200.0,
            recordDate = today,
            now = afterDeadline
        )

        assertEquals(FishVitalState.DEAD, eval.state)
    }

    @Test
    fun historicalPastDayMissedDeadlineIsDead() {
        val stepsConfig = defaults.getValue(HealthMetricType.STEPS)
        val yesterday = LocalDate.of(2026, 12, 1)
        val todayMorning = LocalDateTime.of(2026, 12, 2, 8, 0)

        val eval = FishVitalityEngine.evaluate(
            config = stepsConfig,
            value = 1800.0,
            recordDate = yesterday,
            now = todayMorning
        )

        assertEquals(FishVitalState.DEAD, eval.state)
    }

    @Test
    fun disabledDieRuleNeverKillsFish() {
        val config = defaults.getValue(HealthMetricType.CALORIES).copy(
            dieRule = DieRule(mode = DieRuleMode.NONE, overThreshold = 2000.0)
        )
        val today = LocalDate.of(2026, 12, 2)
        val evening = LocalDateTime.of(2026, 12, 2, 20, 0)

        val eval = FishVitalityEngine.evaluate(
            config = config,
            value = 5000.0,
            recordDate = today,
            now = evening
        )

        assertEquals(FishVitalState.THRIVING, eval.state)
    }
}
