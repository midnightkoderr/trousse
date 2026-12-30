package com.trousse.ui.light

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.trousse.R
import com.trousse.light.Flash
import com.trousse.light.Torch
import com.trousse.light.morse
import com.trousse.light.strobe
import com.trousse.ui.tool.ChoiceChips
import com.trousse.ui.tool.FullBrightness
import com.trousse.ui.tool.LabeledSlider
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private enum class FlashMode(@param:StringRes val label: Int) {
    STEADY(R.string.flashlight_steady),
    SOS(R.string.flashlight_sos),
    STROBE(R.string.flashlight_strobe),
}

/** [onScreenLight] opens the [ScreenLight]. */
@Composable
fun FlashlightTool(onScreenLight: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val torch = remember(context) { Torch(context) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (torch.isAvailable) {
            TorchControls(torch)
        } else {
            Text(stringResource(R.string.flashlight_missing), textAlign = TextAlign.Center)
        }
        FilledTonalButton(onClick = onScreenLight) {
            Text(stringResource(R.string.screen_light))
        }
    }
}

@Composable
private fun TorchControls(torch: Torch) {
    val haptics = LocalHapticFeedback.current
    var on by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf(FlashMode.STEADY) }
    var level by rememberSaveable { mutableFloatStateOf(torch.defaultLevel.toFloat()) }
    var frequency by rememberSaveable { mutableFloatStateOf(2f) }

    // The light never stays on without its switch on the screen
    LifecycleStartEffect(torch) {
        onStopOrDispose {
            if (on) {
                on = false
                torch.turnOff()
            }
        }
    }

    LaunchedEffect(torch, on, mode) {
        if (!on) return@LaunchedEffect
        // In the background this effect runs on until the next frame, so the loops check the switch themselves
        fun turnOn() {
            if (!on) return
            failed = !torch.turnOn(level.roundToInt())
            if (failed) on = false
        }

        suspend fun send(signal: List<Flash>) = signal.forEach { flash ->
            if (flash.on) turnOn() else torch.turnOff()
            delay(flash.millis)
        }
        try {
            when (mode) {
                FlashMode.STEADY -> snapshotFlow { level.roundToInt() }.collect { turnOn() }
                FlashMode.SOS -> while (on) send(morse("SOS", dotMillis = 200))
                FlashMode.STROBE -> while (on) send(strobe(frequency))
            }
        } finally {
            torch.turnOff()
        }
    }

    val switchLabel = stringResource(R.string.tool_flashlight)
    FilledIconToggleButton(
        checked = on,
        onCheckedChange = {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            on = it
        },
        modifier = Modifier
            .size(160.dp)
            // Otherwise the light goes out together with the screen
            .then(if (on) Modifier.keepScreenOn() else Modifier)
            .semantics { contentDescription = switchLabel },
        shape = CircleShape,
    ) {
        Icon(painterResource(R.drawable.ic_flashlight), contentDescription = null, modifier = Modifier.size(72.dp))
    }
    if (failed) {
        Text(
            stringResource(R.string.camera_failed),
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
    ChoiceChips(
        options = FlashMode.entries,
        selected = mode,
        onSelect = { mode = it },
        label = { stringResource(it.label) },
    )
    if (mode == FlashMode.STROBE) {
        LabeledSlider(
            label = stringResource(R.string.flashlight_frequency),
            valueText = stringResource(R.string.hertz, frequency),
            value = frequency,
            onValueChange = { frequency = it },
            valueRange = 1f..15f,
        )
        Text(
            stringResource(R.string.flashlight_strobe_warning),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
    if (torch.maxLevel > 1) {
        LabeledSlider(
            label = stringResource(R.string.brightness),
            valueText = stringResource(R.string.flashlight_level, level.roundToInt(), torch.maxLevel),
            value = level,
            onValueChange = { level = it },
            valueRange = 1f..torch.maxLevel.toFloat(),
        )
    }
}

private enum class LightColor(@param:StringRes val label: Int, val color: Color) {
    WHITE(R.string.screen_light_white, Color.White),
    WARM(R.string.screen_light_warm, Color(0xFFFFB45C)),
}

/** Fills the whole screen with bright light. */
@Composable
fun ScreenLight(onClose: () -> Unit) {
    var light by rememberSaveable { mutableStateOf(LightColor.WHITE) }
    BackHandler(onBack = onClose)
    FullBrightness()
    Box(
        Modifier
            .fillMaxSize()
            .background(light.color)
            .keepScreenOn(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 64.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            LightColor.entries.filter { it != light }.forEach { other ->
                FilledTonalButton(onClick = { light = other }) { Text(stringResource(other.label)) }
            }
            Button(onClick = onClose) { Text(stringResource(R.string.close)) }
        }
    }
}
