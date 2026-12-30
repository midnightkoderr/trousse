package com.trousse.ui.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import androidx.camera.core.AspectRatio
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.core.takePicture
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import com.trousse.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_SCALE = 8f

/** Takes still pictures of about five megapixels in the shape of the preview: sharp, but small enough to draw. */
@Composable
fun rememberFreezeFrame(): ImageCapture = remember {
    ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .setResolutionSelector(
            ResolutionSelector.Builder()
                .setAspectRatioStrategy(
                    AspectRatioStrategy(AspectRatio.RATIO_4_3, AspectRatioStrategy.FALLBACK_RULE_AUTO),
                )
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(2560, 1920),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                    ),
                )
                .build(),
        )
        .build()
}

/** A picture that only exists in memory, or null if the camera fails. [mirrored] flips it like a mirror would. */
suspend fun ImageCapture.freeze(mirrored: Boolean = false): Bitmap? {
    val image = try {
        takePicture()
    } catch (_: ImageCaptureException) {
        return null
    }
    return withContext(Dispatchers.Default) { image.use { it.toUprightBitmap(mirrored) } }
}

private fun ImageProxy.toUprightBitmap(mirrored: Boolean): Bitmap {
    val bitmap = toBitmap()
    val matrix = Matrix().apply {
        postRotate(imageInfo.rotationDegrees.toFloat())
        if (mirrored) postScale(-1f, 1f)
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

/** A frozen picture in the same place as the preview was, which can be zoomed and moved. */
@Composable
fun FrozenImage(image: ImageBitmap, modifier: Modifier = Modifier) {
    var scale by remember(image) { mutableFloatStateOf(1f) }
    var offset by remember(image) { mutableStateOf(Offset.Zero) }
    Image(
        bitmap = image,
        contentDescription = stringResource(R.string.frozen_picture),
        modifier = modifier
            .clipToBounds()
            .pointerInput(image) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, MAX_SCALE)
                    // What is between the fingers stays there
                    val focus = centroid - Offset(size.width / 2f, size.height / 2f)
                    val moved = (offset - focus) * (newScale / scale) + focus + pan
                    val limitX = size.width * (newScale - 1) / 2
                    val limitY = size.height * (newScale - 1) / 2
                    offset = Offset(moved.x.coerceIn(-limitX, limitX), moved.y.coerceIn(-limitY, limitY))
                    scale = newScale
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
        contentScale = ContentScale.Crop,
    )
}
