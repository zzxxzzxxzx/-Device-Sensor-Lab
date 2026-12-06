package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.HardwareMonitor
import com.example.data.SettingsRepository
import com.example.ui.DeviceLabApp
import com.example.ui.theme.DeviceLabTheme
import com.example.ui.theme.isThemeDark
import com.example.ui.viewmodel.BatteryViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.SensorsViewModel
import com.example.ui.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var hardwareMonitor: HardwareMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        settingsRepository = SettingsRepository(applicationContext)
        hardwareMonitor = HardwareMonitor(applicationContext)

        val viewModelFactory = LabViewModelFactory(
            settingsRepository = settingsRepository,
            hardwareMonitor = hardwareMonitor
        )

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(factory = viewModelFactory)
            val dashboardViewModel: DashboardViewModel = viewModel(factory = viewModelFactory)
            val batteryViewModel: BatteryViewModel = viewModel(factory = viewModelFactory)
            val sensorsViewModel: SensorsViewModel = viewModel(factory = viewModelFactory)

            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = isThemeDark(settings.themeMode)
            val view = LocalView.current

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }

            DeviceLabTheme(themeMode = settings.themeMode) {
                DeviceLabApp(
                    settings = settings,
                    onSelectTheme = settingsViewModel::setThemeMode,
                    onSelectSamplingRate = settingsViewModel::setSamplingRate,
                    onSelectTemperatureUnit = settingsViewModel::setTemperatureUnit,
                    dashboardViewModel = dashboardViewModel,
                    batteryViewModel = batteryViewModel,
                    sensorsViewModel = sensorsViewModel
                )
            }
        }
    }
}

private class LabViewModelFactory(
    private val settingsRepository: SettingsRepository,
    private val hardwareMonitor: HardwareMonitor
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(settingsRepository) as T
            }
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(hardwareMonitor, settingsRepository) as T
            }
            modelClass.isAssignableFrom(BatteryViewModel::class.java) -> {
                BatteryViewModel(hardwareMonitor, settingsRepository) as T
            }
            modelClass.isAssignableFrom(SensorsViewModel::class.java) -> {
                SensorsViewModel(hardwareMonitor, settingsRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
