package com.trousse.ui.alarm

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trousse.R
import com.trousse.alarm.Alarm
import com.trousse.alarm.AlarmNotifications
import com.trousse.alarm.formatTime
import com.trousse.tools.Tool
import com.trousse.ui.camera.CameraGate
import com.trousse.ui.tool.ToolMessage
import com.trousse.ui.tool.hasPermission
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle

/** Tells [onInnerBack] how to go back inside this tool, or null if back leaves it. */
@Composable
fun QrAlarmTool(
    onInnerBack: ((() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AlarmViewModel = viewModel(factory = AlarmViewModel.Factory),
) {
    val inner = viewModel.page != AlarmPage.LIST
    BackHandler(enabled = inner, onBack = viewModel::back)
    DisposableEffect(inner) {
        onInnerBack(if (inner) viewModel::back else null)
        onDispose { onInnerBack(null) }
    }

    when (viewModel.page) {
        AlarmPage.LIST -> AlarmList(viewModel, modifier)
        AlarmPage.EDIT -> AlarmEditor(viewModel, modifier)
        AlarmPage.CHOOSE_CODE -> ScanPage(
            hint = stringResource(R.string.alarm_choose_hint),
            onCode = {
                viewModel.chooseCode(it)
                true
            },
            modifier = modifier,
        )
        AlarmPage.TEST_CODE -> ScanPage(
            hint = stringResource(R.string.alarm_test_hint),
            onCode = viewModel::testCode,
            modifier = modifier,
        )
    }
}

@Composable
private fun ScanPage(hint: String, onCode: (String) -> Boolean, modifier: Modifier = Modifier) {
    CameraGate(Tool.QR_ALARM, modifier) {
        Column(modifier) {
            Text(
                hint,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                textAlign = TextAlign.Center,
            )
            CodeScanner(
                onCode,
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AlarmList(viewModel: AlarmViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val alarms by viewModel.all.collectAsStateWithLifecycle()
    val stored = alarms ?: return
    // The answer does not matter here: the list warns about notifications, and the scanner asks for the camera again
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.edit(Alarm())
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (stored.isEmpty()) {
            ToolMessage(Tool.QR_ALARM, stringResource(R.string.alarm_introduction), Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Warnings() }
                items(stored, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onOpen = { viewModel.edit(alarm) },
                        onEnabledChange = { viewModel.setEnabled(alarm, it) },
                    )
                }
            }
        }
        Button(
            onClick = {
                val missing = listOf(Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.CAMERA)
                    .filterNot(context::hasPermission)
                if (stored.isEmpty() && missing.isNotEmpty()) {
                    request.launch(missing.toTypedArray())
                } else {
                    viewModel.edit(Alarm())
                }
            },
            modifier = Modifier.padding(16.dp),
        ) {
            Text(stringResource(R.string.alarm_add))
        }
    }
}

@Composable
private fun AlarmCard(alarm: Alarm, onOpen: () -> Unit, onEnabledChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    // Otherwise turning a snoozed alarm off would be a way around its code
    val snoozed = alarm.isSnoozed(Instant.now())
    val time = formatTime(context, alarm.time)
    ElevatedCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .clickable(enabled = !snoozed, onClick = onOpen)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(time, style = MaterialTheme.typography.displaySmall)
                Text(daysText(alarm), style = MaterialTheme.typography.bodyMedium)
                if (alarm.label.isNotBlank()) Text(alarm.label, style = MaterialTheme.typography.bodyMedium)
                val status = when {
                    snoozed -> {
                        val until = Instant.ofEpochMilli(alarm.snoozedUntil ?: 0).atZone(ZoneId.systemDefault())
                        stringResource(R.string.alarm_snoozed_until, formatTime(context, until.toLocalTime()))
                    }
                    !alarm.canBeEnabled -> stringResource(R.string.alarm_needs_test)
                    else -> null
                }
                if (status != null) {
                    Text(
                        status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Switch(
                checked = alarm.enabled || snoozed,
                onCheckedChange = {
                    haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onEnabledChange(it)
                },
                modifier = Modifier.semantics { contentDescription = time },
                enabled = alarm.canBeEnabled && !snoozed,
            )
        }
    }
}

@Composable
private fun daysText(alarm: Alarm): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (alarm.days.size) {
        0 -> stringResource(R.string.alarm_once)
        7 -> stringResource(R.string.alarm_every_day)
        else -> alarm.days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT, locale) }
    }
}

/** Says what keeps the scanner from opening when an alarm rings, with a way to the setting. */
@Composable
private fun Warnings() {
    val context = LocalContext.current
    val notifications = remember(context) { AlarmNotifications(context) }
    var notificationsEnabled by remember { mutableStateOf(notifications.areEnabled) }
    var canFillScreen by remember { mutableStateOf(notifications.canFillScreen) }
    LifecycleResumeEffect(Unit) {
        notificationsEnabled = notifications.areEnabled
        canFillScreen = notifications.canFillScreen
        onPauseOrDispose { }
    }
    if (!notificationsEnabled) {
        Warning(stringResource(R.string.alarm_notifications_off)) {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    } else if (!canFillScreen) {
        Warning(stringResource(R.string.alarm_full_screen_off)) { context.openFullScreenSettings() }
    }
}

private fun Context.openFullScreenSettings() {
    val uri = Uri.fromParts("package", packageName, null)
    startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, uri))
}

@Composable
private fun Warning(text: String, onOpenSettings: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text(text)
            TextButton(onClick = onOpenSettings, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.open_settings))
            }
        }
    }
}
