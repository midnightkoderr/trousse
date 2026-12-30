package com.trousse.ui.light

import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.tools.Tool
import com.trousse.ui.camera.CameraGate
import com.trousse.ui.camera.CameraView
import com.trousse.ui.camera.FrozenImage
import com.trousse.ui.camera.freeze
import com.trousse.ui.camera.rememberFreezeFrame
import com.trousse.ui.tool.FullBrightness
import com.trousse.ui.tool.LabeledSlider
import com.trousse.ui.tool.ToggleChip
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun MirrorTool(modifier: Modifier = Modifier) {
    CameraGate(Tool.MIRROR, modifier, feature = PackageManager.FEATURE_CAMERA_FRONT) {
        val scope = rememberCoroutineScope()
        val capture = rememberFreezeFrame()
        var camera by remember { mutableStateOf<Camera?>(null) }
        var frozen by remember { mutableStateOf<Bitmap?>(null) }
        var freezing by remember { mutableStateOf(false) }
        var fillLight by rememberSaveable { mutableStateOf(false) }
        val frame by animateDpAsState(if (fillLight) 32.dp else 0.dp, label = "frame")
        BackHandler(enabled = frozen != null) { frozen = null }
        if (fillLight) FullBrightness()

        Column(modifier) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(if (frame > 0.dp) Color.White else Color.Black)
                    .padding(frame)
                    .clip(RoundedCornerShape(frame)),
            ) {
                CameraView(
                    Modifier.fillMaxSize(),
                    selector = CameraSelector.DEFAULT_FRONT_CAMERA,
                    useCase = capture,
                    onCamera = { camera = it },
                )
                frozen?.let { picture ->
                    FrozenImage(remember(picture) { picture.asImageBitmap() }, Modifier.fillMaxSize())
                }
            }
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (frozen == null) camera?.let { ExposureSlider(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleChip(
                        checked = frozen != null,
                        onCheckedChange = { checked ->
                            if (checked) {
                                freezing = true
                                scope.launch {
                                    frozen = capture.freeze(mirrored = true)
                                    freezing = false
                                }
                            } else {
                                frozen = null
                            }
                        },
                        label = stringResource(R.string.freeze),
                        enabled = camera != null && !freezing,
                    )
                    ToggleChip(
                        checked = fillLight,
                        onCheckedChange = { fillLight = it },
                        label = stringResource(R.string.mirror_fill_light),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExposureSlider(camera: Camera) {
    val exposure = camera.cameraInfo.exposureState
    if (!exposure.isExposureCompensationSupported) return
    val range = exposure.exposureCompensationRange
    var index by remember(camera) { mutableIntStateOf(exposure.exposureCompensationIndex) }
    LabeledSlider(
        label = stringResource(R.string.brightness),
        valueText = stringResource(R.string.exposure_value, index * exposure.exposureCompensationStep.toFloat()),
        value = index.toFloat(),
        onValueChange = {
            val new = it.roundToInt()
            if (new != index) {
                index = new
                camera.cameraControl.setExposureCompensationIndex(new)
            }
        },
        valueRange = range.lower.toFloat()..range.upper.toFloat(),
    )
}
