package com.example.ui.screens

import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SensorCategory
import com.example.data.SensorDescriptor
import com.example.data.SensorLiveReading
import com.example.ui.components.SensorWaveformChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.AxisExtraColor
import com.example.ui.theme.LabMonoTypography
import com.example.ui.theme.LocalLabColors
import com.example.ui.viewmodel.SensorsUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SensorsScreen(
    uiState: SensorsUiState,
    onSelectCategory: (SensorCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onInspectSensor: (SensorDescriptor) -> Unit,
    onCloseInspector: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Search & Filter Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sensors_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.sensors_search_hint),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("sensors_clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SensorCategory.entries, key = { it.name }) { category ->
                        val count = uiState.categoryCounts[category] ?: 0
                        val label = when (category) {
                            SensorCategory.ALL -> stringResource(R.string.filter_all)
                            SensorCategory.MOTION -> stringResource(R.string.filter_motion)
                            SensorCategory.ENVIRONMENT -> stringResource(R.string.filter_environment)
                            SensorCategory.POSITION -> stringResource(R.string.filter_position)
                        }
                        FilterChip(
                            selected = uiState.selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            label = {
                                Text("$label ($count)")
                            },
                            modifier = Modifier.testTag("sensor_filter_${category.name.lowercase()}")
                        )
                    }
                }
            }

            // Sensor List
            if (uiState.filteredSensors.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Sensors,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.sensors_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.sensors_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("sensors_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.filteredSensors, key = { it.id }) { sensor ->
                        SensorInventoryCard(
                            sensor = sensor,
                            onClick = { onInspectSensor(sensor) }
                        )
                    }
                }
            }
        }
    }

    // Live Sensor Inspector Bottom Sheet
    val activeSensor = uiState.inspectedSensor
    if (activeSensor != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseInspector,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            SensorInspectorSheetContent(
                sensor = activeSensor,
                reading = uiState.liveReading,
                onClose = onCloseInspector
            )
        }
    }
}

@Composable
private fun SensorInventoryCard(
    sensor: SensorDescriptor,
    onClick: () -> Unit
) {
    val labColors = LocalLabColors.current
    val categoryIcon = when (sensor.category) {
        SensorCategory.MOTION -> Icons.Filled.Speed
        SensorCategory.ENVIRONMENT -> Icons.Filled.Thermostat
        SensorCategory.POSITION -> Icons.Filled.Explore
        SensorCategory.ALL -> Icons.Filled.Sensors
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("sensor_card_${sensor.type}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, labColors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sensor.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${sensor.typeLabel} • ${sensor.vendor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Timeline,
                    contentDescription = stringResource(R.string.sensor_live_inspector),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = labColors.cardBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SensorSpecChip(
                    label = stringResource(R.string.label_power_draw),
                    value = String.format(Locale.US, "%.2f mA", sensor.powerMa)
                )
                SensorSpecChip(
                    label = stringResource(R.string.label_max_range),
                    value = formatSensorFloat(sensor.maxRange)
                )
                SensorSpecChip(
                    label = stringResource(R.string.label_resolution_short),
                    value = formatSensorFloat(sensor.resolution)
                )
            }
        }
    }
}

@Composable
private fun SensorSpecChip(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = LabMonoTypography.metricSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SensorInspectorSheetContent(
    sensor: SensorDescriptor,
    reading: SensorLiveReading,
    onClose: () -> Unit
) {
    val labColors = LocalLabColors.current
    val axisColors = listOf(labColors.axisX, labColors.axisY, labColors.axisZ, AxisExtraColor)
    val axisNames = listOf("X", "Y", "Z", "W")

    val (accuracyLabel, accuracyColor) = when (reading.accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "HIGH" to labColors.good
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "MED" to MaterialTheme.colorScheme.primary
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "LOW" to labColors.warning
        SensorManager.SENSOR_STATUS_UNRELIABLE -> "UNRELIABLE" to labColors.critical
        else -> "LIVE" to MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("sensor_inspector_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sensor.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${sensor.typeLabel} • ${sensor.vendor}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(label = accuracyLabel, color = accuracyColor)
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (sensor.isOneShotTrigger) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, labColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.sensor_one_shot_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            // Live Axis Readouts
            val values = reading.values
            if (values.isNotEmpty()) {
                val displayCount = values.size.coerceAtMost(4)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 0 until displayCount) {
                        val color = axisColors[i % axisColors.size]
                        val axisLabel = if (displayCount == 1) "VALUE" else axisNames[i]
                        AxisReadoutTile(
                            axisLabel = axisLabel,
                            value = String.format(Locale.US, "%+.3f", values[i]),
                            unit = sensor.unitLabel,
                            accentColor = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-Axis Live Canvas Waveform
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, labColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(12.dp)) {
                    SensorWaveformChart(history = reading.history)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Sensor Hardware Specs Footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SensorSpecChip(
                label = stringResource(R.string.label_power_draw),
                value = String.format(Locale.US, "%.2f mA", sensor.powerMa)
            )
            SensorSpecChip(
                label = stringResource(R.string.label_max_range),
                value = "${formatSensorFloat(sensor.maxRange)} ${sensor.unitLabel}"
            )
            SensorSpecChip(
                label = stringResource(R.string.label_resolution_short),
                value = formatSensorFloat(sensor.resolution)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun AxisReadoutTile(
    axisLabel: String,
    value: String,
    unit: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, LocalLabColors.current.cardBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = axisLabel,
                    style = LabMonoTypography.badge,
                    color = accentColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = LabMonoTypography.metricMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatSensorFloat(value: Float): String {
    return when {
        value == 0f -> "0"
        kotlin.math.abs(value) < 0.001f -> String.format(Locale.US, "%.2e", value)
        kotlin.math.abs(value) >= 1000f -> String.format(Locale.US, "%.0f", value)
        else -> String.format(Locale.US, "%.3f", value)
    }
}
