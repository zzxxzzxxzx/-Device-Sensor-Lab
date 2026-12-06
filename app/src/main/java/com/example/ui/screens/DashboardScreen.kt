package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ScreenSearchDesktop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LabCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBytesGb
import com.example.ui.components.formatUptime
import com.example.ui.theme.LabMonoTypography
import com.example.ui.theme.LocalLabColors
import com.example.ui.viewmodel.DashboardUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    modifier: Modifier = Modifier
) {
    val labColors = LocalLabColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Device Identity Card
            item(key = "device_identity") {
                LabCard(modifier = Modifier.testTag("device_identity_card")) {
                    SectionHeader(
                        title = stringResource(R.string.section_device_identity),
                        icon = Icons.Filled.PhoneAndroid,
                        trailingBadge = "API ${uiState.identity.apiLevel}"
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Model & Manufacturer Hero
                    Text(
                        text = uiState.identity.model,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${uiState.identity.manufacturer} • ${uiState.identity.device}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = labColors.cardBorder)
                    Spacer(modifier = Modifier.height(8.dp))

                    SpecRow(
                        label = stringResource(R.string.label_android_version),
                        value = "Android ${uiState.identity.androidVersion}"
                    )
                    SpecRow(
                        label = stringResource(R.string.label_security_patch),
                        value = uiState.identity.securityPatch
                    )
                    SpecRow(
                        label = stringResource(R.string.label_hardware_board),
                        value = "${uiState.identity.hardware} / ${uiState.identity.board}"
                    )
                    SpecRow(
                        label = stringResource(R.string.label_cpu_cores),
                        value = "${uiState.identity.cpuCores} cores"
                    )
                    SpecRow(
                        label = stringResource(R.string.label_system_uptime),
                        value = formatUptime(uiState.identity.uptimeMs),
                        valueColor = MaterialTheme.colorScheme.primary
                    )

                    if (uiState.identity.supportedAbis.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.label_supported_abis),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.identity.supportedAbis.forEach { abi ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, labColors.cardBorder)
                                ) {
                                    Text(
                                        text = abi,
                                        style = LabMonoTypography.badge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Live Memory & Storage Card
            item(key = "memory_storage") {
                LabCard(modifier = Modifier.testTag("memory_storage_card")) {
                    SectionHeader(
                        title = stringResource(R.string.section_memory_storage),
                        icon = Icons.Filled.Memory
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    val ramProgress by animateFloatAsState(
                        targetValue = uiState.memory.usageFraction,
                        animationSpec = tween(durationMillis = 350),
                        label = "ram_progress"
                    )
                    val ramPercent = (uiState.memory.usageFraction * 100f).toInt()
                    val ramColor = when {
                        uiState.memory.lowMemory || ramPercent >= 90 -> labColors.critical
                        ramPercent >= 78 -> labColors.warning
                        else -> MaterialTheme.colorScheme.primary
                    }

                    ResourceProgressBlock(
                        title = stringResource(R.string.label_ram),
                        percent = ramPercent,
                        progress = ramProgress,
                        indicatorColor = ramColor,
                        col1Label = stringResource(R.string.label_used),
                        col1Value = formatBytesGb(uiState.memory.usedBytes),
                        col2Label = stringResource(R.string.label_available),
                        col2Value = formatBytesGb(uiState.memory.availableBytes),
                        col3Label = stringResource(R.string.label_total),
                        col3Value = formatBytesGb(uiState.memory.totalBytes)
                    )

                    if (uiState.memory.lowMemory) {
                        Spacer(modifier = Modifier.height(8.dp))
                        StatusPill(
                            label = stringResource(R.string.label_low_memory_warning),
                            color = labColors.critical
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = labColors.cardBorder)
                    Spacer(modifier = Modifier.height(16.dp))

                    val storageProgress by animateFloatAsState(
                        targetValue = uiState.storage.usageFraction,
                        animationSpec = tween(durationMillis = 350),
                        label = "storage_progress"
                    )
                    val storagePercent = (uiState.storage.usageFraction * 100f).toInt()
                    val storageColor = when {
                        storagePercent >= 92 -> labColors.critical
                        storagePercent >= 80 -> labColors.warning
                        else -> MaterialTheme.colorScheme.secondary
                    }

                    ResourceProgressBlock(
                        title = stringResource(R.string.label_internal_storage),
                        percent = storagePercent,
                        progress = storageProgress,
                        indicatorColor = storageColor,
                        col1Label = stringResource(R.string.label_used),
                        col1Value = formatBytesGb(uiState.storage.usedBytes),
                        col2Label = stringResource(R.string.label_free),
                        col2Value = formatBytesGb(uiState.storage.freeBytes),
                        col3Label = stringResource(R.string.label_total),
                        col3Value = formatBytesGb(uiState.storage.totalBytes)
                    )
                }
            }

            // 3. Display Specifications Card
            item(key = "display_specs") {
                LabCard(modifier = Modifier.testTag("display_specs_card")) {
                    val hzLabel = String.format(Locale.US, "%.0f Hz", uiState.display.refreshRateHz)
                    SectionHeader(
                        title = stringResource(R.string.section_display_specs),
                        icon = Icons.Filled.ScreenSearchDesktop,
                        trailingBadge = hzLabel
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SpecRow(
                        label = stringResource(R.string.label_resolution),
                        value = "${uiState.display.widthPx} × ${uiState.display.heightPx} px"
                    )
                    SpecRow(
                        label = stringResource(R.string.label_density),
                        value = String.format(
                            Locale.US,
                            "%d dpi (%.2fx)",
                            uiState.display.densityDpi,
                            uiState.display.densityScale
                        )
                    )
                    SpecRow(
                        label = stringResource(R.string.label_refresh_rate),
                        value = uiState.display.supportedRefreshRatesHz.joinToString(" / ") {
                            String.format(Locale.US, "%.0f Hz", it)
                        }
                    )
                    SpecRow(
                        label = stringResource(R.string.label_wide_color_gamut),
                        value = if (uiState.display.isWideColorGamut) {
                            stringResource(R.string.value_supported)
                        } else {
                            stringResource(R.string.value_standard_srgb)
                        },
                        useMonospace = false,
                        valueColor = if (uiState.display.isWideColorGamut) {
                            labColors.good
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.label_hdr_capabilities),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (uiState.display.hdrCapabilities.isEmpty()) {
                        Text(
                            text = stringResource(R.string.value_none),
                            style = LabMonoTypography.metricSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.display.hdrCapabilities.forEach { hdr ->
                                StatusPill(label = hdr, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceProgressBlock(
    title: String,
    percent: Int,
    progress: Float,
    indicatorColor: Color,
    col1Label: String,
    col1Value: String,
    col2Label: String,
    col2Value: String,
    col3Label: String,
    col3Value: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$percent%",
                style = LabMonoTypography.metricMedium,
                color = indicatorColor
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = indicatorColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MiniStatColumn(label = col1Label, value = col1Value, alignment = Alignment.Start)
            MiniStatColumn(label = col2Label, value = col2Value, alignment = Alignment.CenterHorizontally)
            MiniStatColumn(label = col3Label, value = col3Value, alignment = Alignment.End)
        }
    }
}

@Composable
private fun MiniStatColumn(
    label: String,
    value: String,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = LabMonoTypography.metricSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
