package com.koidio.app.engine

import com.koidio.app.model.DieRuleMode
import com.koidio.app.model.FishConfig
import com.koidio.app.model.FishVitalState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class VitalityEvaluation(
    val state: FishVitalState,
    val reason: String,
    val progressToGoal: Float
)

/**
 * Pure domain engine that translates a Health Connect metric reading and user-configured
 * sleep/thrive/die thresholds into a koi's vital state.
 */
object FishVitalityEngine {

    fun evaluate(
        config: FishConfig,
        value: Double,
        recordDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now(),
        unitOverride: String? = null
    ): VitalityEvaluation {
        val unit = unitOverride ?: config.metric.defaultUnit
        val formattedVal = config.metric.formatValue(value, unit)
        val progress = if (config.goalTarget > 0.0) {
            (value / config.goalTarget).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val isPastDay = recordDate.isBefore(now.toLocalDate())
        val isFutureDay = recordDate.isAfter(now.toLocalDate())
        val dieRule = config.dieRule

        // 1. Check Overdo Die Condition (e.g. calories over ceiling)
        val checkOver = dieRule.mode == DieRuleMode.OVER_THRESHOLD || dieRule.mode == DieRuleMode.BOTH
        if (checkOver && dieRule.overThreshold > 0.0 && value >= dieRule.overThreshold) {
            val limitStr = config.metric.formatValue(dieRule.overThreshold, unit)
            return VitalityEvaluation(
                state = FishVitalState.DEAD,
                reason = "Over limit ($formattedVal ≥ $limitStr)",
                progressToGoal = progress
            )
        }

        // 2. Check Under-by-Time Die Condition (e.g. under 3,000 steps by 3:00 PM)
        val checkUnderByTime = dieRule.mode == DieRuleMode.UNDER_BY_TIME || dieRule.mode == DieRuleMode.BOTH
        if (checkUnderByTime && dieRule.underThreshold > 0.0 && !isFutureDay) {
            val deadlineTime = LocalTime.of(
                dieRule.deadlineHour.coerceIn(0, 23),
                dieRule.deadlineMinute.coerceIn(0, 59)
            )
            val deadlinePassed = isPastDay || !now.toLocalTime().isBefore(deadlineTime)
            if (deadlinePassed && value < dieRule.underThreshold) {
                val minStr = config.metric.formatValue(dieRule.underThreshold, unit)
                return VitalityEvaluation(
                    state = FishVitalState.DEAD,
                    reason = "Under $minStr past ${dieRule.formatDeadline()} deadline",
                    progressToGoal = progress
                )
            }
        }

        // 3. Check Sleep / Wake Point (e.g. under 20 fl oz -> sleeping at bottom)
        if (value < config.sleepThreshold) {
            val wakeStr = config.metric.formatValue(config.sleepThreshold, unit)
            return VitalityEvaluation(
                state = FishVitalState.SLEEPING,
                reason = "Below $wakeStr wake point — resting on pond floor",
                progressToGoal = progress
            )
        }

        // 4. Check Thrive Point (e.g. >= 100 fl oz -> glowing & thriving)
        if (value >= config.thriveThreshold) {
            val thriveStr = config.metric.formatValue(config.thriveThreshold, unit)
            return VitalityEvaluation(
                state = FishVitalState.THRIVING,
                reason = "Reached $thriveStr thrive point — radiant!",
                progressToGoal = progress
            )
        }

        // 5. Normal Awake / Swimming state
        val remainingToThrive = (config.thriveThreshold - value).coerceAtLeast(0.0)
        val remStr = config.metric.formatValue(remainingToThrive, unit)
        return VitalityEvaluation(
            state = FishVitalState.SWIMMING,
            reason = "$remStr away from thriving",
            progressToGoal = progress
        )
    }
}
