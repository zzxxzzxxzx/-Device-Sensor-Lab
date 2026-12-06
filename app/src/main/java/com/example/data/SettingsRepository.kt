package com.example.data

import android.content.Context
import android.hardware.SensorManager
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.labSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "device_sensor_lab_prefs"
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

enum class SamplingRate(
    val pollIntervalMs: Long,
    val sensorDelayUs: Int
) {
    NORMAL(pollIntervalMs = 1000L, sensorDelayUs = SensorManager.SENSOR_DELAY_UI),
    FAST(pollIntervalMs = 500L, sensorDelayUs = SensorManager.SENSOR_DELAY_GAME),
    HIGH(pollIntervalMs = 200L, sensorDelayUs = SensorManager.SENSOR_DELAY_FASTEST)
}

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT;

    fun format(celsius: Float): String {
        return when (this) {
            CELSIUS -> "%.1f°C".format(celsius)
            FAHRENHEIT -> "%.1f°F".format(celsius * 9f / 5f + 32f)
        }
    }
}

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val samplingRate: SamplingRate = SamplingRate.NORMAL,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAMPLING_RATE = stringPreferencesKey("sampling_rate")
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
    }

    val settingsFlow: Flow<AppSettings> = context.labSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                runCatching { ThemeMode.valueOf(raw) }.getOrNull()
            } ?: ThemeMode.SYSTEM

            val samplingRate = prefs[Keys.SAMPLING_RATE]?.let { raw ->
                runCatching { SamplingRate.valueOf(raw) }.getOrNull()
            } ?: SamplingRate.NORMAL

            val temperatureUnit = prefs[Keys.TEMPERATURE_UNIT]?.let { raw ->
                runCatching { TemperatureUnit.valueOf(raw) }.getOrNull()
            } ?: TemperatureUnit.CELSIUS

            AppSettings(
                themeMode = themeMode,
                samplingRate = samplingRate,
                temperatureUnit = temperatureUnit
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.labSettingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setSamplingRate(rate: SamplingRate) {
        context.labSettingsDataStore.edit { prefs ->
            prefs[Keys.SAMPLING_RATE] = rate.name
        }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.labSettingsDataStore.edit { prefs ->
            prefs[Keys.TEMPERATURE_UNIT] = unit.name
        }
    }
}
