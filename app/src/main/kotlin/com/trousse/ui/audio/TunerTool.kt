package com.trousse.ui.audio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.audio.Microphone
import com.trousse.audio.Note
import com.trousse.audio.PitchDetector
import com.trousse.audio.PitchTracker
import com.trousse.audio.SpectrumAnalyzer
import com.trousse.tools.Tool
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val BLOCK_SIZE = 2048

/** Two blocks: long enough for the lowest string of a bass, short enough to follow the sound. */
private const val WINDOW_SIZE = 2 * BLOCK_SIZE
private const val BARS = 40

/** The level in dB below full scale at which the bars are empty. */
private const val BAR_FLOOR = -100f

/** Closer than this sounds in tune. */
private const val IN_TUNE_CENTS = 5

@Composable
fun TunerTool(modifier: Modifier = Modifier) {
    MicrophoneGate(Tool.TUNER, modifier) {
        val context = LocalContext.current
        val microphone = remember(context) { Microphone(context) }
        val detector = remember { PitchDetector(Microphone.SAMPLE_RATE, WINDOW_SIZE) }
        val analyzer = remember { SpectrumAnalyzer(Microphone.SAMPLE_RATE, WINDOW_SIZE, BARS) }
        val tracker = remember { PitchTracker() }
        var previous by remember { mutableStateOf(FloatArray(BLOCK_SIZE)) }
        var pitch by remember { mutableStateOf<Double?>(null) }
        var levels by remember { mutableStateOf(emptyList<Float>()) }
        val works = listenToMicrophone(microphone, BLOCK_SIZE) { block ->
            val window = previous + block
            previous = block
            val (measured, spectrum) = withContext(Dispatchers.Default) {
                detector.detect(window) to analyzer.analyze(window)
            }
            pitch = tracker.add(measured)
            levels = spectrum
        }

        Column(
            modifier = modifier
                .keepScreenOn()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val note = pitch?.let(Note::of)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    note?.let { "${it.name}${it.octave}" } ?: "–",
                    style = MaterialTheme.typography.displayLarge,
                )
                Text(
                    pitch?.let { stringResource(R.string.hertz, it) } ?: stringResource(R.string.tuner_hint),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (!works) {
                Text(
                    stringResource(R.string.microphone_failed),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            CentsGauge(note?.cents)
            Spectrum(levels)
        }
    }
}

/** Shows how flat or sharp the note is. In tune, the needle is in the middle. */
@Composable
private fun CentsGauge(cents: Float?) {
    val inTune = cents != null && abs(cents) <= IN_TUNE_CENTS
    val lines = MaterialTheme.colorScheme.outline
    val zone = MaterialTheme.colorScheme.primaryContainer
    val needle = if (inTune) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            when {
                cents == null -> ""
                inTune -> stringResource(R.string.tuner_in_tune)
                else -> stringResource(R.string.tuner_cents, cents.roundToInt())
            },
            style = MaterialTheme.typography.titleLarge,
        )
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(72.dp),
        ) {
            fun x(value: Float) = center.x + value / 50 * (size.width / 2 - 4.dp.toPx())
            val left = x(-IN_TUNE_CENTS.toFloat())
            drawRect(zone, Offset(left, 0f), Size(x(IN_TUNE_CENTS.toFloat()) - left, size.height))
            for (mark in -50..50 step 10) {
                val length = size.height * if (mark % 50 == 0) 0.5f else 0.25f
                val x = x(mark.toFloat())
                drawLine(lines, Offset(x, size.height - length), Offset(x, size.height), 2.dp.toPx())
            }
            if (cents != null) {
                val x = x(cents)
                val inset = 4.dp.toPx()
                drawLine(needle, Offset(x, inset), Offset(x, size.height - inset), 6.dp.toPx(), StrokeCap.Round)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.tuner_flat), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.tuner_sharp), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun Spectrum(levels: List<Float>) {
    val color = MaterialTheme.colorScheme.tertiary
    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val step = size.width / BARS
            levels.forEachIndexed { index, level ->
                val height = (1 - level / BAR_FLOOR).coerceIn(0.01f, 1f) * size.height
                drawRoundRect(
                    color = color,
                    topLeft = Offset((index + 0.15f) * step, size.height - height),
                    size = Size(step * 0.7f, height),
                    cornerRadius = CornerRadius(step * 0.2f),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.tuner_lowest), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.tuner_highest), style = MaterialTheme.typography.labelSmall)
        }
    }
}
