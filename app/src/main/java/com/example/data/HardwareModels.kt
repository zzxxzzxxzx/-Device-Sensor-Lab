package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class DeviceIdentityInfo(
    val model: String,
    val manufacturer: String,
    val brand: String,
    val device: String,
    val androidVersion: String,
    val apiLevel: Int,
    val securityPatch: String,
    val hardware: String,
    val board: String,
    val supportedAbis: List<String>,
    val cpuCores: Int,
    val uptimeMs: Long
)

@Immutable
data class MemoryInfoSnapshot(
    val usedBytes: Long,
    val availableBytes: Long,
    val totalBytes: Long,
    val lowMemory: Boolean
) {
    val usageFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class StorageInfoSnapshot(
    val usedBytes: Long,
    val freeBytes: Long,
    val totalBytes: Long
) {
    val usageFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class DisplaySpecsInfo(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val densityScale: Float,
    val refreshRateHz: Float,
    val supportedRefreshRatesHz: List<Float>,
    val hdrCapabilities: List<String>,
    val isWideColorGamut: Boolean
)

enum class BatteryStatus {
    CHARGING,
    DISCHARGING,
    FULL,
    NOT_CHARGING,
    UNKNOWN
}

enum class PowerSource {
    AC,
    USB,
    WIRELESS,
    DOCK,
    BATTERY
}

enum class BatteryHealth {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    COLD,
    UNSPECIFIED_FAILURE,
    UNKNOWN
}

@Immutable
data class BatteryTelemetry(
    val levelPercent: Int = 0,
    val status: BatteryStatus = BatteryStatus.UNKNOWN,
    val powerSource: PowerSource = PowerSource.BATTERY,
    val health: BatteryHealth = BatteryHealth.UNKNOWN,
    val voltageVolts: Float = 0f,
    val currentMa: Float = 0f,
    val wattageWatts: Float = 0f,
    val temperatureCelsius: Float = 0f,
    val technology: String = "Unknown",
    val cycleCount: Int? = null,
    val isCurrentSensorSupported: Boolean = true,
    val timestampMs: Long = 0L
) {
    val isCharging: Boolean
        get() = status == BatteryStatus.CHARGING
}

@Immutable
data class PowerSample(
    val wattageWatts: Float,
    val currentMa: Float,
    val timestampMs: Long
)

enum class SensorCategory {
    ALL,
    MOTION,
    ENVIRONMENT,
    POSITION
}

@Immutable
data class SensorDescriptor(
    val id: String,
    val name: String,
    val vendor: String,
    val type: Int,
    val typeLabel: String,
    val category: SensorCategory,
    val powerMa: Float,
    val maxRange: Float,
    val resolution: Float,
    val minDelayUs: Int,
    val isWakeUpSensor: Boolean,
    val isOneShotTrigger: Boolean,
    val unitLabel: String
)

@Immutable
data class SensorLiveReading(
    val values: List<Float> = emptyList(),
    val accuracy: Int = -1,
    val timestampNs: Long = 0L,
    val history: List<List<Float>> = emptyList(),
    val isStreaming: Boolean = false
)

enum class LabTool {
    MULTI_TOUCH,
    DISPLAY_TEST,
    HAPTICS,
    AUDIO_STEREO
}

enum class StereoChannel {
    OFF,
    LEFT,
    RIGHT,
    BOTH
}

enum class HapticPattern {
    TICK,
    HEAVY_CLICK,
    DOUBLE_CLICK,
    ONE_SECOND_PULSE
}
