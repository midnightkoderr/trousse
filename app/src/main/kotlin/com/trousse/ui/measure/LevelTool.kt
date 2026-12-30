package com.trousse.ui.measure

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trousse.R
import com.trousse.data.LevelOffsets
import com.trousse.measure.offsetFromQuarter
import com.trousse.measure.roundToTenth
import com.trousse.sensors.collectReadings
import com.trousse.sensors.rememberAttitudeSensor
import com.trousse.tools.Tool
import com.trousse.ui.tool.ToolMessage
import com.trousse.ui.tool.ToolViewModel
import kotlin.math.abs
import kotlin.math.max

/** The tilt at which the bubble reaches the rim. */
private const val RANGE = 15f

@Composable
fun LevelTool(modifier: Modifier = Modifier, viewModel: ToolViewModel = viewModel(factory = ToolViewModel.Factory)) {
    val sensor = rememberAttitudeSensor()
    if (!sensor.hasTilt) {
        ToolMessage(Tool.LEVEL, stringResource(R.string.no_tilt_sensor), modifier)
        return
    }
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val reading by sensor.collectReadings()
    val offsets = preferences?.levelOffsets ?: return
    val attitude = reading?.attitude ?: return

    val upright = attitude.isUpright
    val edge = offsetFromQuarter(attitude.horizon)
    val x = attitude.inclineX - offsets.x
    val y = attitude.inclineY - offsets.y
    LevelFeedback(deviation = if (upright) abs(edge - offsets.edge) else max(abs(x), abs(y)))

    Column(
        modifier = modifier
            .keepScreenOn()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (upright) {
                EdgeLevel(lineAngle = attitude.horizon - offsets.edge, deviation = edge - offsets.edge)
            } else {
                SurfaceLevel(x, y)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(
                onClick = {
                    viewModel.setLevelOffsets(
                        if (upright) {
                            offsets.copy(edge = edge)
                        } else {
                            offsets.copy(x = attitude.inclineX, y = attitude.inclineY)
                        },
                    )
                },
            ) {
                Text(stringResource(R.string.level_set_zero))
            }
            TextButton(
                onClick = { viewModel.setLevelOffsets(LevelOffsets()) },
                enabled = offsets != LevelOffsets(),
            ) {
                Text(stringResource(R.string.reset))
            }
        }
    }
}

/** Clicks once when [deviation] reaches zero. It has to grow noticeably before the next click. */
@Composable
private fun LevelFeedback(deviation: Float) {
    val haptics = LocalHapticFeedback.current
    var armed by remember { mutableStateOf(true) }
    val level = roundToTenth(deviation) == 0f
    val away = deviation > 0.5f
    LaunchedEffect(level, away) {
        if (level && armed) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            armed = false
        } else if (away) {
            armed = true
        }
    }
}

/** A round level for both directions, between a tube for each of them. */
@Composable
private fun SurfaceLevel(x: Float, y: Float) {
    Column(
        Modifier.widthIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Angle(stringResource(R.string.level_side), x)
            Angle(stringResource(R.string.level_front), y)
        }
        TubeLevel(
            x,
            vertical = false,
            Modifier
                .padding(start = 44.dp)
                .fillMaxWidth()
                .height(28.dp),
        )
        Box(
            Modifier
                .weight(1f, fill = false)
                .padding(start = 44.dp)
                .aspectRatio(1f),
        ) {
            Bullseye(x, y)
            TubeLevel(
                y,
                vertical = true,
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-44).dp)
                    .width(28.dp)
                    .fillMaxHeight(),
            )
        }
    }
}

/** An angle with a [label], as all tools show it. */
@Composable
internal fun Angle(label: String, degrees: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(stringResource(R.string.degrees, roundToTenth(degrees)), style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun bubbleColor(vararg angles: Float) = if (angles.all { roundToTenth(it) == 0f }) {
    MaterialTheme.colorScheme.primary
} else {
    MaterialTheme.colorScheme.tertiary
}

@Composable
private fun Bullseye(x: Float, y: Float) {
    val background = MaterialTheme.colorScheme.surfaceContainerHighest
    val lines = MaterialTheme.colorScheme.outline
    val bubble = bubbleColor(x, y)
    Canvas(Modifier.fillMaxSize()) {
        val radius = size.minDimension / 2
        val bubbleRadius = radius / 6
        val line = Stroke(1.5.dp.toPx())
        drawCircle(background)
        drawCircle(lines, radius - line.width / 2, style = line)
        drawCircle(lines, radius * 0.6f, style = line)
        drawCircle(lines, bubbleRadius + 3.dp.toPx(), style = line)
        drawLine(lines, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), line.width)
        drawLine(lines, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), line.width)

        // The bubble rises to the higher side, and stays inside the rim
        val tilt = Offset(x / RANGE, -y / RANGE)
        val position = if (tilt.getDistance() > 1f) tilt / tilt.getDistance() else tilt
        drawCircle(bubble, bubbleRadius, center + position * (radius - bubbleRadius))
    }
}

@Composable
private fun TubeLevel(degrees: Float, vertical: Boolean, modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.surfaceContainerHighest
    val lines = MaterialTheme.colorScheme.outline
    val bubble = bubbleColor(degrees)
    Canvas(modifier) {
        val thickness = size.minDimension
        val length = size.maxDimension
        val radius = thickness * 0.36f
        val gap = radius + 3.dp.toPx()
        // Positive angles raise the right side or the top
        val shift = (degrees / RANGE).coerceIn(-1f, 1f) * (length - thickness) / 2
        drawRoundRect(background, cornerRadius = CornerRadius(thickness / 2))
        listOf(-gap, gap).forEach { distance ->
            if (vertical) {
                val y = center.y + distance
                drawLine(lines, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
            } else {
                val x = center.x + distance
                drawLine(lines, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
            }
        }
        drawCircle(bubble, radius, center + if (vertical) Offset(0f, -shift) else Offset(shift, 0f))
    }
}

/** For a device that stands on one of its sides: a horizon that stays level, and the angle to it. */
@Composable
private fun EdgeLevel(lineAngle: Float, deviation: Float) {
    val sky = MaterialTheme.colorScheme.surfaceContainerHighest
    val ground = bubbleColor(deviation)
    Canvas(Modifier.fillMaxSize()) {
        val radius = size.minDimension / 2
        drawCircle(sky, radius)
        rotate(lineAngle) {
            drawArc(
                color = ground,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
            )
        }
    }
    // Turned with the device, so that it can be read on every side
    Text(
        stringResource(R.string.degrees, roundToTenth(deviation)),
        modifier = Modifier
            .rotate(lineAngle - deviation)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .padding(horizontal = 24.dp, vertical = 4.dp),
        style = MaterialTheme.typography.displayLarge,
    )
}
