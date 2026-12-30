package com.trousse.ui.measure

import android.hardware.SensorManager
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trousse.R
import com.trousse.measure.roundToTenth
import com.trousse.sensors.collectReadings
import com.trousse.sensors.rememberAttitudeSensor
import com.trousse.tools.Tool
import com.trousse.ui.tool.ChoiceChips
import com.trousse.ui.tool.LabeledSlider
import com.trousse.ui.tool.ToolMessage
import com.trousse.ui.tool.ToolViewModel
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

@Composable
fun CompassTool(modifier: Modifier = Modifier, viewModel: ToolViewModel = viewModel(factory = ToolViewModel.Factory)) {
    val sensor = rememberAttitudeSensor()
    if (!sensor.hasHeading) {
        ToolMessage(Tool.COMPASS, stringResource(R.string.no_compass_sensor), modifier)
        return
    }
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val reading by sensor.collectReadings()
    val stored = preferences ?: return
    val current = reading ?: return
    val magnetic = current.attitude.heading ?: return
    // Follows the slider directly and is only stored when the finger lifts
    var declination by remember { mutableFloatStateOf(stored.declination) }
    val heading = if (stored.trueNorth) (magnetic + declination).mod(360f) else magnetic

    Column(
        modifier = modifier
            .keepScreenOn()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val directions = stringArrayResource(R.array.compass_directions)
        val direction = directions[(heading / 45).roundToInt() % directions.size]
        Text(
            stringResource(R.string.compass_heading, heading.roundToInt() % 360, direction),
            style = MaterialTheme.typography.displayMedium,
        )
        Rose(
            heading = heading,
            directions = directions,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Reading(
                stringResource(R.string.compass_incline),
                stringResource(R.string.degrees, roundToTenth(current.attitude.inclineY)),
            )
            Reading(stringResource(R.string.compass_accuracy), stringResource(accuracyLabel(current.accuracy)))
        }
        if (current.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
            Text(
                stringResource(R.string.compass_calibrate),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        ChoiceChips(
            options = listOf(false, true),
            selected = stored.trueNorth,
            onSelect = viewModel::setTrueNorth,
            label = { stringResource(if (it) R.string.compass_true else R.string.compass_magnetic) },
        )
        if (stored.trueNorth) {
            LabeledSlider(
                label = stringResource(R.string.compass_declination),
                valueText = stringResource(
                    if (declination < 0) R.string.compass_degrees_west else R.string.compass_degrees_east,
                    abs(declination),
                ),
                value = declination,
                onValueChange = { declination = round(it * 2) / 2 },
                valueRange = -30f..30f,
                onValueChangeFinished = { viewModel.setDeclination(declination) },
            )
            Text(stringResource(R.string.compass_declination_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@StringRes
private fun accuracyLabel(accuracy: Int): Int = when (accuracy) {
    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> R.string.compass_accuracy_high
    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> R.string.compass_accuracy_medium
    else -> R.string.compass_accuracy_low
}

@Composable
private fun Reading(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.headlineSmall)
    }
}

/** A rose that turns so that [heading] is at the top, below a fixed pointer. */
@Composable
private fun Rose(heading: Float, directions: Array<String>, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer(cacheSize = 16)
    val textStyle = MaterialTheme.typography.titleLarge
    val background = MaterialTheme.colorScheme.surfaceContainerHighest
    val lines = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val pointer = 14.dp.toPx()
        val radius = size.minDimension / 2 - pointer
        val top = center.y - radius
        drawCircle(background, radius)
        rotate(-heading) {
            for (degrees in 0 until 360 step 5) {
                val length = when {
                    degrees % 45 == 0 -> 18.dp
                    degrees % 15 == 0 -> 12.dp
                    else -> 6.dp
                }.toPx()
                rotate(degrees.toFloat()) {
                    drawLine(
                        color = if (degrees == 0) accent else lines,
                        start = Offset(center.x, top),
                        end = Offset(center.x, top + length),
                        strokeWidth = (if (degrees % 45 == 0) 3.dp else 1.dp).toPx(),
                    )
                }
            }
            directions.forEachIndexed { index, name ->
                val text = textMeasurer.measure(name, textStyle)
                rotate(index * 45f) {
                    drawText(
                        text,
                        color = if (index == 0) accent else lines,
                        topLeft = Offset(center.x - text.size.width / 2, top + 24.dp.toPx()),
                    )
                }
            }
        }
        val triangle = Path().apply {
            moveTo(center.x, top)
            lineTo(center.x - pointer * 0.7f, top - pointer)
            lineTo(center.x + pointer * 0.7f, top - pointer)
            close()
        }
        drawPath(triangle, accent)
    }
}
