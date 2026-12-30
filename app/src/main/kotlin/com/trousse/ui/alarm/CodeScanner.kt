package com.trousse.ui.alarm

import androidx.camera.core.Camera
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.alarm.CodeReader
import com.trousse.ui.camera.CameraView
import com.trousse.ui.tool.ToggleChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val WRONG_CODE_MILLIS = 2_000L

/** Large enough for the thin lines of a barcode, small enough to read several pictures each second. */
private val PICTURE_SIZE = android.util.Size(1280, 720)

/**
 * Shows the camera and passes the content of every code in front of it to [onCode], until that returns true. If it
 * returns false, this says that the code is wrong. Needs the camera permission.
 */
@Composable
fun CodeScanner(onCode: (String) -> Boolean, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnCode by rememberUpdatedState(onCode)
    var camera by remember { mutableStateOf<Camera?>(null) }
    var light by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    // Counts up with each wrong code, so that the message stays while it is in view
    var wrongCodes by remember { mutableIntStateOf(0) }
    var showWrongCode by remember { mutableStateOf(false) }

    val analysis = remember {
        ImageAnalysis.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(PICTURE_SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                    )
                    .build(),
            )
            // Barcodes are only read along the rows
            .setOutputImageRotationEnabled(true)
            .build()
    }
    DisposableEffect(analysis) {
        val reader = CodeReader()
        analysis.setAnalyzer(Dispatchers.Default.asExecutor()) { image ->
            val content = image.use { it.readCode(reader) } ?: return@setAnalyzer
            scope.launch {
                if (done) return@launch
                if (currentOnCode(content)) {
                    done = true
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                } else {
                    if (!showWrongCode) haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    wrongCodes++
                }
            }
        }
        onDispose { analysis.clearAnalyzer() }
    }
    LaunchedEffect(wrongCodes) {
        if (wrongCodes == 0) return@LaunchedEffect
        showWrongCode = true
        delay(WRONG_CODE_MILLIS)
        showWrongCode = false
    }

    Box(modifier) {
        CameraView(
            Modifier.fillMaxSize(),
            useCase = analysis,
            gestures = true,
            onCamera = {
                camera = it
                light = false
            },
        )
        Canvas(Modifier.fillMaxSize()) {
            val side = size.minDimension * 0.7f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x - side / 2, center.y - side / 2),
                size = Size(side, side),
                cornerRadius = CornerRadius(24.dp.toPx()),
                style = Stroke(3.dp.toPx()),
            )
        }
        if (showWrongCode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    stringResource(R.string.alarm_wrong_code),
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
        val control = camera?.takeIf { it.cameraInfo.hasFlashUnit() }?.cameraControl
        if (control != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                ToggleChip(
                    checked = light,
                    onCheckedChange = {
                        light = it
                        control.enableTorch(it)
                    },
                    label = stringResource(R.string.light),
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

/** Only the brightness matters, which is the first plane. */
private fun ImageProxy.readCode(reader: CodeReader): String? {
    val plane = planes[0]
    val luminance = ByteArray(plane.rowStride * height)
    // The last row may end without its padding
    plane.buffer.get(luminance, 0, minOf(luminance.size, plane.buffer.remaining()))
    return reader.read(luminance, plane.rowStride, width, height)
}
