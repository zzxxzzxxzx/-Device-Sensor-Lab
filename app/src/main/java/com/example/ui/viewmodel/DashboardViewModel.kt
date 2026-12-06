package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceIdentityInfo
import com.example.data.DisplaySpecsInfo
import com.example.data.HardwareMonitor
import com.example.data.MemoryInfoSnapshot
import com.example.data.SettingsRepository
import com.example.data.StorageInfoSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@Immutable
data class DashboardUiState(
    val identity: DeviceIdentityInfo,
    val memory: MemoryInfoSnapshot,
    val storage: StorageInfoSnapshot,
    val display: DisplaySpecsInfo
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val hardwareMonitor: HardwareMonitor,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val initialIdentity = hardwareMonitor.getDeviceIdentity()
    private val initialMemory = hardwareMonitor.readMemoryInfo()
    private val initialStorage = hardwareMonitor.readStorageInfo()
    private val initialDisplay = hardwareMonitor.getDisplaySpecs()

    val uiState: StateFlow<DashboardUiState> = settingsRepository.settingsFlow
        .map { it.samplingRate.pollIntervalMs }
        .distinctUntilChanged()
        .flatMapLatest { intervalMs ->
            hardwareMonitor.observeSystemResources(intervalMs)
        }
        .map { tick ->
            DashboardUiState(
                identity = initialIdentity.copy(uptimeMs = tick.uptimeMs),
                memory = tick.memory,
                storage = tick.storage,
                display = hardwareMonitor.getDisplaySpecs()
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DashboardUiState(
                identity = initialIdentity,
                memory = initialMemory,
                storage = initialStorage,
                display = initialDisplay
            )
        )
}
