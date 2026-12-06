package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BatteryTelemetry
import com.example.data.HardwareMonitor
import com.example.data.PowerSample
import com.example.data.SettingsRepository
import com.example.data.TemperatureUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn

enum class PowerChartMetric {
    WATTS,
    CURRENT_MA
}

@Immutable
data class BatteryUiState(
    val telemetry: BatteryTelemetry = BatteryTelemetry(),
    val history: List<PowerSample> = emptyList(),
    val chartMetric: PowerChartMetric = PowerChartMetric.WATTS,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val minValue: Float = 0f,
    val avgValue: Float = 0f,
    val maxValue: Float = 0f
)

@OptIn(ExperimentalCoroutinesApi::class)
class BatteryViewModel(
    private val hardwareMonitor: HardwareMonitor,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val chartMetricFlow = MutableStateFlow(PowerChartMetric.WATTS)

    private val telemetryWithHistoryFlow = settingsRepository.settingsFlow
        .map { it.samplingRate.pollIntervalMs }
        .distinctUntilChanged()
        .flatMapLatest { intervalMs ->
            hardwareMonitor.observeBatteryTelemetry(intervalMs)
        }
        .scan(Pair(BatteryTelemetry(), emptyList<PowerSample>())) { acc, telemetry ->
            val newSample = PowerSample(
                wattageWatts = telemetry.wattageWatts,
                currentMa = telemetry.currentMa,
                timestampMs = telemetry.timestampMs
            )
            val updatedHistory = (acc.second + newSample).takeLast(MAX_HISTORY_SAMPLES)
            Pair(telemetry, updatedHistory)
        }

    val uiState: StateFlow<BatteryUiState> = combine(
        telemetryWithHistoryFlow,
        chartMetricFlow,
        settingsRepository.settingsFlow.map { it.temperatureUnit }.distinctUntilChanged()
    ) { (telemetry, history), metric, tempUnit ->
        val series = history.map { sample ->
            when (metric) {
                PowerChartMetric.WATTS -> sample.wattageWatts
                PowerChartMetric.CURRENT_MA -> sample.currentMa
            }
        }
        val minVal = series.minOrNull() ?: 0f
        val maxVal = series.maxOrNull() ?: 0f
        val avgVal = if (series.isNotEmpty()) series.average().toFloat() else 0f

        BatteryUiState(
            telemetry = telemetry,
            history = history,
            chartMetric = metric,
            temperatureUnit = tempUnit,
            minValue = minVal,
            avgValue = avgVal,
            maxValue = maxVal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = BatteryUiState()
    )

    fun setChartMetric(metric: PowerChartMetric) {
        chartMetricFlow.value = metric
    }

    companion object {
        private const val MAX_HISTORY_SAMPLES = 60
    }
}
