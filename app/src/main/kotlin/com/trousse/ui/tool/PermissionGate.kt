package com.trousse.ui.tool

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

/**
 * Shows [content] once [tool] has the [permission], and asks for it before that. [reason] says what it is for and
 * [allow] is the label of the button that asks again.
 */
@Composable
fun PermissionGate(
    tool: Tool,
    permission: String,
    reason: String,
    allow: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.hasPermission(permission)) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        denied = !it
    }
    LaunchedEffect(Unit) {
        if (!granted && !asked) {
            asked = true
            request.launch(permission)
        }
    }
    // The permission can also change in the system settings
    LifecycleResumeEffect(Unit) {
        granted = context.hasPermission(permission)
        onPauseOrDispose { }
    }

    if (granted) {
        content()
        return
    }
    ToolMessage(tool, reason, modifier) {
        Button(onClick = { request.launch(permission) }) { Text(allow) }
        // After repeated denials Android no longer shows the dialog, so offer the settings as well
        if (denied) {
            FilledTonalButton(onClick = { context.openAppSettings() }) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}

fun Context.hasPermission(permission: String): Boolean =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    val uri = Uri.fromParts("package", packageName, null)
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
}
