package com.trousse.ui.measure

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.measure.angleBetweenLines
import com.trousse.sensors.collectReadings
import com.trousse.sensors.rememberAttitudeSensor
import com.trousse.tools.Tool
import com.trousse.ui.camera.CameraGate
import com.trousse.ui.camera.CameraView
import com.trousse.ui.tool.ToolMessage
import kotlin.math.atan2
import kotlin.math.hypot

/** On top of the camera picture, where the colors of the theme may be invisible. */
private val PlumbColor = Color(0xFFFFD54F)
private val ArmColor = Color(0xFF4DD0E1)
private val ShadowColor = Color(0x99000000)

@Composable
fun ProtractorTool(modifier: Modifier = Modifier) {
    val sensor = rememberAttitudeSensor()
    if (!sensor.hasTilt) {
        ToolMessage(Tool.PROTRACTOR, stringResource(R.string.no_tilt_sensor), modifier)
        return
    }
    CameraGate(Tool.PROTRACTOR, modifier) {
        val reading by sensor.collectReadings()
        val attitude = reading?.attitude
        // Lying flat, gravity points through the screen and not along it
        val horizon = attitude?.takeIf { hypot(it.up.x, it.up.y) > 0.35f }?.horizon
        // Clockwise degrees from the horizontal of the screen to the arm
        var arm by rememberSaveable { mutableFloatStateOf(-45f) }

        Column(modifier) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                CameraView(Modifier.fillMaxSize())
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            fun point(position: Offset) {
                                val ray = position - Offset(size.width / 2f, size.height / 2f)
                                // Too close to the center, small movements would turn the arm wildly
                                if (ray.getDistance() > 24.dp.toPx()) {
                                    arm = Math.toDegrees(atan2(ray.y, ray.x).toDouble()).toFloat()
                                }
                            }
                            detectDragGestures(onDragStart = ::point) { change, _ ->
                                change.consume()
                                point(change.position)
                            }
                        },
                ) {
                    if (horizon != null) {
                        rotate(horizon) { drawScale() }
                        // From the center straight down
                        rotate(horizon + 90) { drawRay(PlumbColor, size.maxDimension) }
                    }
                    val length = size.minDimension * 0.46f
                    rotate(arm) {
                        drawRay(ArmColor, length)
                        drawCircle(ArmColor, 10.dp.toPx(), center + Offset(length, 0f))
                    }
                    drawCircle(PlumbColor, 5.dp.toPx())
                }
            }
            if (horizon == null) {
                Text(
                    stringResource(R.string.protractor_hold_upright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    textAlign = TextAlign.Center,
                )
            } else {
                val slope = angleBetweenLines(arm, horizon)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Angle(stringResource(R.string.protractor_horizontal), slope)
                    Angle(stringResource(R.string.protractor_vertical), 90 - slope)
                }
            }
        }
    }
}

/** A line from the center to the right, with a shadow that keeps it visible on a bright picture. */
private fun DrawScope.drawRay(color: Color, length: Float) {
    val end = center + Offset(length, 0f)
    drawLine(ShadowColor, center, end, 5.dp.toPx(), StrokeCap.Round)
    drawLine(color, center, end, 2.5.dp.toPx(), StrokeCap.Round)
}

/** A full circle of degree lines. */
private fun DrawScope.drawScale() {
    val radius = size.minDimension * 0.4f
    for (degrees in 0 until 360 step 5) {
        val length = when {
            degrees % 90 == 0 -> 28.dp
            degrees % 30 == 0 -> 20.dp
            degrees % 10 == 0 -> 14.dp
            else -> 8.dp
        }.toPx()
        rotate(degrees.toFloat()) {
            val start = center + Offset(radius - length, 0f)
            val end = center + Offset(radius, 0f)
            drawLine(ShadowColor, start, end, 4.dp.toPx())
            drawLine(Color.White, start, end, 1.5.dp.toPx())
        }
    }
}
