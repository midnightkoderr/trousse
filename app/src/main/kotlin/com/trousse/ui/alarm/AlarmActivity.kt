package com.trousse.ui.alarm

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trousse.R
import com.trousse.alarm.Alarm
import com.trousse.alarm.AlarmService
import com.trousse.alarm.formatTime
import com.trousse.alarm.isEmergencyPhrase
import com.trousse.ui.theme.TrousseTheme
import com.trousse.ui.tool.hasPermission

/** Shows the scanner that stops the ringing alarm, also over the lock screen. Leaving it does not stop the alarm. */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val alarm by AlarmService.ringing.collectAsStateWithLifecycle()
            // The choice of the colors is not readable before the first unlock
            TrousseTheme(wallpaperColors = false) {
                Surface(Modifier.fillMaxSize()) {
                    alarm?.let {
                        // Another alarm may follow directly, which needs its own scan
                        key(it.id) { RingingScreen(it) }
                    }
                }
            }
            LaunchedEffect(alarm) {
                if (alarm == null) finish()
            }
        }
    }
}

@Composable
private fun RingingScreen(alarm: Alarm) {
    val context = LocalContext.current
    var emergency by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .keepScreenOn()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(formatTime(context, alarm.time), style = MaterialTheme.typography.displayMedium)
        if (alarm.label.isNotBlank()) {
            Text(alarm.label, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        }
        val content = Modifier
            .weight(1f)
            .fillMaxWidth()
        if (emergency) {
            EmergencyStop(onStop = { AlarmService.stop(context, alarm.id) }, content)
        } else {
            Scanner(alarm, content)
        }
        if (alarm.snoozesLeft > 0) {
            FilledTonalButton(onClick = { AlarmService.snooze(context, alarm.id) }) {
                Text(stringResource(R.string.alarm_snooze, Alarm.SNOOZE_MINUTES, alarm.snoozesLeft))
            }
        }
        TextButton(onClick = { emergency = !emergency }) {
            Text(stringResource(if (emergency) R.string.alarm_back_to_scanner else R.string.alarm_cannot_scan))
        }
    }
}

@Composable
private fun Scanner(alarm: Alarm, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        // Asking for the permission has no place in a ringing alarm
        if (!context.hasPermission(Manifest.permission.CAMERA)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.alarm_no_camera), textAlign = TextAlign.Center)
            }
            return@Column
        }
        Text(stringResource(R.string.alarm_ringing_text), textAlign = TextAlign.Center)
        CodeScanner(
            onCode = { content ->
                val correct = alarm.code?.matches(content) == true
                if (correct) AlarmService.stop(context, alarm.id)
                correct
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large),
        )
    }
}

/** Always works, but takes longer than getting up. */
@Composable
private fun EmergencyStop(onStop: () -> Unit, modifier: Modifier = Modifier) {
    val phrase = stringResource(R.string.alarm_emergency_phrase)
    var typed by remember { mutableStateOf("") }
    Column(
        modifier.verticalScroll(rememberScrollState()),
        Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.alarm_emergency_hint), textAlign = TextAlign.Center)
        Text(phrase, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        OutlinedTextField(value = typed, onValueChange = { typed = it }, modifier = Modifier.fillMaxWidth())
        Button(onClick = onStop, enabled = isEmergencyPhrase(typed, phrase)) {
            Text(stringResource(R.string.alarm_stop))
        }
    }
}
