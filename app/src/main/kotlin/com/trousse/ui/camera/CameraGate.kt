package com.trousse.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.trousse.R
import com.trousse.tools.Tool
import com.trousse.ui.tool.PermissionGate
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
    if (!LocalContext.current.packageManager.hasSystemFeature(feature)) {
        ToolMessage(tool, stringResource(R.string.no_camera), modifier)
        return
    }
    PermissionGate(
        tool = tool,
        permission = Manifest.permission.CAMERA,
        reason = stringResource(R.string.camera_permission_reason),
        allow = stringResource(R.string.camera_permission_allow),
        modifier = modifier,
        content = content,
    )
}
