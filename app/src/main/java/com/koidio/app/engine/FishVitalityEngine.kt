package com.koidio.app.engine

import com.koidio.app.model.FishConfig
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.GoalDirection
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class VitalityEvaluation(
    val state: FishVitalState,
    val reason: String,
    val progressToGoal: Float
)

/**
 * Evaluates a single day's raw metric reading against the fish's wake point,
 * thrive point, goal direction, and single-day over/under kill range.
 */
object FishVitalityEngine {

    fun evaluateDaily(
        config: FishConfig,
        value: Double,
        recordDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now(),
        unitOverride: String? = null
    ): VitalityEvaluation {
        val unit = unitOverride ?: config.metric.defaultUnit
        val formattedVal = config.metric.formatValue(value, unit)
        val rules = config.ledgerRules

        val progress = if (config.goalTarget > 0.0) {
            (value / config.goalTarget).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val isPastDay = recordDate.isBefore(now.toLocalDate())
        val isFutureDay = recordDate.isAfter(now.toLocalDate())

        // 1. Single-day Overdo Kill Ceiling
        if (rules.dailyOverKill > 0.0 && value >= rules.dailyOverKill) {
            val limitStr = config.metric.formatValue(rules.dailyOverKill, unit)
            return VitalityEvaluation(
                state = FishVitalState.DEAD,
                reason = "Over daily kill range ($formattedVal ≥ $limitStr)",
                progressToGoal = progress
            )
        }

        // 2. Single-day Under-Floor Kill (after deadline time, or on completed past days)
        if (rules.dailyUnderKill > 0.0 && !isFutureDay) {
            val deadlineTime = LocalTime.of(
                rules.deadlineHour.coerceIn(0, 23),
                rules.deadlineMinute.coerceIn(0, 59)
            )
            val deadlinePassed = isPastDay || !now.toLocalTime().isBefore(deadlineTime)
            if (deadlinePassed && value < rules.dailyUnderKill) {
                val minStr = config.metric.formatValue(rules.dailyUnderKill, unit)
                return VitalityEvaluation(
                    state = FishVitalState.DEAD,
                    reason = "Under $minStr past ${rules.formatDeadline()}",
                    progressToGoal = progress
                )
            }
        }

        // 3. Sleep / Wake Point
        if (value < config.sleepThreshold) {
            val wakeStr = config.metric.formatValue(config.sleepThreshold, unit)
            return VitalityEvaluation(
                state = FishVitalState.SLEEPING,
                reason = "Below $wakeStr wake point — resting quietly",
                progressToGoal = progress
            )
        }

        // 4. Thrive Point (direction-aware!)
        return when (rules.direction) {
            GoalDirection.AT_LEAST -> {
                if (value >= config.thriveThreshold) {
                    val thriveStr = config.metric.formatValue(config.thriveThreshold, unit)
                    VitalityEvaluation(
                        state = FishVitalState.THRIVING,
                        reason = "Thriving (≥ $thriveStr) — will grow bigger tonight!",
                        progressToGoal = progress
                    )
                } else {
                    val rem = (config.thriveThreshold - value).coerceAtLeast(0.0)
                    VitalityEvaluation(
                        state = FishVitalState.SWIMMING,
                        reason = "${config.metric.formatValue(rem, unit)} to thrive",
                        progressToGoal = progress
                    )
                }
            }
            GoalDirection.AT_MOST -> {
                if (value <= config.thriveThreshold) {
                    val thriveStr = config.metric.formatValue(config.thriveThreshold, unit)
                    VitalityEvaluation(
                        state = FishVitalState.THRIVING,
                        reason = "On target (≤ $thriveStr) — will grow bigger tonight!",
                        progressToGoal = progress
                    )
                } else if (rules.surplusThreshold > 0.0 && value > rules.surplusThreshold) {
                    val over = value - rules.surplusThreshold
                    VitalityEvaluation(
                        state = FishVitalState.SWIMMING,
                        reason = "+${config.metric.formatValue(over, unit)} over goal (building surplus)",
                        progressToGoal = progress
                    )
                } else {
                    VitalityEvaluation(
                        state = FishVitalState.SWIMMING,
                        reason = "Awake — stay ≤ ${config.metric.formatValue(config.goalTarget, unit)}",
                        progressToGoal = progress
                    )
                }
            }
            GoalDirection.TARGET_RANGE -> {
                val low = rules.debtThreshold
                val high = if (rules.surplusThreshold > 0.0) rules.surplusThreshold else config.goalTarget * 1.15
                if (value in low..high) {
                    VitalityEvaluation(
                        state = FishVitalState.THRIVING,
                        reason = "In balanced range — thriving & growing!",
                        progressToGoal = progress
                    )
                } else if (value < low) {
                    VitalityEvaluation(
                        state = FishVitalState.SWIMMING,
                        reason = "Below ${config.metric.formatValue(low, unit)} target range",
                        progressToGoal = progress
                    )
                } else {
                    VitalityEvaluation(
                        state = FishVitalState.SWIMMING,
                        reason = "Above ${config.metric.formatValue(high, unit)} target range",
                        progressToGoal = progress
                    )
                }
            }
        }
    }
}
