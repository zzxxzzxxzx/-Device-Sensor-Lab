package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppSettings
import com.example.data.LabTool
import com.example.data.SamplingRate
import com.example.data.TemperatureUnit
import com.example.data.ThemeMode
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.AudioStereoTestSheet
import com.example.ui.screens.BatteryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DisplayPixelTestOverlay
import com.example.ui.screens.HapticsTestSheet
import com.example.ui.screens.LabScreen
import com.example.ui.screens.MultiTouchTestOverlay
import com.example.ui.screens.SensorsScreen
import com.example.ui.theme.LocalLabColors
import com.example.ui.viewmodel.BatteryViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.SensorsViewModel

enum class LabTab(
    val labelRes: Int,
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(
        labelRes = R.string.tab_dashboard,
        titleRes = R.string.title_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_dashboard"
    ),
    BATTERY(
        labelRes = R.string.tab_battery,
        titleRes = R.string.title_battery,
        selectedIcon = Icons.Filled.BatteryChargingFull,
        unselectedIcon = Icons.Outlined.BatteryChargingFull,
        testTag = "nav_tab_battery"
    ),
    SENSORS(
        labelRes = R.string.tab_sensors,
        titleRes = R.string.title_sensors,
        selectedIcon = Icons.Filled.Sensors,
        unselectedIcon = Icons.Outlined.Sensors,
        testTag = "nav_tab_sensors"
    ),
    LAB(
        labelRes = R.string.tab_lab,
        titleRes = R.string.title_lab,
        selectedIcon = Icons.Filled.Science,
        unselectedIcon = Icons.Outlined.Science,
        testTag = "nav_tab_lab"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceLabApp(
    settings: AppSettings,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectSamplingRate: (SamplingRate) -> Unit,
    onSelectTemperatureUnit: (TemperatureUnit) -> Unit,
    dashboardViewModel: DashboardViewModel,
    batteryViewModel: BatteryViewModel,
    sensorsViewModel: SensorsViewModel
) {
    var selectedTab by rememberSaveable { mutableStateOf(LabTab.DASHBOARD) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var activeLabTool by rememberSaveable { mutableStateOf<LabTool?>(null) }

    // Return to Dashboard when pressing Back on secondary tabs
    BackHandler(enabled = selectedTab != LabTab.DASHBOARD && activeLabTool == null) {
        selectedTab = LabTab.DASHBOARD
    }

    val labColors = LocalLabColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(selectedTab.titleRes),
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { showSettingsSheet = true },
                                modifier = Modifier.testTag("top_bar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.action_settings)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        androidx.compose.foundation.layout.Column {
                            HorizontalDivider(color = labColors.cardBorder)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                LabTab.entries.forEach { tab ->
                                    val isSelected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            LabTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (selectedTab) {
                            LabTab.DASHBOARD -> {
                                val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
                                DashboardScreen(uiState = dashboardState)
                            }

                            LabTab.BATTERY -> {
                                val batteryState by batteryViewModel.uiState.collectAsStateWithLifecycle()
                                BatteryScreen(
                                    uiState = batteryState,
                                    onSelectChartMetric = batteryViewModel::setChartMetric
                                )
                            }

                            LabTab.SENSORS -> {
                                val sensorsState by sensorsViewModel.uiState.collectAsStateWithLifecycle()
                                SensorsScreen(
                                    uiState = sensorsState,
                                    onSelectCategory = sensorsViewModel::selectCategory,
                                    onSearchQueryChange = sensorsViewModel::updateSearchQuery,
                                    onInspectSensor = sensorsViewModel::inspectSensor,
                                    onCloseInspector = sensorsViewModel::closeInspector
                                )
                            }

                            LabTab.LAB -> {
                                LabScreen(
                                    onLaunchTool = { tool -> activeLabTool = tool }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Settings Modal Bottom Sheet
        if (showSettingsSheet) {
            SettingsBottomSheet(
                settings = settings,
                onSelectTheme = onSelectTheme,
                onSelectSamplingRate = onSelectSamplingRate,
                onSelectTemperatureUnit = onSelectTemperatureUnit,
                onDismiss = { showSettingsSheet = false }
            )
        }

        // Active Hardware Lab Diagnostic Tool Overlays / Sheets
        when (activeLabTool) {
            LabTool.MULTI_TOUCH -> {
                MultiTouchTestOverlay(onExit = { activeLabTool = null })
            }

            LabTool.DISPLAY_TEST -> {
                DisplayPixelTestOverlay(onExit = { activeLabTool = null })
            }

            LabTool.HAPTICS -> {
                HapticsTestSheet(onDismiss = { activeLabTool = null })
            }

            LabTool.AUDIO_STEREO -> {
                AudioStereoTestSheet(onDismiss = { activeLabTool = null })
            }

            null -> Unit
        }
    }
}
