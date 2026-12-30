package com.trousse.ui.light

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.light.RgbColor
import com.trousse.light.YuvPlane
import com.trousse.light.averageColor
import com.trousse.tools.Tool
import com.trousse.ui.camera.CameraGate
import com.trousse.ui.camera.CameraView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

/** Slow enough to read the values, fast enough to feel live. */
private const val INTERVAL_NANOS = 100_000_000L

@Composable
fun ColorPickerTool(modifier: Modifier = Modifier) {
    CameraGate(Tool.COLOR_PICKER, modifier) {
        var color by remember { mutableStateOf<RgbColor?>(null) }
        val analysis = remember { ImageAnalysis.Builder().build() }
        DisposableEffect(analysis) {
            var latest = 0L
            analysis.setAnalyzer(Dispatchers.Default.asExecutor()) { image ->
                image.use {
                    val now = System.nanoTime()
                    if (now - latest >= INTERVAL_NANOS) {
                        latest = now
                        color = it.centerColor()
                    }
                }
            }
            onDispose { analysis.clearAnalyzer() }
        }

        Column(modifier) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                CameraView(Modifier.fillMaxSize(), useCase = analysis, gestures = true)
                Canvas(Modifier.fillMaxSize()) {
                    // The ring leaves out the middle, which is what gets measured
                    drawCircle(Color.Black, 14.dp.toPx(), style = Stroke(4.dp.toPx()))
                    drawCircle(Color.White, 14.dp.toPx(), style = Stroke(2.dp.toPx()))
                }
            }
            color?.let { ColorValues(it, Modifier.padding(16.dp)) }
        }
    }
}

@Composable
private fun ColorValues(color: RgbColor, modifier: Modifier = Modifier) {
    val hsl = color.toHsl()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(112.dp)
                .clip(MaterialTheme.shapes.large)
                .background(Color(color.red, color.green, color.blue)),
        )
        Column(Modifier.weight(1f)) {
            CopyableValue("HEX", color.hex)
            CopyableValue("RGB", "${color.red}, ${color.green}, ${color.blue}")
            CopyableValue("HSL", "${hsl.hue}°, ${hsl.saturation}%, ${hsl.lightness}%")
        }
    }
}

/** Copies [value] on a tap. Android itself confirms that. */
@Composable
private fun CopyableValue(name: String, value: String) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = stringResource(R.string.copy)) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                context.copy(name, value)
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.width(48.dp), style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(R.string.copy),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun Context.copy(label: String, text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun ImageProxy.centerColor(): RgbColor {
    val (y, u, v) = planes.map { YuvPlane(it.buffer, it.rowStride, it.pixelStride) }
    return averageColor(y, u, v, centerX = width / 2, centerY = height / 2, radius = 4)
}
