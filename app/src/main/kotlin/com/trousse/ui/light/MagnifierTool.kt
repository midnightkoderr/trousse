package com.trousse.ui.light

import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.camera.core.Camera
import androidx.camera.core.TorchState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.light.ReadingFilter
import com.trousse.tools.Tool
import com.trousse.ui.camera.CameraGate
import com.trousse.ui.camera.CameraView
import com.trousse.ui.camera.FrozenImage
import com.trousse.ui.camera.collectAsState
import com.trousse.ui.camera.freeze
import com.trousse.ui.camera.rememberFreezeFrame
import com.trousse.ui.tool.ChoiceChips
import com.trousse.ui.tool.LabeledSlider
import com.trousse.ui.tool.ToggleChip
import kotlinx.coroutines.launch

@Composable
fun MagnifierTool(modifier: Modifier = Modifier) {
    CameraGate(Tool.MAGNIFIER, modifier) {
        val scope = rememberCoroutineScope()
        val capture = rememberFreezeFrame()
        var camera by remember { mutableStateOf<Camera?>(null) }
        var frozen by remember { mutableStateOf<Bitmap?>(null) }
        var freezing by remember { mutableStateOf(false) }
        var filter by rememberSaveable { mutableStateOf(ReadingFilter.NONE) }
        val effect = remember(filter) {
            filter.matrix
                ?.let { RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(it)) }
                ?.asComposeRenderEffect()
        }
        BackHandler(enabled = frozen != null) { frozen = null }

        Column(modifier) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        renderEffect = effect
                        clip = true
                    },
            ) {
                CameraView(Modifier.fillMaxSize(), useCase = capture, gestures = true, onCamera = { camera = it })
                frozen?.let { picture ->
                    FrozenImage(remember(picture) { picture.asImageBitmap() }, Modifier.fillMaxSize())
                }
            }
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // A frozen picture is zoomed with the fingers
                if (frozen == null) camera?.let { ZoomSlider(it) }
                ChoiceChips(
                    options = ReadingFilter.entries,
                    selected = filter,
                    onSelect = { filter = it },
                    label = { stringResource(it.label()) },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleChip(
                        checked = frozen != null,
                        onCheckedChange = { checked ->
                            if (checked) {
                                freezing = true
                                scope.launch {
                                    frozen = capture.freeze()
                                    freezing = false
                                }
                            } else {
                                frozen = null
                            }
                        },
                        label = stringResource(R.string.freeze),
                        enabled = camera != null && !freezing,
                    )
                    camera?.takeIf { it.cameraInfo.hasFlashUnit() }?.let { TorchChip(it) }
                }
            }
        }
    }
}

@StringRes
private fun ReadingFilter.label(): Int = when (this) {
    ReadingFilter.NONE -> R.string.filter_none
    ReadingFilter.INVERTED -> R.string.filter_inverted
    ReadingFilter.BLACK_ON_WHITE -> R.string.filter_black_on_white
    ReadingFilter.YELLOW_ON_BLACK -> R.string.filter_yellow_on_black
}

/** Shows the state of the camera, so that it also follows a pinch. */
@Composable
private fun ZoomSlider(camera: Camera) {
    val state by remember(camera) { camera.cameraInfo.zoomState }.collectAsState()
    val zoom = state ?: return
    LabeledSlider(
        label = stringResource(R.string.zoom),
        valueText = stringResource(R.string.zoom_ratio, zoom.zoomRatio),
        value = zoom.linearZoom,
        onValueChange = { camera.cameraControl.setLinearZoom(it) },
    )
}

/** Shows the state of the camera, which turns the light off by itself when the app is left. */
@Composable
private fun TorchChip(camera: Camera) {
    val state by remember(camera) { camera.cameraInfo.torchState }.collectAsState()
    ToggleChip(
        checked = state == TorchState.ON,
        onCheckedChange = { camera.cameraControl.enableTorch(it) },
        label = stringResource(R.string.light),
    )
}
