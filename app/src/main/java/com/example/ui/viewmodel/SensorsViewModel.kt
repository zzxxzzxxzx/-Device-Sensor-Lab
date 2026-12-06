package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HardwareMonitor
import com.example.data.SensorCategory
import com.example.data.SensorDescriptor
import com.example.data.SensorLiveReading
import com.example.data.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@Immutable
data class SensorsUiState(
    val allSensors: List<SensorDescriptor> = emptyList(),
    val filteredSensors: List<SensorDescriptor> = emptyList(),
    val categoryCounts: Map<SensorCategory, Int> = emptyMap(),
    val selectedCategory: SensorCategory = SensorCategory.ALL,
    val searchQuery: String = "",
    val inspectedSensor: SensorDescriptor? = null,
    val liveReading: SensorLiveReading = SensorLiveReading()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SensorsViewModel(
    private val hardwareMonitor: HardwareMonitor,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val inventory: List<SensorDescriptor> = hardwareMonitor.getSensorInventory()
    private val categoryCounts: Map<SensorCategory, Int> = mapOf(
        SensorCategory.ALL to inventory.size,
        SensorCategory.MOTION to inventory.count { it.category == SensorCategory.MOTION },
        SensorCategory.ENVIRONMENT to inventory.count { it.category == SensorCategory.ENVIRONMENT },
        SensorCategory.POSITION to inventory.count { it.category == SensorCategory.POSITION }
    )

    private val selectedCategoryFlow = MutableStateFlow(SensorCategory.ALL)
    private val searchQueryFlow = MutableStateFlow("")
    private val inspectedSensorFlow = MutableStateFlow<SensorDescriptor?>(null)

    private val liveReadingFlow = combine(
        inspectedSensorFlow,
        settingsRepository.settingsFlow.map { it.samplingRate.sensorDelayUs }.distinctUntilChanged()
    ) { sensor, delayUs ->
        Pair(sensor, delayUs)
    }.flatMapLatest { (sensor, delayUs) ->
        if (sensor == null) {
            flowOf(SensorLiveReading())
        } else {
            hardwareMonitor.observeSensor(sensor, delayUs)
        }
    }

    val uiState: StateFlow<SensorsUiState> = combine(
        selectedCategoryFlow,
        searchQueryFlow,
        inspectedSensorFlow,
        liveReadingFlow
    ) { category, query, inspected, liveReading ->
        val normalizedQuery = query.trim().lowercase()
        val filtered = inventory.filter { descriptor ->
            val matchesCategory = category == SensorCategory.ALL || descriptor.category == category
            val matchesQuery = normalizedQuery.isEmpty() ||
                descriptor.name.lowercase().contains(normalizedQuery) ||
                descriptor.vendor.lowercase().contains(normalizedQuery) ||
                descriptor.typeLabel.lowercase().contains(normalizedQuery)
            matchesCategory && matchesQuery
        }

        SensorsUiState(
            allSensors = inventory,
            filteredSensors = filtered,
            categoryCounts = categoryCounts,
            selectedCategory = category,
            searchQuery = query,
            inspectedSensor = inspected,
            liveReading = liveReading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SensorsUiState(
            allSensors = inventory,
            filteredSensors = inventory,
            categoryCounts = categoryCounts
        )
    )

    fun selectCategory(category: SensorCategory) {
        selectedCategoryFlow.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun inspectSensor(sensor: SensorDescriptor) {
        inspectedSensorFlow.value = sensor
    }

    fun closeInspector() {
        inspectedSensorFlow.value = null
    }
}
