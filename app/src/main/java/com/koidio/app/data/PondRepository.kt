package com.koidio.app.data

import com.koidio.app.engine.FishLifecycleEngine
import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.PondSettings
import com.koidio.app.model.PondSnapshot
import java.time.LocalDate
import java.time.LocalDateTime

class PondRepository(
    val preferencesRepository: PreferencesRepository,
    val healthConnectManager: HealthConnectManager,
    val demoDataSource: DemoHealthDataSource = DemoHealthDataSource()
) {

    /**
     * Loads daily records strictly from the pond's birth date (or earliest active fish birth date)
     * through [today] — never pulling persistent history from before the user first opened the app.
     */
    suspend fun loadHistorySinceBirth(
        settings: PondSettings,
        today: LocalDate = LocalDate.now()
    ): List<DailyMetricsRecord> {
        val pondStart = settings.pondStartDate(today)
        val earliestFishBirth = settings.activePondConfigs()
            .map { settings.bornDateFor(it.metric, today) }
            .minOrNull() ?: pondStart
        val startDate = if (earliestFishBirth.isBefore(pondStart)) earliestFishBirth else pondStart

        return if (settings.useDemoMode) {
            demoDataSource.getRecordsInRange(startDate = startDate, endDate = today)
        } else {
            healthConnectManager.readDateRange(
                startDate = startDate,
                endDate = today,
                hydrationUnit = settings.hydrationUnit
            )
        }
    }

    fun buildPondSnapshot(
        history: List<DailyMetricsRecord>,
        settings: PondSettings,
        selectedDate: LocalDate,
        now: LocalDateTime = LocalDateTime.now(),
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PondSnapshot {
        val today = now.toLocalDate()
        val pondStart = settings.pondStartDate(today)
        val clampedDate = if (selectedDate.isBefore(pondStart)) pondStart else selectedDate
        val historyByDate = history.associateBy { it.date }

        val activeConfigs = settings.activePondConfigs()
        val awaitingHatch = settings.enabledConfigs()
            .filter { it.metric in settings.fishInGraveyardAwaitingHatch }

        val fishSnapshots = activeConfigs.map { config ->
            FishLifecycleEngine.evaluateFish(
                config = config,
                historyByDate = historyByDate,
                settings = settings,
                selectedDate = clampedDate,
                now = now,
                nowEpochMillis = nowEpochMillis
            )
        }

        val harmonyStats = FishLifecycleEngine.computePondHarmony(
            fishSnapshots = fishSnapshots,
            pondStartDate = pondStart,
            selectedDate = clampedDate
        )

        return PondSnapshot(
            date = clampedDate,
            pondStartDate = pondStart,
            isLiveToday = clampedDate == today,
            fish = fishSnapshots,
            awaitingHatchConfigs = awaitingHatch,
            harmonyStats = harmonyStats,
            lastUpdatedEpochMillis = nowEpochMillis
        )
    }
}
