package com.koidio.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.koidio.app.model.FishConfig
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.PondSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "koidio_settings")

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
                // Ensure any newly added metrics have defaults
                val mergedConfigs = KoiColorPresets.defaultConfigs().toMutableMap()
                mergedConfigs.putAll(decoded.fishConfigs)
                decoded.copy(fishConfigs = mergedConfigs)
            }.getOrElse { PondSettings() }
        }
    }

    suspend fun updateSettings(transform: (PondSettings) -> PondSettings) {
        context.dataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let { raw ->
                runCatching { json.decodeFromString<PondSettings>(raw) }.getOrNull()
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
}
