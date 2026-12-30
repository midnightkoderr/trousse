package com.trousse.ui.alarm

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.print.PrintHelper
import com.trousse.R
import com.trousse.alarm.QrCode
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MODULE_PIXELS = 24

/** Shows a new code that says [content]. This is the only time that it can be saved or printed. */
@Composable
fun CreatedCode(content: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bitmap = remember(content) { QrCode(content).toBitmap() }
    var message by remember(content) { mutableStateOf<Int?>(null) }
    Column(modifier, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Image(
            bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.alarm_code),
            modifier = Modifier.size(200.dp),
        )
        Text(
            stringResource(R.string.alarm_code_keep),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) { context.saveToPictures(bitmap) }
                        message = if (saved) R.string.alarm_code_saved else R.string.alarm_code_not_saved
                    }
                },
            ) {
                Text(stringResource(R.string.alarm_code_save))
            }
            if (PrintHelper.systemSupportsPrint()) {
                FilledTonalButton(
                    onClick = {
                        PrintHelper(context)
                            .apply { scaleMode = PrintHelper.SCALE_MODE_FIT }
                            .printBitmap(context.getString(R.string.alarm_code), bitmap)
                    },
                ) {
                    Text(stringResource(R.string.alarm_code_print))
                }
            }
        }
        message?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
    }
}

private fun QrCode.toBitmap(): Bitmap {
    val side = size * MODULE_PIXELS
    val pixels = IntArray(side * side) { index ->
        if (isDark(index % side / MODULE_PIXELS, index / side / MODULE_PIXELS)) Color.BLACK else Color.WHITE
    }
    return Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
}

/** Returns whether it worked. An app needs no permission to add its own pictures. */
private fun Context.saveToPictures(bitmap: Bitmap): Boolean {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "trousse-alarm-code.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
    }
    return try {
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        val written = contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (written != true) contentResolver.delete(uri, null, null)
        written == true
    } catch (_: IOException) {
        false
    } catch (_: IllegalStateException) {
        // There is no storage right now
        false
    }
}
