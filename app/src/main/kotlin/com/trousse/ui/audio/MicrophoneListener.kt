package com.trousse.ui.audio

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.trousse.R
import com.trousse.audio.Microphone
import com.trousse.tools.Tool
import com.trousse.ui.tool.PermissionGate
import com.trousse.ui.tool.ToolMessage
import java.io.IOException

/** Digital silence for this long means that something blocks the microphone. */
private const val SILENT_SECONDS = 2

/** Shows [content] once [tool] may use the microphone, and asks for the permission before that. */
@Composable
fun MicrophoneGate(tool: Tool, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (!LocalContext.current.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) {
        ToolMessage(tool, stringResource(R.string.no_microphone), modifier)
        return
    }
    PermissionGate(
        tool = tool,
        permission = Manifest.permission.RECORD_AUDIO,
        reason = stringResource(R.string.microphone_permission_reason),
        allow = stringResource(R.string.microphone_permission_allow),
        modifier = modifier,
        content = content,
    )
}

/**
 * Passes blocks of [size] samples to [onSamples] while the screen is resumed. Returns whether the microphone works.
 */
@Composable
fun listenToMicrophone(microphone: Microphone, size: Int, onSamples: suspend (FloatArray) -> Unit): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnSamples by rememberUpdatedState(onSamples)
    var works by remember { mutableStateOf(true) }
    LaunchedEffect(microphone, size, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var silentSamples = 0
            try {
                microphone.samples(size).collect { samples ->
                    silentSamples = if (samples.all { it == 0f }) silentSamples + size else 0
                    works = silentSamples < SILENT_SECONDS * Microphone.SAMPLE_RATE
                    currentOnSamples(samples)
                }
            } catch (_: IOException) {
                works = false
            }
        }
    }
    return works
}
