package com.trousse.ui.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.trousse.R
import com.trousse.tools.Tool
import com.trousse.ui.tool.ToolMessage

/**
 * Shows [content] once [tool] may use the camera, and asks for the permission before that. [feature] is the camera
 * that the tool needs, one of the FEATURE_CAMERA constants of [PackageManager].
 */
@Composable
fun CameraGate(
    tool: Tool,
    modifier: Modifier = Modifier,
    feature: String = PackageManager.FEATURE_CAMERA_ANY,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(feature)) {
        ToolMessage(tool, stringResource(R.string.no_camera), modifier)
        return
    }

    var granted by remember { mutableStateOf(context.hasCameraPermission()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        denied = !it
    }
    LaunchedEffect(Unit) {
        if (!granted && !asked) {
            asked = true
            request.launch(Manifest.permission.CAMERA)
        }
    }
    // The permission can also change in the system settings
    LifecycleResumeEffect(Unit) {
        granted = context.hasCameraPermission()
        onPauseOrDispose { }
    }

    if (granted) {
        content()
        return
    }
    ToolMessage(tool, stringResource(R.string.camera_permission_reason), modifier) {
        Button(onClick = { request.launch(Manifest.permission.CAMERA) }) {
            Text(stringResource(R.string.camera_permission_allow))
        }
        // After repeated denials Android no longer shows the dialog, so offer the settings as well
        if (denied) {
            FilledTonalButton(onClick = { context.openAppSettings() }) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    val uri = Uri.fromParts("package", packageName, null)
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
}
