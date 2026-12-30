package com.trousse.ui.camera

import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.trousse.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation

/**
 * Shows the picture of the camera that [selector] prefers, for as long as the screen is visible. A tool that needs more
 * than the picture passes a [useCase]. With [gestures], a tap focuses and a pinch zooms.
 */
@Composable
fun CameraView(
    modifier: Modifier = Modifier,
    selector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
    useCase: UseCase? = null,
    gestures: Boolean = false,
    onCamera: (Camera) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnCamera by rememberUpdatedState(onCamera)
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner, selector, useCase) {
        val preview = Preview.Builder().build()
        preview.setSurfaceProvider { surfaceRequest = it }
        val useCases = listOfNotNull(preview, useCase).toTypedArray()
        var provider: ProcessCameraProvider? = null
        try {
            provider = ProcessCameraProvider.awaitInstance(context)
            // A tablet may only have a front camera
            val available = listOf(selector, CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA)
                .first(provider::hasCamera)
            currentOnCamera(provider.bindToLifecycle(lifecycleOwner, available, *useCases))
            failed = false
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // CameraX reports a missing or blocked camera with several unrelated exception types
            failed = true
        } finally {
            // Only its own, because the next tool may already be using the camera
            provider?.unbind(*useCases)
        }
    }

    Box(modifier.clipToBounds().keepScreenOn(), contentAlignment = Alignment.Center) {
        if (failed) {
            Text(
                stringResource(R.string.camera_failed),
                modifier = Modifier.padding(32.dp),
                textAlign = TextAlign.Center,
            )
        } else {
            surfaceRequest?.let {
                CameraXViewfinder(
                    surfaceRequest = it,
                    modifier = Modifier.fillMaxSize(),
                    // Part of the normal drawing, so that color filters and overlays apply to it
                    implementationMode = ImplementationMode.EMBEDDED,
                    isTapToFocusEnabled = gestures,
                    isPinchToZoomEnabled = gestures,
                )
            }
        }
    }
}

/** The value of this as state, which is null until there is one. */
@Composable
fun <T> LiveData<T>.collectAsState(): State<T?> {
    val source = this
    return produceState<T?>(initialValue = null, source) {
        val observer = Observer<T> { value = it }
        source.observeForever(observer)
        awaitDispose { source.removeObserver(observer) }
    }
}
