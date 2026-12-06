package com.example.data

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.view.Display
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class HardwareMonitor(private val context: Context) {

    private val activityManager: ActivityManager? =
        context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

    private val batteryManager: BatteryManager? =
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val displayManager: DisplayManager? =
        context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

    fun getDeviceIdentity(): DeviceIdentityInfo {
        val manufacturer = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        return DeviceIdentityInfo(
            model = Build.MODEL.orEmpty().ifBlank { "Unknown Model" },
            manufacturer = manufacturer.ifBlank { "Unknown" },
            brand = Build.BRAND.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unknown" },
            apiLevel = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "Unavailable" },
            hardware = Build.HARDWARE.orEmpty().ifBlank { "Unknown" },
            board = Build.BOARD.orEmpty().ifBlank { "Unknown" },
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty(),
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            uptimeMs = SystemClock.elapsedRealtime()
        )
    }

    fun readMemoryInfo(): MemoryInfoSnapshot {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val total = memInfo.totalMem.coerceAtLeast(0L)
        val avail = memInfo.availMem.coerceIn(0L, total)
        val used = (total - avail).coerceAtLeast(0L)
        return MemoryInfoSnapshot(
            usedBytes = used,
            availableBytes = avail,
            totalBytes = total,
            lowMemory = memInfo.lowMemory
        )
    }

    fun readStorageInfo(): StorageInfoSnapshot {
        return runCatching {
            val statFs = StatFs(Environment.getDataDirectory().path)
            val total = statFs.totalBytes.coerceAtLeast(0L)
            val free = statFs.availableBytes.coerceIn(0L, total)
            val used = (total - free).coerceAtLeast(0L)
            StorageInfoSnapshot(
                usedBytes = used,
                freeBytes = free,
                totalBytes = total
            )
        }.getOrElse {
            StorageInfoSnapshot(usedBytes = 0L, freeBytes = 0L, totalBytes = 0L)
        }
    }

    fun getDisplaySpecs(): DisplaySpecsInfo {
        val metrics = context.resources.displayMetrics
        val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)

        val activeMode = defaultDisplay?.mode
        val widthPx = activeMode?.physicalWidth ?: metrics.widthPixels
        val heightPx = activeMode?.physicalHeight ?: metrics.heightPixels
        val refreshRateHz = activeMode?.refreshRate ?: defaultDisplay?.refreshRate ?: 60f

        val supportedRates = defaultDisplay?.supportedModes
            ?.map { it.refreshRate }
            ?.distinctBy { (it * 10f).toInt() }
            ?.sorted()
            ?: listOf(refreshRateHz)

        val hdrList = buildList {
            val capabilities = defaultDisplay?.hdrCapabilities
            @Suppress("DEPRECATION")
            val types = capabilities?.supportedHdrTypes ?: IntArray(0)
            for (type in types) {
                when (type) {
                    Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> add("Dolby Vision")
                    Display.HdrCapabilities.HDR_TYPE_HDR10 -> add("HDR10")
                    Display.HdrCapabilities.HDR_TYPE_HLG -> add("HLG")
                    else -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            type == Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS
                        ) {
                            add("HDR10+")
                        }
                    }
                }
            }
        }.distinct()

        val isWideColor = defaultDisplay?.isWideColorGamut ?: false

        return DisplaySpecsInfo(
            widthPx = widthPx,
            heightPx = heightPx,
            densityDpi = metrics.densityDpi,
            densityScale = metrics.density,
            refreshRateHz = refreshRateHz,
            supportedRefreshRatesHz = supportedRates,
            hdrCapabilities = hdrList,
            isWideColorGamut = isWideColor
        )
    }

    data class SystemResourceTick(
        val memory: MemoryInfoSnapshot,
        val storage: StorageInfoSnapshot,
        val uptimeMs: Long
    )

    fun observeSystemResources(intervalMs: Long): Flow<SystemResourceTick> = flow {
        val safeInterval = intervalMs.coerceAtLeast(250L)
        while (true) {
            emit(
                SystemResourceTick(
                    memory = readMemoryInfo(),
                    storage = readStorageInfo(),
                    uptimeMs = SystemClock.elapsedRealtime()
                )
            )
            delay(safeInterval)
        }
    }

    /**
     * Combines BroadcastReceiver for ACTION_BATTERY_CHANGED with periodic BatteryManager polling.
     * Normalizes OEM quirks for microamperes vs milliamperes and sign conventions.
     */
    fun observeBatteryTelemetry(intervalMs: Long): Flow<BatteryTelemetry> = callbackFlow {
        val safeInterval = intervalMs.coerceAtLeast(200L)
        var latestIntent: Intent? = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        fun buildSnapshot(intent: Intent?): BatteryTelemetry {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val levelPct = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale).toInt().coerceIn(0, 100)
            } else {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    ?.takeIf { it in 0..100 } ?: 0
            }

            val rawStatus = intent?.getIntExtra(
                BatteryManager.EXTRA_STATUS,
                BatteryManager.BATTERY_STATUS_UNKNOWN
            ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN

            val status = when (rawStatus) {
                BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.CHARGING
                BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.DISCHARGING
                BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.FULL
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryStatus.NOT_CHARGING
                else -> BatteryStatus.UNKNOWN
            }

            val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val powerSource = when {
                (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> PowerSource.AC
                (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> PowerSource.USB
                (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> PowerSource.WIRELESS
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> PowerSource.DOCK
                else -> PowerSource.BATTERY
            }

            val rawHealth = intent?.getIntExtra(
                BatteryManager.EXTRA_HEALTH,
                BatteryManager.BATTERY_HEALTH_UNKNOWN
            ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN

            val health = when (rawHealth) {
                BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
                BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
                BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.UNSPECIFIED_FAILURE
                else -> BatteryHealth.UNKNOWN
            }

            val rawVoltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
            // Handle rare OEM quirk where voltage is reported in microvolts instead of millivolts
            val voltageVolts = when {
                rawVoltageMv <= 0 -> 0f
                rawVoltageMv > 100_000 -> rawVoltageMv / 1_000_000f
                else -> rawVoltageMv / 1000f
            }

            val rawTempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val temperatureCelsius = rawTempTenths / 10f

            val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
                ?.takeIf { it.isNotBlank() } ?: "Li-ion"

            // OEM Current Normalization (µA vs mA & sign conventions)
            val rawNow = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                ?: Int.MIN_VALUE
            val rawAvg = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
                ?: Int.MIN_VALUE

            val rawCurrent = when {
                rawNow != Int.MIN_VALUE && rawNow != 0 -> rawNow
                rawAvg != Int.MIN_VALUE && rawAvg != 0 -> rawAvg
                rawNow != Int.MIN_VALUE -> rawNow
                else -> Int.MIN_VALUE
            }

            val currentSupported = rawCurrent != Int.MIN_VALUE
            val normalizedCurrentMa = if (!currentSupported) {
                0f
            } else {
                normalizeOemCurrentMa(rawCurrent, status)
            }

            val wattageWatts = voltageVolts * (normalizedCurrentMa / 1000f)

            // Android 14+ (API 34+) Battery Cycle Count via public EXTRA_CYCLE_COUNT
            val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val rawCycles = intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
                if (rawCycles >= 0) rawCycles else null
            } else {
                null
            }

            return BatteryTelemetry(
                levelPercent = levelPct,
                status = status,
                powerSource = powerSource,
                health = health,
                voltageVolts = voltageVolts,
                currentMa = normalizedCurrentMa,
                wattageWatts = wattageWatts,
                temperatureCelsius = temperatureCelsius,
                technology = technology,
                cycleCount = cycleCount,
                isCurrentSensorSupported = currentSupported,
                timestampMs = System.currentTimeMillis()
            )
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent != null) {
                    latestIntent = intent
                    trySend(buildSnapshot(intent))
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        // Emit immediate sticky snapshot
        trySend(buildSnapshot(latestIntent))

        // Periodic polling for live current/wattage updates between broadcast ticks
        val pollJob = launch {
            while (isActive) {
                delay(safeInterval)
                trySend(buildSnapshot(latestIntent))
            }
        }

        awaitClose {
            pollJob.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    /**
     * Normalizes OEM quirks for BATTERY_PROPERTY_CURRENT_NOW:
     * 1. Many devices report microamperes (µA), while certain OEMs return milliamperes (mA).
     * 2. Sign polarity differs across vendors (AOSP positive = charging, others invert).
     */
    private fun normalizeOemCurrentMa(rawCurrent: Int, status: BatteryStatus): Float {
        if (rawCurrent == 0) return 0f
        val absRaw = abs(rawCurrent.toLong())
        val magnitudeMa = if (absRaw > 15_000L) {
            absRaw / 1000f
        } else {
            absRaw.toFloat()
        }
        return when (status) {
            BatteryStatus.CHARGING -> magnitudeMa
            BatteryStatus.DISCHARGING, BatteryStatus.NOT_CHARGING -> -magnitudeMa
            BatteryStatus.FULL -> if (magnitudeMa < 5f) 0f else magnitudeMa
            BatteryStatus.UNKNOWN -> if (rawCurrent >= 0) magnitudeMa else -magnitudeMa
        }
    }

    fun getSensorInventory(): List<SensorDescriptor> {
        val sensors = sensorManager?.getSensorList(Sensor.TYPE_ALL).orEmpty()
        return sensors.mapIndexed { index, sensor ->
            val category = classifySensorCategory(sensor.type)
            SensorDescriptor(
                id = "${sensor.type}_${index}_${sensor.name}",
                name = sensor.name.orEmpty().ifBlank { "Unnamed Sensor" },
                vendor = sensor.vendor.orEmpty().ifBlank { "Unknown Vendor" },
                type = sensor.type,
                typeLabel = sensorTypeLabel(sensor),
                category = category,
                powerMa = sensor.power.coerceAtLeast(0f),
                maxRange = sensor.maximumRange,
                resolution = sensor.resolution,
                minDelayUs = sensor.minDelay,
                isWakeUpSensor = sensor.isWakeUpSensor,
                isOneShotTrigger = sensor.reportingMode == Sensor.REPORTING_MODE_ONE_SHOT,
                unitLabel = sensorUnitLabel(sensor.type)
            )
        }.sortedWith(compareBy<SensorDescriptor> { it.category.ordinal }.thenBy { it.name })
    }

    fun observeSensor(
        descriptor: SensorDescriptor,
        samplingPeriodUs: Int
    ): Flow<SensorLiveReading> = callbackFlow {
        val manager = sensorManager
        if (manager == null) {
            trySend(SensorLiveReading(isStreaming = false))
            awaitClose { }
            return@callbackFlow
        }

        val targetSensor = manager.getSensorList(descriptor.type)
            .firstOrNull { it.name == descriptor.name && it.vendor == descriptor.vendor }
            ?: manager.getDefaultSensor(descriptor.type)

        if (targetSensor == null || descriptor.isOneShotTrigger) {
            trySend(SensorLiveReading(isStreaming = false))
            awaitClose { }
            return@callbackFlow
        }

        val maxHistory = 60
        val historyBuffer = ArrayDeque<List<Float>>(maxHistory + 1)
        var lastEmitMs = 0L
        val minEmitIntervalMs = when (samplingPeriodUs) {
            SensorManager.SENSOR_DELAY_FASTEST -> 33L
            SensorManager.SENSOR_DELAY_GAME -> 50L
            else -> 80L
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val nowMs = SystemClock.elapsedRealtime()
                if (nowMs - lastEmitMs < minEmitIntervalMs && historyBuffer.isNotEmpty()) return
                lastEmitMs = nowMs

                val sample = event.values.map { if (it.isFinite()) it else 0f }
                if (historyBuffer.size >= maxHistory) {
                    historyBuffer.removeFirst()
                }
                historyBuffer.addLast(sample)

                trySend(
                    SensorLiveReading(
                        values = sample,
                        accuracy = event.accuracy,
                        timestampNs = event.timestamp,
                        history = historyBuffer.toList(),
                        isStreaming = true
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                val latestValues = historyBuffer.lastOrNull().orEmpty()
                if (latestValues.isNotEmpty()) {
                    trySend(
                        SensorLiveReading(
                            values = latestValues,
                            accuracy = accuracy,
                            timestampNs = SystemClock.elapsedRealtimeNanos(),
                            history = historyBuffer.toList(),
                            isStreaming = true
                        )
                    )
                }
            }
        }

        val registered = runCatching {
            manager.registerListener(listener, targetSensor, samplingPeriodUs)
        }.getOrDefault(false)

        trySend(SensorLiveReading(isStreaming = registered))

        awaitClose {
            runCatching { manager.unregisterListener(listener) }
        }
    }

    private fun classifySensorCategory(type: Int): SensorCategory {
        return when (type) {
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_ACCELEROMETER_UNCALIBRATED,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_GYROSCOPE_UNCALIBRATED,
            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_LINEAR_ACCELERATION,
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_SIGNIFICANT_MOTION,
            Sensor.TYPE_STEP_COUNTER,
            Sensor.TYPE_STEP_DETECTOR,
            Sensor.TYPE_MOTION_DETECT,
            Sensor.TYPE_STATIONARY_DETECT -> SensorCategory.MOTION

            Sensor.TYPE_AMBIENT_TEMPERATURE,
            Sensor.TYPE_LIGHT,
            Sensor.TYPE_PRESSURE,
            Sensor.TYPE_RELATIVE_HUMIDITY -> SensorCategory.ENVIRONMENT

            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED,
            Sensor.TYPE_GAME_ROTATION_VECTOR,
            Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR,
            Sensor.TYPE_PROXIMITY,
            Sensor.TYPE_POSE_6DOF,
            Sensor.TYPE_HINGE_ANGLE -> SensorCategory.POSITION

            else -> SensorCategory.MOTION
        }
    }

    private fun sensorTypeLabel(sensor: Sensor): String {
        return when (sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
            Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "Accelerometer (Uncal)"
            Sensor.TYPE_GYROSCOPE -> "Gyroscope"
            Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "Gyroscope (Uncal)"
            Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "Magnetometer (Uncal)"
            Sensor.TYPE_GRAVITY -> "Gravity"
            Sensor.TYPE_LINEAR_ACCELERATION -> "Linear Acceleration"
            Sensor.TYPE_ROTATION_VECTOR -> "Rotation Vector"
            Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game Rotation Vector"
            Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Geomagnetic Rotation"
            Sensor.TYPE_LIGHT -> "Ambient Light"
            Sensor.TYPE_PROXIMITY -> "Proximity"
            Sensor.TYPE_PRESSURE -> "Barometer"
            Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient Temperature"
            Sensor.TYPE_RELATIVE_HUMIDITY -> "Relative Humidity"
            Sensor.TYPE_STEP_COUNTER -> "Step Counter"
            Sensor.TYPE_STEP_DETECTOR -> "Step Detector"
            Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant Motion"
            Sensor.TYPE_HEART_RATE -> "Heart Rate"
            Sensor.TYPE_HINGE_ANGLE -> "Hinge Angle"
            else -> sensor.stringType
                ?.substringAfterLast('.')
                ?.replace('_', ' ')
                ?.split(' ')
                ?.joinToString(" ") { word ->
                    word.lowercase().replaceFirstChar { it.uppercase() }
                }
                ?.ifBlank { "Type ${sensor.type}" }
                ?: "Type ${sensor.type}"
        }
    }

    private fun sensorUnitLabel(type: Int): String {
        return when (type) {
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_ACCELEROMETER_UNCALIBRATED,
            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_LINEAR_ACCELERATION -> "m/s²"
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "rad/s"
            Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "µT"
            Sensor.TYPE_LIGHT -> "lx"
            Sensor.TYPE_PRESSURE -> "hPa"
            Sensor.TYPE_PROXIMITY -> "cm"
            Sensor.TYPE_AMBIENT_TEMPERATURE -> "°C"
            Sensor.TYPE_RELATIVE_HUMIDITY -> "%"
            Sensor.TYPE_STEP_COUNTER -> "steps"
            Sensor.TYPE_HINGE_ANGLE -> "deg"
            else -> "units"
        }
    }
}
