package com.trousse.ui.measure

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trousse.R
import com.trousse.measure.MM_PER_INCH
import com.trousse.measure.Tick
import com.trousse.measure.TickSize
import com.trousse.measure.inchTicks
import com.trousse.measure.millimeterTicks
import com.trousse.measure.pixelsPerMillimeter
import com.trousse.ui.tool.ChoiceChips
import com.trousse.ui.tool.LabeledSlider
import com.trousse.ui.tool.ToolViewModel
import kotlin.math.abs

/** Things with a known size that most people have at hand. Coins have the same width and height. */
private enum class Reference(@param:StringRes val label: Int, val widthMm: Float, val heightMm: Float) {
    CARD(R.string.ruler_card, 53.98f, 85.6f),
    EURO(R.string.ruler_euro, 23.25f, 23.25f),
    QUARTER(R.string.ruler_quarter, 24.26f, 24.26f),
}

@Composable
fun RulerTool(modifier: Modifier = Modifier, viewModel: ToolViewModel = viewModel(factory = ToolViewModel.Factory)) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val stored = preferences ?: return
    // Follows the slider directly and is only stored when the finger lifts
    var scale by remember { mutableFloatStateOf(stored.rulerScale) }
    var calibrating by rememberSaveable { mutableStateOf(false) }
    var reference by rememberSaveable { mutableStateOf(Reference.CARD) }

    val metrics = LocalResources.current.displayMetrics
    val horizontalPerMm = pixelsPerMillimeter(metrics.xdpi, metrics.densityDpi, scale)
    val verticalPerMm = pixelsPerMillimeter(metrics.ydpi, metrics.densityDpi, scale)

    Column(modifier) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
        ) {
            if (calibrating) {
                ReferenceOutline(reference, horizontalPerMm, verticalPerMm)
            } else {
                Ruler(verticalPerMm)
            }
        }
        if (calibrating) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(stringResource(R.string.ruler_calibrate_hint), style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(
                    options = Reference.entries,
                    selected = reference,
                    onSelect = { reference = it },
                    label = { stringResource(it.label) },
                )
                LabeledSlider(
                    label = stringResource(R.string.ruler_size),
                    valueText = stringResource(R.string.percent, scale * 100),
                    value = scale,
                    onValueChange = { scale = it },
                    valueRange = 0.8f..1.25f,
                    onValueChangeFinished = { viewModel.setRulerScale(scale) },
                )
            }
        }
        TextButton(
            onClick = { calibrating = !calibrating },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(stringResource(if (calibrating) R.string.done else R.string.calibrate))
        }
    }
}

@Composable
private fun Ruler(pixelsPerMm: Float) {
    var first by rememberSaveable { mutableFloatStateOf(20f) }
    var second by rememberSaveable { mutableFloatStateOf(70f) }
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)
    val textStyle = MaterialTheme.typography.labelLarge
    val lineColor = MaterialTheme.colorScheme.onSurface
    val caliperColor = MaterialTheme.colorScheme.primary
    val spanColor = caliperColor.copy(alpha = 0.12f)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val length = constraints.maxHeight.toFloat()
        val lengthMm = length / pixelsPerMm
        val millimeters = remember(length, pixelsPerMm) { millimeterTicks(length, pixelsPerMm) }
        val inches = remember(length, pixelsPerMm) { inchTicks(length, pixelsPerMm) }

        Canvas(Modifier.fillMaxSize()) {
            fun drawTicks(ticks: List<Tick>, fromRight: Boolean) = ticks.forEach { tick ->
                val width = when (tick.size) {
                    TickSize.SMALL -> 14.dp
                    TickSize.MEDIUM -> 22.dp
                    TickSize.LARGE -> 32.dp
                }.toPx()
                val edge = if (fromRight) size.width else 0f
                val end = if (fromRight) size.width - width else width
                drawLine(lineColor, Offset(edge, tick.position), Offset(end, tick.position), 1.dp.toPx())
                if (tick.label != null) {
                    val text = textMeasurer.measure(tick.label.toString(), textStyle)
                    val gap = 6.dp.toPx()
                    val left = if (fromRight) end - gap - text.size.width else end + gap
                    // The first and the last number would otherwise be cut in half
                    val top = (tick.position - text.size.height / 2f)
                        .coerceAtMost(size.height - text.size.height)
                        .coerceAtLeast(0f)
                    drawText(text, lineColor, Offset(left, top))
                }
            }
            drawTicks(millimeters, fromRight = false)
            drawTicks(inches, fromRight = true)
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(pixelsPerMm, lengthMm) {
                    var movesFirst = true
                    detectVerticalDragGestures(
                        onDragStart = { start ->
                            val touched = start.y / pixelsPerMm
                            movesFirst = abs(touched - first) < abs(touched - second)
                        },
                    ) { change, amount ->
                        change.consume()
                        val old = if (movesFirst) first else second
                        val new = (old + amount / pixelsPerMm).coerceIn(0f, lengthMm)
                        if (movesFirst) first = new else second = new
                        if (new.toInt() != old.toInt()) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        }
                    }
                },
        ) {
            val firstY = first * pixelsPerMm
            val secondY = second * pixelsPerMm
            drawRect(spanColor, Offset(0f, minOf(firstY, secondY)), Size(size.width, abs(firstY - secondY)))
            listOf(firstY, secondY).forEach { y ->
                drawLine(caliperColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                drawCircle(caliperColor, 10.dp.toPx(), Offset(size.width / 2, y))
            }
        }

        val distance = abs(first - second)
        Surface(
            modifier = Modifier.align(Alignment.Center),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.millimeters, distance),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.inches, distance / MM_PER_INCH),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/** The outline of [reference] in the size it has if the calibration is right. */
@Composable
private fun ReferenceOutline(reference: Reference, horizontalPerMm: Float, verticalPerMm: Float) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxSize()) {
        val outline = Size(reference.widthMm * horizontalPerMm, reference.heightMm * verticalPerMm)
        // A card can be taller than the space for it, but its width is enough to calibrate
        val corner = Offset((size.width - outline.width) / 2, ((size.height - outline.height) / 2).coerceAtLeast(4f))
        val stroke = Stroke(2.dp.toPx())
        if (reference == Reference.CARD) {
            // The corners of a bank card have a radius of 3.18 mm
            drawRoundRect(color, corner, outline, CornerRadius(3.18f * horizontalPerMm), style = stroke)
        } else {
            drawOval(color, corner, outline, style = stroke)
        }
    }
}
