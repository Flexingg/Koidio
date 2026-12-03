package com.koidio.app.engine

import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.FishConfig
import com.koidio.app.model.FishLifecycleStats
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.GoalDirection
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.PondHarmonyStats
import com.koidio.app.model.PondSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * Simulates every fish's life strictly from its [bornDate] forward (never before the user
 * first opened the app):
 * - Accumulates Debt (negative balance) and Surplus (positive balance) across days.
 * - Allows paying down debt or working down surplus on subsequent strong days.
 * - Kills the fish if accumulated debt/surplus exceeds its lethal range or hits a daily kill range.
 * - Grows the fish slightly larger for every completed day that ends with the fish thriving.
 * - Tracks 24-hour dead duration before automatic transfer to the Fish Graveyard.
 */
object FishLifecycleEngine {

    const val GRAVEYARD_DELAY_MILLIS: Long = 24L * 60L * 60L * 1000L
    const val GROWTH_PER_THRIVING_DAY: Float = 0.055f
    const val MAX_SIZE_SCALE: Float = 1.85f

    fun isReadyForGraveyard(deadSinceMillis: Long?, nowEpochMillis: Long): Boolean {
        if (deadSinceMillis == null) return false
        return (nowEpochMillis - deadSinceMillis) >= GRAVEYARD_DELAY_MILLIS
    }

    fun evaluateFish(
        config: FishConfig,
        historyByDate: Map<LocalDate, DailyMetricsRecord>,
        settings: PondSettings,
        selectedDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now(),
        nowEpochMillis: Long = System.currentTimeMillis()
    ): FishSnapshot {
        val today = now.toLocalDate()
        val bornDate = settings.bornDateFor(config.metric, today)
        val unitOverride = if (config.metric == HealthMetricType.HYDRATION) {
            settings.hydrationUnit.label
        } else null
        val rules = config.ledgerRules

        var balance = 0.0 // negative = debt to make up, positive = surplus to work down
        var daysAlive = 0
        var thrivingDaysEnded = 0
        var diedOnDate: LocalDate? = null
        var deathReason: String? = null

        val effectiveEnd = if (selectedDate.isBefore(bornDate)) bornDate else selectedDate
        var cursor = bornDate

        while (!cursor.isAfter(effectiveEnd)) {
            val dayValue = historyByDate[cursor]?.values?.get(config.metric) ?: 0.0
            val isCompletedDay = cursor.isBefore(today)
            val dailyEval = FishVitalityEngine.evaluateDaily(
                config = config,
                value = dayValue,
                recordDate = cursor,
                now = now,
                unitOverride = unitOverride
            )

            if (diedOnDate == null) {
                if (isCompletedDay) {
                    // Apply completed-day surplus / debt ledger update
                    balance = applyCompletedDayBalance(config, dayValue, balance)

                    // Check lethal conditions on completed day
                    val ledgerDeath = checkLethalLedger(config, balance, unitOverride)
                    when {
                        dailyEval.state == FishVitalState.DEAD -> {
                            diedOnDate = cursor
                            deathReason = dailyEval.reason
                        }
                        ledgerDeath != null -> {
                            diedOnDate = cursor
                            deathReason = ledgerDeath
                        }
                        else -> {
                            daysAlive++
                            if (dailyEval.state == FishVitalState.THRIVING) {
                                thrivingDaysEnded++
                            }
                        }
                    }
                } else {
                    // Live current day: apply live preview balance (paying down debt or building over-surplus)
                    balance = applyLiveDayPreviewBalance(config, dayValue, balance)
                    val ledgerDeath = checkLethalLedger(config, balance, unitOverride)
                    when {
                        dailyEval.state == FishVitalState.DEAD -> {
                            diedOnDate = cursor
                            deathReason = dailyEval.reason
                        }
                        ledgerDeath != null -> {
                            diedOnDate = cursor
                            deathReason = ledgerDeath
                        }
                        else -> {
                            daysAlive++
                        }
                    }
                }
            }

            cursor = cursor.plusDays(1)
        }

        val currentDayValue = historyByDate[effectiveEnd]?.values?.get(config.metric) ?: 0.0
        val currentDailyEval = FishVitalityEngine.evaluateDaily(
            config = config,
            value = currentDayValue,
            recordDate = effectiveEnd,
            now = now,
            unitOverride = unitOverride
        )

        val finalState = if (diedOnDate != null) FishVitalState.DEAD else currentDailyEval.state
        val finalReason = deathReason ?: currentDailyEval.reason

        val sizeScale = (1.0f + thrivingDaysEnded * GROWTH_PER_THRIVING_DAY).coerceAtMost(MAX_SIZE_SCALE)
        val recordedBest = settings.bestLifeDays[config.metric] ?: 1
        val effectiveBest = maxOf(recordedBest, daysAlive.coerceAtLeast(1))

        val lethalMeter = computeLethalMeter(config, balance)
        val balanceSummary = formatBalanceSummary(config, balance, unitOverride)

        val deadSince = if (finalState == FishVitalState.DEAD) {
            settings.fishDeadSinceMillis[config.metric] ?: nowEpochMillis
        } else null
        val hoursLeft = deadSince?.let {
            val remainingMs = (GRAVEYARD_DELAY_MILLIS - (nowEpochMillis - it)).coerceAtLeast(0L)
            remainingMs / (1000.0 * 60.0 * 60.0)
        }

        return FishSnapshot(
            config = config,
            currentValue = currentDayValue,
            vitalState = finalState,
            statusReason = finalReason,
            progressToGoal = currentDailyEval.progressToGoal,
            lifecycle = FishLifecycleStats(
                bornDate = bornDate,
                daysAlive = daysAlive.coerceAtLeast(if (diedOnDate == null) 1 else 0),
                thrivingDaysEnded = thrivingDaysEnded,
                bestLifeDays = effectiveBest,
                sizeScale = sizeScale,
                accumulatedBalance = balance,
                balanceSummary = balanceSummary,
                lethalMeterProgress = lethalMeter,
                diedOnDate = diedOnDate,
                deathReason = deathReason,
                deadSinceEpochMillis = deadSince,
                hoursUntilGraveyard = hoursLeft
            )
        )
    }

    private fun applyCompletedDayBalance(
        config: FishConfig,
        value: Double,
        priorBalance: Double
    ): Double {
        val rules = config.ledgerRules
        return when (rules.direction) {
            GoalDirection.AT_LEAST -> {
                if (rules.debtThreshold > 0.0 && value < rules.debtThreshold) {
                    // Accumulate debt (negative)
                    priorBalance - (rules.debtThreshold - value)
                } else if (value > config.goalTarget && priorBalance < 0.0) {
                    // Pay down accumulated debt
                    (priorBalance + (value - config.goalTarget)).coerceAtMost(0.0)
                } else {
                    priorBalance
                }
            }
            GoalDirection.AT_MOST -> {
                val surplusMark = if (rules.surplusThreshold > 0.0) rules.surplusThreshold else config.goalTarget
                if (value > surplusMark) {
                    // Accumulate surplus (positive)
                    priorBalance + (value - surplusMark)
                } else if (value < config.goalTarget && priorBalance > 0.0) {
                    // Work down accumulated surplus
                    (priorBalance - (config.goalTarget - value)).coerceAtLeast(0.0)
                } else {
                    priorBalance
                }
            }
            GoalDirection.TARGET_RANGE -> {
                val low = rules.debtThreshold
                val high = if (rules.surplusThreshold > 0.0) rules.surplusThreshold else config.goalTarget
                when {
                    low > 0.0 && value < low -> priorBalance - (low - value)
                    high > 0.0 && value > high -> priorBalance + (value - high)
                    priorBalance < 0.0 -> (priorBalance * 0.5).let { if (abs(it) < 0.05) 0.0 else it }
                    priorBalance > 0.0 -> (priorBalance * 0.5).let { if (abs(it) < 0.05) 0.0 else it }
                    else -> 0.0
                }
            }
        }
    }

    /**
     * On the live in-progress day, we don't penalize incomplete debt yet (since the day isn't over!),
     * but we DO show live debt paydown (if you beat your goal today) and live over-surplus accumulation
     * (if you've already gone over your calorie ceiling today).
     */
    private fun applyLiveDayPreviewBalance(
        config: FishConfig,
        value: Double,
        priorBalance: Double
    ): Double {
        val rules = config.ledgerRules
        return when (rules.direction) {
            GoalDirection.AT_LEAST -> {
                if (value > config.goalTarget && priorBalance < 0.0) {
                    (priorBalance + (value - config.goalTarget)).coerceAtMost(0.0)
                } else {
                    priorBalance
                }
            }
            GoalDirection.AT_MOST -> {
                val surplusMark = if (rules.surplusThreshold > 0.0) rules.surplusThreshold else config.goalTarget
                if (value > surplusMark) {
                    priorBalance + (value - surplusMark)
                } else {
                    priorBalance
                }
            }
            GoalDirection.TARGET_RANGE -> {
                val high = if (rules.surplusThreshold > 0.0) rules.surplusThreshold else config.goalTarget
                if (high > 0.0 && value > high) {
                    priorBalance + (value - high)
                } else {
                    priorBalance
                }
            }
        }
    }

    private fun checkLethalLedger(
        config: FishConfig,
        balance: Double,
        unitOverride: String?
    ): String? {
        val rules = config.ledgerRules
        val unit = unitOverride ?: config.metric.defaultUnit
        if (rules.maxDebtBeforeDeath > 0.0 && -balance >= rules.maxDebtBeforeDeath) {
            val debtStr = config.metric.formatValue(-balance, unit)
            val limitStr = config.metric.formatValue(rules.maxDebtBeforeDeath, unit)
            return "Lethal debt reached (-$debtStr / -$limitStr)"
        }
        if (rules.maxSurplusBeforeDeath > 0.0 && balance >= rules.maxSurplusBeforeDeath) {
            val surStr = config.metric.formatValue(balance, unit)
            val limitStr = config.metric.formatValue(rules.maxSurplusBeforeDeath, unit)
            return "Lethal surplus reached (+$surStr / +$limitStr)"
        }
        return null
    }

    private fun computeLethalMeter(config: FishConfig, balance: Double): Float {
        val rules = config.ledgerRules
        return when {
            balance < 0.0 && rules.maxDebtBeforeDeath > 0.0 ->
                ((-balance) / rules.maxDebtBeforeDeath).toFloat().coerceIn(0f, 1f)
            balance > 0.0 && rules.maxSurplusBeforeDeath > 0.0 ->
                (balance / rules.maxSurplusBeforeDeath).toFloat().coerceIn(0f, 1f)
            else -> 0f
        }
    }

    private fun formatBalanceSummary(
        config: FishConfig,
        balance: Double,
        unitOverride: String?
    ): String {
        val unit = unitOverride ?: config.metric.defaultUnit
        return when {
            balance < -0.05 -> "Debt -${config.metric.formatValue(-balance, unit)}"
            balance > 0.05 -> "Surplus +${config.metric.formatValue(balance, unit)}"
            else -> "Balanced"
        }
    }

    fun computePondHarmony(
        fishSnapshots: List<FishSnapshot>,
        pondStartDate: LocalDate,
        selectedDate: LocalDate
    ): PondHarmonyStats {
        val age = (ChronoUnit.DAYS.between(pondStartDate, selectedDate).toInt() + 1).coerceAtLeast(1)
        val aliveCount = fishSnapshots.count { it.vitalState != FishVitalState.DEAD }
        val thrivingCount = fishSnapshots.count { it.vitalState == FishVitalState.THRIVING }
        val totalThrivingDays = fishSnapshots.sumOf { it.lifecycle.thrivingDaysEnded }
        // Keep lily pads clean & minimalist (1 to 3 pads max, growing gently with thriving days)
        val lilyPads = (1 + totalThrivingDays / 7).coerceIn(1, 3)

        return PondHarmonyStats(
            pondAgeDays = age,
            aliveFishCount = aliveCount,
            thrivingFishCount = thrivingCount,
            totalThrivingDaysEnded = totalThrivingDays,
            lilyPadCount = lilyPads
        )
    }
}
