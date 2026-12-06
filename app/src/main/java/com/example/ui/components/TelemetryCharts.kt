package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AxisExtraColor
import com.example.ui.theme.LabMonoTypography
import com.example.ui.theme.LocalLabColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Custom Jetpack Compose Canvas real-time line chart plotting up to 60 power/current samples
 * with horizontal grid lines, smooth cubic curve rendering, and Min/Avg/Max badges.
 */
@Composable
fun LivePowerLineChart(
    values: List<Float>,
    unitSuffix: String,
    minValue: Float,
    avgValue: Float,
    maxValue: Float,
    modifier: Modifier = Modifier,
    lineColor: Color = LocalLabColors.current.chartLine
) {
    val labColors = LocalLabColors.current
    val gridColor = labColors.gridLine
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        if (values.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.battery_waiting_samples),
                    style = MaterialTheme.typography.bodyMedium,
                    color = labelColor
                )
            }
        } else {
            val rawMin = values.minOrNull() ?: 0f
            val rawMax = values.maxOrNull() ?: 0f
            val span = (rawMax - rawMin).let { if (it < 0.5f) 1f else it }
            val yMin = rawMin - span * 0.18f
            val yMax = rawMax + span * 0.18f
            val yRange = (yMax - yMin).coerceAtLeast(0.1f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Y-axis numeric bounds
                Column(
                    modifier = Modifier
                        .height(170.dp)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = formatChartAxis(yMax, unitSuffix),
                        style = LabMonoTypography.badge,
                        color = labelColor
                    )
                    Text(
                        text = formatChartAxis((yMax + yMin) / 2f, unitSuffix),
                        style = LabMonoTypography.badge,
                        color = labelColor
                    )
                    Text(
                        text = formatChartAxis(yMin, unitSuffix),
                        style = LabMonoTypography.badge,
                        color = labelColor
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    val w = size.width
                    val h = size.height
                    val topPad = 8.dp.toPx()
                    val bottomPad = 8.dp.toPx()
                    val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal grid lines (4 divisions)
                    val gridRows = 4
                    for (i in 0..gridRows) {
                        val y = topPad + (usableH * i / gridRows)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Zero reference line if 0 lies within range
                    if (yMin < 0f && yMax > 0f) {
                        val zeroY = topPad + ((yMax - 0f) / yRange) * usableH
                        drawLine(
                            color = labelColor.copy(alpha = 0.45f),
                            start = Offset(0f, zeroY),
                            end = Offset(w, zeroY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    // Average dashed guide line
                    val avgY = topPad + ((yMax - avgValue) / yRange).coerceIn(0f, 1f) * usableH
                    drawLine(
                        color = lineColor.copy(alpha = 0.35f),
                        start = Offset(0f, avgY),
                        end = Offset(w, avgY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    val maxSlots = 60
                    val stepX = w / (maxSlots - 1).coerceAtLeast(1)
                    val startOffsetIndex = maxSlots - values.size

                    val points = values.mapIndexed { idx, value ->
                        val x = (startOffsetIndex + idx) * stepX
                        val normY = ((yMax - value) / yRange).coerceIn(0f, 1f)
                        val y = topPad + normY * usableH
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val curr = points[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    // Subtle vertical fill under the trace
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, h - bottomPad)
                        lineTo(points.first().x, h - bottomPad)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.24f),
                                lineColor.copy(alpha = 0.0f)
                            ),
                            startY = topPad,
                            endY = h - bottomPad
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Live terminal indicator dot
                    val lastPoint = points.last()
                    drawCircle(
                        color = lineColor.copy(alpha = 0.25f),
                        radius = 7.dp.toPx(),
                        center = lastPoint
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 3.5.dp.toPx(),
                        center = lastPoint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Min / Avg / Max badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatBadgeTile(
                label = stringResource(R.string.label_min),
                value = formatChartStat(minValue, unitSuffix),
                modifier = Modifier.weight(1f)
            )
            StatBadgeTile(
                label = stringResource(R.string.label_avg),
                value = formatChartStat(avgValue, unitSuffix),
                accentColor = lineColor,
                modifier = Modifier.weight(1f)
            )
            StatBadgeTile(
                label = stringResource(R.string.label_max),
                value = formatChartStat(maxValue, unitSuffix),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatBadgeTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, LocalLabColors.current.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = LabMonoTypography.metricSmall,
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Real-time multi-axis Canvas waveform plotter for the Live Sensor Inspector.
 */
@Composable
fun SensorWaveformChart(
    history: List<List<Float>>,
    modifier: Modifier = Modifier
) {
    val labColors = LocalLabColors.current
    val gridColor = labColors.gridLine
    val axisColors = listOf(labColors.axisX, labColors.axisY, labColors.axisZ, AxisExtraColor)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (history.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.sensor_waiting_events),
                style = MaterialTheme.typography.bodyMedium,
                color = labelColor
            )
        }
        return
    }

    val channelCount = history.lastOrNull()?.size?.coerceIn(1, 4) ?: 1
    var minV = Float.POSITIVE_INFINITY
    var maxV = Float.NEGATIVE_INFINITY
    for (sample in history) {
        for (c in 0 until minOf(channelCount, sample.size)) {
            val v = sample[c]
            if (v < minV) minV = v
            if (v > maxV) maxV = v
        }
    }
    if (!minV.isFinite() || !maxV.isFinite()) {
        minV = -1f
        maxV = 1f
    }
    val span = max(maxV - minV, 0.2f)
    val yMin = minV - span * 0.15f
    val yMax = maxV + span * 0.15f
    val yRange = (yMax - yMin).coerceAtLeast(0.1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(164.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .height(164.dp)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = String.format(Locale.US, "%.2f", yMax),
                style = LabMonoTypography.badge,
                color = labelColor
            )
            Text(
                text = String.format(Locale.US, "%.2f", (yMax + yMin) / 2f),
                style = LabMonoTypography.badge,
                color = labelColor
            )
            Text(
                text = String.format(Locale.US, "%.2f", yMin),
                style = LabMonoTypography.badge,
                color = labelColor
            )
        }

        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
        ) {
            val w = size.width
            val h = size.height
            val padY = 6.dp.toPx()
            val usableH = (h - padY * 2f).coerceAtLeast(1f)

            for (i in 0..4) {
                val y = padY + (usableH * i / 4f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (yMin < 0f && yMax > 0f) {
                val zeroY = padY + ((yMax - 0f) / yRange) * usableH
                drawLine(
                    color = labelColor.copy(alpha = 0.4f),
                    start = Offset(0f, zeroY),
                    end = Offset(w, zeroY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            }

            val maxSlots = 60
            val stepX = w / (maxSlots - 1).coerceAtLeast(1)
            val offsetIdx = maxSlots - history.size

            for (ch in 0 until channelCount) {
                val color = axisColors[ch % axisColors.size]
                val path = Path()
                var started = false
                for (i in history.indices) {
                    val sample = history[i]
                    if (ch >= sample.size) continue
                    val x = (offsetIdx + i) * stepX
                    val normY = ((yMax - sample[ch]) / yRange).coerceIn(0f, 1f)
                    val y = padY + normY * usableH
                    if (!started) {
                        path.moveTo(x, y)
                        started = true
                    } else {
                        path.lineTo(x, y)
                    }
                }
                if (started) {
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

private fun formatChartAxis(value: Float, unit: String): String {
    return if (unit == "mA") {
        String.format(Locale.US, "%.0f", value)
    } else {
        if (abs(value) >= 10f) String.format(Locale.US, "%.1f", value)
        else String.format(Locale.US, "%.2f", value)
    }
}

private fun formatChartStat(value: Float, unit: String): String {
    return if (unit == "mA") {
        String.format(Locale.US, "%+.0f mA", value)
    } else {
        String.format(Locale.US, "%+.2f W", value)
    }
}
