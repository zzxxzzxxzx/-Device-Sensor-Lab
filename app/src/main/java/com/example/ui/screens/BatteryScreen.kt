package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BatteryHealth
import com.example.data.BatteryStatus
import com.example.data.PowerSource
import com.example.ui.components.LabCard
import com.example.ui.components.LivePowerLineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LabMonoTypography
import com.example.ui.theme.LocalLabColors
import com.example.ui.viewmodel.BatteryUiState
import com.example.ui.viewmodel.PowerChartMetric
import java.util.Locale

@Composable
fun BatteryScreen(
    uiState: BatteryUiState,
    onSelectChartMetric: (PowerChartMetric) -> Unit,
    modifier: Modifier = Modifier
) {
    val labColors = LocalLabColors.current
    val telemetry = uiState.telemetry

    val statusText = when (telemetry.status) {
        BatteryStatus.CHARGING -> stringResource(R.string.battery_status_charging)
        BatteryStatus.DISCHARGING -> stringResource(R.string.battery_status_discharging)
        BatteryStatus.FULL -> stringResource(R.string.battery_status_full)
        BatteryStatus.NOT_CHARGING -> stringResource(R.string.battery_status_not_charging)
        BatteryStatus.UNKNOWN -> stringResource(R.string.battery_status_unknown)
    }

    val statusColor = when (telemetry.status) {
        BatteryStatus.CHARGING, BatteryStatus.FULL -> labColors.good
        BatteryStatus.DISCHARGING -> MaterialTheme.colorScheme.primary
        BatteryStatus.NOT_CHARGING -> labColors.warning
        BatteryStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val tempColor = when {
        telemetry.temperatureCelsius >= 43f -> labColors.critical
        telemetry.temperatureCelsius >= 38f -> labColors.warning
        else -> labColors.good
    }

    val healthLabel = when (telemetry.health) {
        BatteryHealth.GOOD -> "Good"
        BatteryHealth.OVERHEAT -> "Overheat"
        BatteryHealth.DEAD -> "Dead"
        BatteryHealth.OVER_VOLTAGE -> "Over Voltage"
        BatteryHealth.COLD -> "Cold"
        BatteryHealth.UNSPECIFIED_FAILURE -> "Failure"
        BatteryHealth.UNKNOWN -> "Unknown"
    }

    val healthColor = when (telemetry.health) {
        BatteryHealth.GOOD -> labColors.good
        BatteryHealth.OVERHEAT, BatteryHealth.DEAD, BatteryHealth.UNSPECIFIED_FAILURE -> labColors.critical
        BatteryHealth.OVER_VOLTAGE, BatteryHealth.COLD -> labColors.warning
        BatteryHealth.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val powerSourceLabel = when (telemetry.powerSource) {
        PowerSource.AC -> "AC Adapter"
        PowerSource.USB -> "USB"
        PowerSource.WIRELESS -> "Wireless"
        PowerSource.DOCK -> "Dock"
        PowerSource.BATTERY -> "Battery"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("battery_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Live Wattage & Charge Card
            item(key = "battery_hero") {
                LabCard(modifier = Modifier.testTag("battery_hero_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.label_wattage),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val wattageText = if (telemetry.isCurrentSensorSupported) {
                                String.format(Locale.US, "%+.2f W", telemetry.wattageWatts)
                            } else {
                                "N/A"
                            }
                            Text(
                                text = wattageText,
                                style = LabMonoTypography.heroReadout,
                                color = if (telemetry.isCharging) labColors.good else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("battery_wattage_value")
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            StatusPill(
                                label = statusText.uppercase(Locale.US),
                                color = statusColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (telemetry.isCharging) {
                                        Icons.Filled.BatteryChargingFull
                                    } else {
                                        Icons.Filled.BatteryFull
                                    },
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${telemetry.levelPercent}%",
                                    style = LabMonoTypography.metricLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val levelFraction by animateFloatAsState(
                        targetValue = (telemetry.levelPercent / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 350),
                        label = "battery_level_bar"
                    )
                    val barColor = when {
                        telemetry.isCharging -> labColors.good
                        telemetry.levelPercent <= 15 -> labColors.critical
                        telemetry.levelPercent <= 30 -> labColors.warning
                        else -> MaterialTheme.colorScheme.primary
                    }

                    LinearProgressIndicator(
                        progress = { levelFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            // Live Telemetry 2-Column Metric Grid
            item(key = "battery_metrics_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryMetricTile(
                            icon = Icons.Filled.Bolt,
                            label = stringResource(R.string.label_current),
                            value = if (telemetry.isCurrentSensorSupported) {
                                String.format(Locale.US, "%+.0f mA", telemetry.currentMa)
                            } else {
                                "N/A"
                            },
                            accentColor = if (telemetry.isCharging) labColors.good else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            icon = Icons.Filled.ElectricMeter,
                            label = stringResource(R.string.label_voltage),
                            value = String.format(Locale.US, "%.3f V", telemetry.voltageVolts),
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryMetricTile(
                            icon = Icons.Filled.DeviceThermostat,
                            label = stringResource(R.string.label_temperature),
                            value = uiState.temperatureUnit.format(telemetry.temperatureCelsius),
                            accentColor = tempColor,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            icon = Icons.Filled.Power,
                            label = stringResource(R.string.label_power_source),
                            value = powerSourceLabel,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            useMonospace = false,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryMetricTile(
                            icon = Icons.Filled.HealthAndSafety,
                            label = stringResource(R.string.label_health),
                            value = "$healthLabel • ${telemetry.technology}",
                            accentColor = healthColor,
                            useMonospace = false,
                            modifier = Modifier.weight(1f)
                        )

                        // Android 14+ Cycle Count (only shown when supported & >= 0)
                        if (telemetry.cycleCount != null) {
                            TelemetryMetricTile(
                                icon = Icons.Filled.Loop,
                                label = stringResource(R.string.label_cycle_count),
                                value = "${telemetry.cycleCount}",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Live Power Chart Card
            item(key = "power_chart") {
                LabCard(modifier = Modifier.testTag("battery_power_chart_card")) {
                    SectionHeader(
                        title = stringResource(R.string.section_power_chart),
                        icon = Icons.Filled.ShowChart,
                        trailingBadge = "${uiState.history.size}/60"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = uiState.chartMetric == PowerChartMetric.WATTS,
                            onClick = { onSelectChartMetric(PowerChartMetric.WATTS) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("chart_toggle_watts")
                        ) {
                            Text(stringResource(R.string.chart_mode_watts))
                        }
                        SegmentedButton(
                            selected = uiState.chartMetric == PowerChartMetric.CURRENT_MA,
                            onClick = { onSelectChartMetric(PowerChartMetric.CURRENT_MA) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("chart_toggle_current")
                        ) {
                            Text(stringResource(R.string.chart_mode_current))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val series = uiState.history.map { sample ->
                        when (uiState.chartMetric) {
                            PowerChartMetric.WATTS -> sample.wattageWatts
                            PowerChartMetric.CURRENT_MA -> sample.currentMa
                        }
                    }
                    val unitSuffix = when (uiState.chartMetric) {
                        PowerChartMetric.WATTS -> "W"
                        PowerChartMetric.CURRENT_MA -> "mA"
                    }

                    LivePowerLineChart(
                        values = series,
                        unitSuffix = unitSuffix,
                        minValue = uiState.minValue,
                        avgValue = uiState.avgValue,
                        maxValue = uiState.maxValue,
                        lineColor = if (telemetry.isCharging) labColors.good else labColors.chartLine
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    useMonospace: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LocalLabColors.current.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = if (useMonospace) LabMonoTypography.metricMedium else MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
