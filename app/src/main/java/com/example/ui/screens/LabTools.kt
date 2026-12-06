package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.HapticPattern
import com.example.data.StereoChannel
import com.example.hardware.HapticsController
import com.example.hardware.StereoAudioEngine
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LabMonoTypography
import com.example.ui.theme.LocalLabColors
import com.example.ui.theme.MultiTouchPointerColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private data class ActivePointerState(
    val id: Long,
    val position: Offset,
    val colorIndex: Int
)

/**
 * 1. Multi-Touch Tester: Fullscreen Canvas tracking all simultaneous fingers with
 * distinct colors, pointer IDs, X/Y coordinates, crosshairs, and active touch count.
 */
@Composable
fun MultiTouchTestOverlay(
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val activePointers = remember { mutableStateMapOf<Long, ActivePointerState>() }
    val pointerColorMap = remember { mutableMapOf<Long, Int>() }
    var nextColorIdx by remember { mutableIntStateOf(0) }
    var maxObservedTouches by remember { mutableIntStateOf(0) }
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060A0F))
            .testTag("multitouch_overlay")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            for (change in event.changes) {
                                val idValue = change.id.value
                                if (change.pressed) {
                                    val colorIdx = pointerColorMap.getOrPut(idValue) {
                                        val assigned = nextColorIdx
                                        nextColorIdx++
                                        assigned
                                    }
                                    activePointers[idValue] = ActivePointerState(
                                        id = idValue,
                                        position = change.position,
                                        colorIndex = colorIdx
                                    )
                                } else {
                                    activePointers.remove(idValue)
                                    pointerColorMap.remove(idValue)
                                }
                                change.consume()
                            }
                            if (activePointers.size > maxObservedTouches) {
                                maxObservedTouches = activePointers.size
                            }
                        }
                    }
                }
        ) {
            // Subtle technical calibration grid
            val gridStep = 48.dp.toPx()
            val gridColor = Color(0xFF15202B)
            var x = 0f
            while (x <= size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += gridStep
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += gridStep
            }

            // Draw each active finger touch
            activePointers.values.forEach { pointer ->
                val color = MultiTouchPointerColors[pointer.colorIndex % MultiTouchPointerColors.size]
                val pos = pointer.position

                // Full-screen crosshair axes
                drawLine(
                    color = color.copy(alpha = 0.35f),
                    start = Offset(0f, pos.y),
                    end = Offset(size.width, pos.y),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = color.copy(alpha = 0.35f),
                    start = Offset(pos.x, 0f),
                    end = Offset(pos.x, size.height),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Outer ring & inner touch disc
                drawCircle(
                    color = color.copy(alpha = 0.18f),
                    radius = 52.dp.toPx(),
                    center = pos
                )
                drawCircle(
                    color = color,
                    radius = 44.dp.toPx(),
                    center = pos,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawCircle(
                    color = color,
                    radius = 9.dp.toPx(),
                    center = pos
                )

                // Pointer ID & X/Y coordinates label
                val label = "ID #${pointer.id}  (${pos.x.toInt()}, ${pos.y.toInt()})"
                val textResult = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        color = color,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                val labelX = (pos.x - textResult.size.width / 2f)
                    .coerceIn(12f, (size.width - textResult.size.width - 12f).coerceAtLeast(12f))
                val labelY = (pos.y - 68.dp.toPx())
                    .coerceIn(80.dp.toPx(), (size.height - textResult.size.height - 16f).coerceAtLeast(80.dp.toPx()))
                drawText(
                    textLayoutResult = textResult,
                    topLeft = Offset(labelX, labelY)
                )
            }
        }

        // Top HUD (Active Touch Count + Exit Button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF101820),
                border = BorderStroke(1.dp, Color(0xFF263849))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.multitouch_active_points)}: ",
                        style = LabMonoTypography.badge,
                        color = Color(0xFF9AA9B8)
                    )
                    Text(
                        text = "${activePointers.size}",
                        style = LabMonoTypography.metricMedium,
                        color = Color(0xFF00E5FF)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "MAX: $maxObservedTouches",
                        style = LabMonoTypography.badge,
                        color = Color(0xFF66BB6A)
                    )
                }
            }

            Surface(
                onClick = onExit,
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1C2630),
                border = BorderStroke(1.dp, Color(0xFF3A4B5C)),
                modifier = Modifier.testTag("multitouch_exit_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_exit),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_exit),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }

        // Center prompt when no fingers are touching
        if (activePointers.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.multitouch_instruction),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFE0ECF5)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.multitouch_exit_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF8396A8)
                )
            }
        }
    }
}

private enum class DisplayTestStep(val label: String, val solidColor: Color?) {
    RED("PURE RED (#FF0000)", Color(0xFFFF0000)),
    GREEN("PURE GREEN (#00FF00)", Color(0xFF00FF00)),
    BLUE("PURE BLUE (#0000FF)", Color(0xFF0000FF)),
    WHITE("PURE WHITE (#FFFFFF)", Color(0xFFFFFFFF)),
    BLACK("PURE BLACK (#000000)", Color(0xFF000000)),
    GRAY_GRADIENT("GRAYSCALE GRADIENT", null)
}

/**
 * 2. Display & Dead Pixel Test: Fullscreen immersive color/gradient cycler hiding system bars
 * via WindowInsetsControllerCompat and restoring them strictly on dispose.
 */
@Composable
fun DisplayPixelTestOverlay(
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val view = LocalView.current
    var stepIndex by remember { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(true) }
    val currentStep = DisplayTestStep.entries[stepIndex % DisplayTestStep.entries.size]

    // Immersive fullscreen bar management
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Auto-hide transient HUD after 2 seconds so dead-pixel inspection is 100% unobstructed
    LaunchedEffect(stepIndex) {
        showHint = true
        delay(2_000L)
        showHint = false
    }

    val backgroundModifier = if (currentStep.solidColor != null) {
        Modifier.background(currentStep.solidColor)
    } else {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(Color.Black, Color(0xFF808080), Color.White)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(backgroundModifier)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        stepIndex = (stepIndex + 1) % DisplayTestStep.entries.size
                    },
                    onLongPress = {
                        onExit()
                    }
                )
            }
            .testTag("display_pixel_test_overlay")
    ) {
        AnimatedVisibility(
            visible = showHint,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(400)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC0D1117),
                border = BorderStroke(1.dp, Color(0x44FFFFFF))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${stepIndex + 1}/${DisplayTestStep.entries.size} • ${currentStep.label}",
                        style = LabMonoTypography.badge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.display_test_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0D8E0)
                    )
                }
            }
        }
    }
}

/**
 * 3. Haptics & Vibration Test Modal Sheet using VibratorManager (API 31+) with API 26-30 fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HapticsTestSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val controller = remember(context) { HapticsController(context) }
    val labColors = LocalLabColors.current
    var lastTriggered by remember { mutableStateOf<HapticPattern?>(null) }

    DisposableEffect(controller) {
        onDispose { controller.cancel() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("haptics_test_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Vibration,
                        contentDescription = null,
                        tint = labColors.warning,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.haptics_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    label = if (controller.hasVibrator) "READY" else "NONE",
                    color = if (controller.hasVibrator) labColors.good else labColors.critical
                )
            }

            if (!controller.hasVibrator) {
                Text(
                    text = stringResource(R.string.haptics_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = labColors.critical
                )
            } else {
                Text(
                    text = if (controller.hasAmplitudeControl) {
                        stringResource(R.string.haptics_amplitude_supported)
                    } else {
                        stringResource(R.string.haptics_amplitude_basic)
                    },
                    style = LabMonoTypography.metricSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val patterns = listOf(
                    Triple(HapticPattern.TICK, R.string.haptics_tick, R.string.haptics_tick_desc),
                    Triple(HapticPattern.HEAVY_CLICK, R.string.haptics_heavy_click, R.string.haptics_heavy_click_desc),
                    Triple(HapticPattern.DOUBLE_CLICK, R.string.haptics_double_click, R.string.haptics_double_click_desc),
                    Triple(HapticPattern.ONE_SECOND_PULSE, R.string.haptics_pulse, R.string.haptics_pulse_desc)
                )

                patterns.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (pattern, titleRes, descRes) ->
                            val isLast = lastTriggered == pattern
                            Surface(
                                onClick = {
                                    lastTriggered = pattern
                                    controller.trigger(pattern)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("haptic_btn_${pattern.name.lowercase()}"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (isLast) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isLast) MaterialTheme.colorScheme.primary else labColors.cardBorder
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = stringResource(titleRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(descRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * 4. Audio Stereo Test Modal Sheet generating a pure 440 Hz sine wave via AudioTrack
 * with Left, Right, and Both channel isolation and strict release on exit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioStereoTestSheet(
    onDismiss: () -> Unit
) {
    val engine = remember { StereoAudioEngine(frequencyHz = 440.0) }
    var activeChannel by remember { mutableStateOf(StereoChannel.OFF) }
    val labColors = LocalLabColors.current

    DisposableEffect(engine) {
        onDispose {
            engine.release()
        }
    }

    val statusText = when (activeChannel) {
        StereoChannel.LEFT -> stringResource(R.string.audio_playing_left)
        StereoChannel.RIGHT -> stringResource(R.string.audio_playing_right)
        StereoChannel.BOTH -> stringResource(R.string.audio_playing_both)
        StereoChannel.OFF -> stringResource(R.string.audio_idle)
    }

    ModalBottomSheet(
        onDismissRequest = {
            engine.stop()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("audio_stereo_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = labColors.good,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.audio_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    label = if (activeChannel == StereoChannel.OFF) "IDLE" else "440 Hz",
                    color = if (activeChannel == StereoChannel.OFF) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        labColors.good
                    }
                )
            }

            Text(
                text = stringResource(R.string.audio_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live Stereo Channel Oscilloscope Preview
            StereoWaveformPreview(activeChannel = activeChannel)

            Text(
                text = statusText,
                style = LabMonoTypography.metricSmall,
                color = if (activeChannel == StereoChannel.OFF) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )

            // Left / Both / Right Channel Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChannelActionButton(
                    label = stringResource(R.string.audio_left),
                    selected = activeChannel == StereoChannel.LEFT,
                    testTag = "audio_btn_left",
                    onClick = {
                        activeChannel = StereoChannel.LEFT
                        engine.play(StereoChannel.LEFT)
                    },
                    modifier = Modifier.weight(1f)
                )
                ChannelActionButton(
                    label = stringResource(R.string.audio_both),
                    selected = activeChannel == StereoChannel.BOTH,
                    testTag = "audio_btn_both",
                    onClick = {
                        activeChannel = StereoChannel.BOTH
                        engine.play(StereoChannel.BOTH)
                    },
                    modifier = Modifier.weight(1f)
                )
                ChannelActionButton(
                    label = stringResource(R.string.audio_right),
                    selected = activeChannel == StereoChannel.RIGHT,
                    testTag = "audio_btn_right",
                    onClick = {
                        activeChannel = StereoChannel.RIGHT
                        engine.play(StereoChannel.RIGHT)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = {
                    activeChannel = StereoChannel.OFF
                    engine.stop()
                },
                enabled = activeChannel != StereoChannel.OFF,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("audio_btn_stop")
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.audio_stop))
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ChannelActionButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier
                .height(48.dp)
                .testTag(testTag)
        ) {
            Text(label)
        }
    } else {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier
                .height(48.dp)
                .testTag(testTag),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Text(label)
        }
    }
}

@Composable
private fun StereoWaveformPreview(
    activeChannel: StereoChannel
) {
    val labColors = LocalLabColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "sine_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sine_phase_val"
    )

    val leftActive = activeChannel == StereoChannel.LEFT || activeChannel == StereoChannel.BOTH
    val rightActive = activeChannel == StereoChannel.RIGHT || activeChannel == StereoChannel.BOTH
    val activeColor = MaterialTheme.colorScheme.primary
    val rightColor = labColors.good
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, labColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            val midLeftY = size.height * 0.28f
            val midRightY = size.height * 0.72f
            val amp = size.height * 0.17f

            fun drawChannelWave(centerY: Float, isActive: Boolean, color: Color) {
                val path = Path()
                val steps = 80
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = t * size.width
                    val y = if (isActive) {
                        centerY + sin((t * 6f * PI).toDouble() + phase).toFloat() * amp
                    } else {
                        centerY
                    }
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = if (isActive) color else mutedColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawChannelWave(midLeftY, leftActive, activeColor)
            drawChannelWave(midRightY, rightActive, rightColor)
        }
    }
}
