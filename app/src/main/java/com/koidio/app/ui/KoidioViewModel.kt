package com.koidio.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.koidio.app.data.HealthConnectAvailability
import com.koidio.app.data.PondRepository
import com.koidio.app.model.DailyMetricsRecord
import com.koidio.app.model.FishConfig
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.HydrationUnit
import com.koidio.app.model.PondSettings
import com.koidio.app.model.PondSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class KoidioUiState(
    val settings: PondSettings = PondSettings(),
    val history: List<DailyMetricsRecord> = emptyList(),
    val pondSnapshot: PondSnapshot? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val hasHealthConnectPermissions: Boolean = false,
    val isLoading: Boolean = true,
    val selectedFishMetric: HealthMetricType? = null
)

class KoidioViewModel(
    private val repository: PondRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(KoidioUiState())
    val uiState: StateFlow<KoidioUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    init {
        viewModelScope.launch {
            // Stamp birth date on the very first time the user opens Koidio
            repository.preferencesRepository.ensurePondBornOnFirstOpen(LocalDate.now())
        }
        checkHealthConnectStatus()
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            repository.preferencesRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                reloadData(settings)
                restartLivePolling(settings)
            }
        }
    }

    fun checkHealthConnectStatus() {
        viewModelScope.launch {
            val availability = repository.healthConnectManager.checkAvailability()
            val hasPerms = if (availability == HealthConnectAvailability.AVAILABLE) {
                repository.healthConnectManager.hasAnyPermissions()
            } else {
                false
            }
            _uiState.update {
                it.copy(
                    healthConnectAvailability = availability,
                    hasHealthConnectPermissions = hasPerms
                )
            }
        }
    }

    fun onHealthConnectPermissionsResult() {
        viewModelScope.launch {
            checkHealthConnectStatus()
            val hasPerms = repository.healthConnectManager.hasAnyPermissions()
            if (hasPerms) {
                repository.preferencesRepository.updateSettings { it.copy(useDemoMode = false) }
            }
            reloadData(_uiState.value.settings)
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            reloadData(_uiState.value.settings)
        }
    }

    private suspend fun reloadData(settings: PondSettings) {
        _uiState.update { it.copy(isLoading = true) }
        val today = LocalDate.now()
        val now = LocalDateTime.now()
        val nowMillis = System.currentTimeMillis()
        val history = repository.loadHistorySinceBirth(settings = settings, today = today)
        val pondStart = settings.pondStartDate(today)
        val selectedDate = _uiState.value.selectedDate.let {
            if (it.isBefore(pondStart)) pondStart else if (it.isAfter(today)) today else it
        }

        val liveSnapshot = repository.buildPondSnapshot(
            history = history,
            settings = settings,
            selectedDate = today,
            now = now,
            nowEpochMillis = nowMillis
        )
        // Persist any new death timestamps, best life records, and auto-bury fish dead >= 24h!
        repository.preferencesRepository.syncLifecycleAndGraveyard(liveSnapshot.fish, nowMillis)

        val displaySnapshot = if (selectedDate == today) {
            liveSnapshot
        } else {
            repository.buildPondSnapshot(
                history = history,
                settings = settings,
                selectedDate = selectedDate,
                now = now,
                nowEpochMillis = nowMillis
            )
        }

        _uiState.update {
            it.copy(
                history = history,
                selectedDate = selectedDate,
                pondSnapshot = displaySnapshot,
                isLoading = false
            )
        }
    }

    private fun restartLivePolling(settings: PondSettings) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            val intervalMs = (settings.liveRefreshSeconds.coerceIn(10, 300) * 1000L)
            while (isActive) {
                delay(intervalMs)
                val state = _uiState.value
                if (state.selectedDate == LocalDate.now()) {
                    reloadData(state.settings)
                }
            }
        }
    }

    fun selectDate(date: LocalDate) {
        val state = _uiState.value
        val pondStart = state.settings.pondStartDate(LocalDate.now())
        val clamped = if (date.isBefore(pondStart)) pondStart else if (date.isAfter(LocalDate.now())) LocalDate.now() else date
        val snapshot = repository.buildPondSnapshot(
            history = state.history,
            settings = state.settings,
            selectedDate = clamped,
            now = LocalDateTime.now()
        )
        _uiState.update {
            it.copy(
                selectedDate = clamped,
                pondSnapshot = snapshot
            )
        }
    }

    fun jumpToLiveToday() {
        selectDate(LocalDate.now())
    }

    fun selectFish(metric: HealthMetricType?) {
        _uiState.update { it.copy(selectedFishMetric = metric) }
    }

    fun updateFishConfig(config: FishConfig) {
        viewModelScope.launch {
            repository.preferencesRepository.updateFishConfig(config)
        }
    }

    fun resetFishConfig(metric: HealthMetricType) {
        viewModelScope.launch {
            repository.preferencesRepository.resetFishToDefault(metric)
        }
    }

    fun buryDeadFishNow(fish: FishSnapshot) {
        viewModelScope.launch {
            repository.preferencesRepository.buryDeadFishNow(fish)
            _uiState.update { it.copy(selectedFishMetric = null) }
        }
    }

    fun hatchNewFish(metric: HealthMetricType) {
        viewModelScope.launch {
            repository.preferencesRepository.hatchNewFish(metric, LocalDate.now())
            _uiState.update { it.copy(selectedFishMetric = null) }
        }
    }

    fun buryAndHatchFish(fish: FishSnapshot) {
        viewModelScope.launch {
            repository.preferencesRepository.buryDeadFishNow(fish)
            repository.preferencesRepository.hatchNewFish(fish.config.metric, LocalDate.now())
            _uiState.update { it.copy(selectedFishMetric = null) }
        }
    }

    fun updateShowFishLabels(show: Boolean) {
        viewModelScope.launch {
            repository.preferencesRepository.updateSettings { it.copy(showFishLabels = show) }
        }
    }

    fun updateShowLilyPads(show: Boolean) {
        viewModelScope.launch {
            repository.preferencesRepository.updateSettings { it.copy(showLilyPads = show) }
        }
    }

    fun updateAnimationSpeed(speed: Float) {
        viewModelScope.launch {
            repository.preferencesRepository.updateSettings {
                it.copy(animationSpeed = speed.coerceIn(0.4f, 2.0f))
            }
        }
    }

    fun updateRefreshSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.preferencesRepository.updateSettings {
                it.copy(liveRefreshSeconds = seconds.coerceIn(10, 300))
            }
        }
    }

    fun updateHydrationUnit(unit: HydrationUnit) {
        viewModelScope.launch {
            repository.preferencesRepository.updateSettings { it.copy(hydrationUnit = unit) }
        }
    }

    fun setUseDemoMode(useDemo: Boolean) {
        viewModelScope.launch {
            repository.preferencesRepository.updateSettings { it.copy(useDemoMode = useDemo) }
        }
    }

    fun updateDemoMetricValue(metric: HealthMetricType, value: Double) {
        repository.demoDataSource.setLiveOverride(LocalDate.now(), metric, value)
        viewModelScope.launch {
            reloadData(_uiState.value.settings)
        }
    }

    /**
     * Demo helper: shifts pondStartDate & fishBornDates back by 1 day so the user can test
     * multi-day surplus/debt accumulation and thriving size growth immediately in Demo Mode.
     */
    fun simulatePreviousDemoDay() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val currentSettings = _uiState.value.settings
            val newPondStart = currentSettings.pondStartDate(today).minusDays(1)
            val newBornDates = currentSettings.fishBornDatesIso.mapValues { (_, iso) ->
                runCatching { LocalDate.parse(iso).minusDays(1).toString() }.getOrDefault(newPondStart.toString())
            }
            // Copy today's values onto yesterday as a completed day so debt/surplus & growth trigger!
            val todayRec = repository.demoDataSource.getRecordsInRange(today, today).firstOrNull()
            val yesterday = today.minusDays(1)
            todayRec?.values?.forEach { (m, v) ->
                repository.demoDataSource.setLiveOverride(yesterday, m, v)
            }
            repository.preferencesRepository.updateSettings {
                it.copy(
                    pondStartDateIso = newPondStart.toString(),
                    fishBornDatesIso = newBornDates
                )
            }
        }
    }

    class Factory(private val repository: PondRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KoidioViewModel(repository) as T
        }
    }
}
