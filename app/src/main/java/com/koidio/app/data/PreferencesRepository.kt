package com.koidio.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.koidio.app.engine.FishLifecycleEngine
import com.koidio.app.model.FishConfig
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.GraveyardFishEntry
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.PondSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "koidio_settings_v2")

class PreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val settingsKey = stringPreferencesKey("pond_settings_json")

    val settingsFlow: Flow<PondSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[settingsKey]
        if (raw.isNullOrBlank()) {
            PondSettings()
        } else {
            runCatching {
                val decoded = json.decodeFromString<PondSettings>(raw)
                val mergedConfigs = KoiColorPresets.defaultConfigs().toMutableMap()
                mergedConfigs.putAll(decoded.fishConfigs)
                decoded.copy(fishConfigs = mergedConfigs)
            }.getOrElse { PondSettings() }
        }
    }

    suspend fun ensurePondBornOnFirstOpen(today: LocalDate = LocalDate.now()) {
        updateSettings { current ->
            if (current.pondStartDateIso == null) {
                current.copy(pondStartDateIso = today.toString())
            } else {
                current
            }
        }
    }

    suspend fun updateSettings(transform: (PondSettings) -> PondSettings) {
        context.dataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let { raw ->
                runCatching {
                    val decoded = json.decodeFromString<PondSettings>(raw)
                    val mergedConfigs = KoiColorPresets.defaultConfigs().toMutableMap()
                    mergedConfigs.putAll(decoded.fishConfigs)
                    decoded.copy(fishConfigs = mergedConfigs)
                }.getOrNull()
            } ?: PondSettings()
            val updated = transform(current)
            prefs[settingsKey] = json.encodeToString(updated)
        }
    }

    suspend fun updateFishConfig(config: FishConfig) {
        updateSettings { current ->
            val updatedMap = current.fishConfigs.toMutableMap()
            updatedMap[config.metric] = config
            current.copy(fishConfigs = updatedMap)
        }
    }

    suspend fun resetFishToDefault(metric: HealthMetricType) {
        val defaultConfig = KoiColorPresets.defaultConfigs().getValue(metric)
        updateFishConfig(defaultConfig)
    }

    /**
     * Stamps death timestamps for newly dead fish, updates all-time longest life records,
     * and automatically moves any fish dead for >= 24 hours into the Fish Graveyard so
     * the pond never clogs up.
     */
    suspend fun syncLifecycleAndGraveyard(
        snapshots: List<FishSnapshot>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ) {
        updateSettings { current ->
            val deadSinceMap = current.fishDeadSinceMillis.toMutableMap()
            val awaitingHatch = current.fishInGraveyardAwaitingHatch.toMutableSet()
            val graveyard = current.graveyard.toMutableList()
            val bestLives = current.bestLifeDays.toMutableMap()
            var changed = false

            for (fish in snapshots) {
                val metric = fish.config.metric
                val best = maxOf(bestLives[metric] ?: 1, fish.lifecycle.daysAlive)
                if (best != bestLives[metric]) {
                    bestLives[metric] = best
                    changed = true
                }

                if (fish.vitalState == FishVitalState.DEAD) {
                    val existingDeadSince = deadSinceMap[metric]
                    if (existingDeadSince == null) {
                        deadSinceMap[metric] = nowEpochMillis
                        changed = true
                    } else if (FishLifecycleEngine.isReadyForGraveyard(existingDeadSince, nowEpochMillis)) {
                        // 24 hours passed -> move to Fish Graveyard!
                        graveyard.add(
                            0,
                            GraveyardFishEntry(
                                id = UUID.randomUUID().toString(),
                                fishName = fish.config.fishName,
                                metric = metric,
                                primaryColorArgb = fish.config.primaryColorArgb,
                                accentColorArgb = fish.config.accentColorArgb,
                                bornDateIso = fish.lifecycle.bornDate.toString(),
                                diedDateIso = (fish.lifecycle.diedOnDate ?: LocalDate.now()).toString(),
                                buriedAtEpochMillis = nowEpochMillis,
                                daysAlive = fish.lifecycle.daysAlive,
                                thrivingDaysEnded = fish.lifecycle.thrivingDaysEnded,
                                finalSizeScale = fish.lifecycle.sizeScale,
                                causeOfDeath = fish.lifecycle.deathReason ?: fish.statusReason
                            )
                        )
                        deadSinceMap.remove(metric)
                        awaitingHatch.add(metric)
                        changed = true
                    }
                } else if (deadSinceMap.containsKey(metric)) {
                    deadSinceMap.remove(metric)
                    changed = true
                }
            }

            if (!changed) {
                current
            } else {
                current.copy(
                    fishDeadSinceMillis = deadSinceMap,
                    fishInGraveyardAwaitingHatch = awaitingHatch,
                    graveyard = graveyard,
                    bestLifeDays = bestLives
                )
            }
        }
    }

    /**
     * Manually moves a dead fish into the Fish Graveyard immediately (before the 24h auto-burial).
     */
    suspend fun buryDeadFishNow(
        fish: FishSnapshot,
        nowEpochMillis: Long = System.currentTimeMillis()
    ) {
        updateSettings { current ->
            val metric = fish.config.metric
            val deadSinceMap = current.fishDeadSinceMillis.toMutableMap().apply { remove(metric) }
            val awaitingHatch = current.fishInGraveyardAwaitingHatch.toMutableSet().apply { add(metric) }
            val graveyard = current.graveyard.toMutableList()
            graveyard.add(
                0,
                GraveyardFishEntry(
                    id = UUID.randomUUID().toString(),
                    fishName = fish.config.fishName,
                    metric = metric,
                    primaryColorArgb = fish.config.primaryColorArgb,
                    accentColorArgb = fish.config.accentColorArgb,
                    bornDateIso = fish.lifecycle.bornDate.toString(),
                    diedDateIso = (fish.lifecycle.diedOnDate ?: LocalDate.now()).toString(),
                    buriedAtEpochMillis = nowEpochMillis,
                    daysAlive = fish.lifecycle.daysAlive,
                    thrivingDaysEnded = fish.lifecycle.thrivingDaysEnded,
                    finalSizeScale = fish.lifecycle.sizeScale,
                    causeOfDeath = fish.lifecycle.deathReason ?: fish.statusReason
                )
            )
            current.copy(
                fishDeadSinceMillis = deadSinceMap,
                fishInGraveyardAwaitingHatch = awaitingHatch,
                graveyard = graveyard
            )
        }
    }

    /**
     * Hatches a brand-new baby koi born today for [metric], resetting its debt/surplus & growth.
     */
    suspend fun hatchNewFish(metric: HealthMetricType, today: LocalDate = LocalDate.now()) {
        updateSettings { current ->
            val bornMap = current.fishBornDatesIso.toMutableMap()
            bornMap[metric] = today.toString()
            val deadSinceMap = current.fishDeadSinceMillis.toMutableMap().apply { remove(metric) }
            val awaitingHatch = current.fishInGraveyardAwaitingHatch.toMutableSet().apply { remove(metric) }
            current.copy(
                fishBornDatesIso = bornMap,
                fishDeadSinceMillis = deadSinceMap,
                fishInGraveyardAwaitingHatch = awaitingHatch
            )
        }
    }
}
