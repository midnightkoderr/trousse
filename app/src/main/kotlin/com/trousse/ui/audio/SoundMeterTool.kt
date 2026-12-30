package com.trousse.ui.audio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trousse.R
import com.trousse.audio.Loudness
import com.trousse.audio.LoudnessMeter
import com.trousse.audio.Microphone
import com.trousse.tools.Tool
import com.trousse.ui.tool.LabeledSlider
import com.trousse.ui.tool.ToolViewModel
import kotlin.math.round
import kotlin.math.roundToInt

private const val BLOCK_SIZE = 2048

/** About five seconds. */
private const val HISTORY_SIZE = 108

/** The level in dBFS at which the graph is flat. */
private const val GRAPH_FLOOR = -90f

@Composable
fun SoundMeterTool(
    modifier: Modifier = Modifier,
    viewModel: ToolViewModel = viewModel(factory = ToolViewModel.Factory),
) {
    MicrophoneGate(Tool.SOUND_METER, modifier) {
        val context = LocalContext.current
        val haptics = LocalHapticFeedback.current
        val preferences by viewModel.preferences.collectAsStateWithLifecycle()
        val stored = preferences ?: return@MicrophoneGate
        // Follows the slider directly and is only stored when the finger lifts
        var offset by remember { mutableFloatStateOf(stored.soundOffset) }

        val microphone = remember(context) { Microphone(context) }
        val meter = remember { LoudnessMeter(Microphone.SAMPLE_RATE, BLOCK_SIZE, HISTORY_SIZE) }
        var loudness by remember { mutableStateOf<Loudness?>(null) }
        val works = listenToMicrophone(microphone, BLOCK_SIZE) { loudness = meter.add(it) }

        Column(
            modifier = modifier
                .keepScreenOn()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val correction = microphone.fullScaleSpl + offset
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(decibelText(loudness?.current, correction), style = MaterialTheme.typography.displayLarge)
                Text(
                    loudness?.let { stringResource(R.string.sound_dbfs, it.current) }.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (!works) {
                Text(
                    stringResource(R.string.microphone_failed),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Waveform(
                loudness?.history.orEmpty(),
                Modifier
                    .fillMaxWidth()
                    .height(160.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Statistic(stringResource(R.string.sound_min), decibelText(loudness?.min, correction))
                Statistic(stringResource(R.string.sound_average), decibelText(loudness?.average, correction))
                Statistic(stringResource(R.string.sound_max), decibelText(loudness?.max, correction))
            }
            FilledTonalButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    meter.reset()
                    loudness = null
                },
            ) {
                Text(stringResource(R.string.reset))
            }
            LabeledSlider(
                label = stringResource(R.string.calibrate),
                valueText = stringResource(R.string.sound_offset, offset),
                value = offset,
                onValueChange = { offset = round(it * 2) / 2 },
                valueRange = -30f..30f,
                onValueChangeFinished = { viewModel.setSoundOffset(offset) },
            )
            Text(
                stringResource(R.string.sound_hint),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun decibelText(level: Float?, correction: Float): String =
    if (level == null) "–" else stringResource(R.string.sound_db, (level + correction).roundToInt())

@Composable
private fun Statistic(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.headlineSmall)
    }
}

/** The sound of the last seconds, which scrolls to the left. */
@Composable
private fun Waveform(levels: List<Float>, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val step = size.width / HISTORY_SIZE
        val start = HISTORY_SIZE - levels.size
        levels.forEachIndexed { index, level ->
            val x = (start + index + 0.5f) * step
            val reach = (1 - level / GRAPH_FLOOR).coerceIn(0.01f, 1f) * size.height / 2
            drawLine(
                color = color,
                start = Offset(x, center.y - reach),
                end = Offset(x, center.y + reach),
                strokeWidth = step * 0.6f,
                cap = StrokeCap.Round,
            )
        }
    }
}
