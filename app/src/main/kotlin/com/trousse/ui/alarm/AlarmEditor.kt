package com.trousse.ui.alarm

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.alarm.Alarm
import com.trousse.alarm.formatTime
import com.trousse.ui.tool.ChoiceChips
import com.trousse.ui.tool.ToggleChip
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val RAMP_SECONDS = listOf(0, 15, 30, 60)
private val SNOOZE_LIMITS = listOf(0, 1, 2, 3)
private val TIMEOUT_MINUTES = listOf(5, 10, 20, 30)

@Composable
fun AlarmEditor(viewModel: AlarmViewModel, modifier: Modifier = Modifier) {
    val alarm = viewModel.draft
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        TimeButton(alarm.time, onTimeChange = { viewModel.change { copy(time = it) } })
        DayChips(alarm.days, onDaysChange = { viewModel.change { copy(days = it) } })
        OutlinedTextField(
            value = alarm.label,
            onValueChange = { viewModel.change { copy(label = it) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.alarm_label)) },
            singleLine = true,
        )
        CodeSection(viewModel)
        Section(stringResource(R.string.alarm_sound)) {
            SoundButton(alarm.sound, onSoundChange = { viewModel.change { copy(sound = it) } })
            ToggleChip(
                checked = alarm.vibrate,
                onCheckedChange = { viewModel.change { copy(vibrate = it) } },
                label = stringResource(R.string.alarm_vibrate),
            )
        }
        Section(stringResource(R.string.alarm_ramp)) {
            ChoiceChips(RAMP_SECONDS, alarm.rampSeconds, { viewModel.change { copy(rampSeconds = it) } }) {
                if (it == 0) stringResource(R.string.alarm_off) else stringResource(R.string.alarm_seconds, it)
            }
        }
        Section(stringResource(R.string.alarm_snoozes, Alarm.SNOOZE_MINUTES)) {
            ChoiceChips(SNOOZE_LIMITS, alarm.snoozeLimit, { viewModel.change { copy(snoozeLimit = it) } }) {
                if (it == 0) stringResource(R.string.alarm_off) else stringResource(R.string.alarm_times, it)
            }
        }
        Section(stringResource(R.string.alarm_timeout)) {
            ChoiceChips(TIMEOUT_MINUTES, alarm.timeoutMinutes, { viewModel.change { copy(timeoutMinutes = it) } }) {
                stringResource(R.string.alarm_minutes, it)
            }
        }
        if (viewModel.saveFailed) {
            Text(stringResource(R.string.alarm_save_failed), color = MaterialTheme.colorScheme.error)
        }
        if (!alarm.canBeEnabled) {
            Text(stringResource(R.string.alarm_stays_off), style = MaterialTheme.typography.bodyMedium)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp, Alignment.End)) {
            if (alarm.id != 0) {
                TextButton(onClick = viewModel::delete) { Text(stringResource(R.string.alarm_delete)) }
            }
            Button(onClick = viewModel::save) { Text(stringResource(R.string.alarm_save)) }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeButton(time: LocalTime, onTimeChange: (LocalTime) -> Unit) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text(formatTime(context, time), style = MaterialTheme.typography.displayLarge)
    }
    if (open) {
        val state = rememberTimePickerState(time.hour, time.minute, DateFormat.is24HourFormat(context))
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeChange(LocalTime.of(state.hour, state.minute))
                        open = false
                    },
                ) {
                    Text(stringResource(R.string.done))
                }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state) },
        )
    }
}

@Composable
private fun DayChips(days: Set<DayOfWeek>, onDaysChange: (Set<DayOfWeek>) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val first = WeekFields.of(locale).firstDayOfWeek
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        List(7) { first.plus(it.toLong()) }.forEach { day ->
            ToggleChip(
                checked = day in days,
                onCheckedChange = { onDaysChange(if (it) days + day else days - day) },
                label = day.getDisplayName(TextStyle.SHORT, locale),
            )
        }
    }
}

@Composable
private fun SoundButton(sound: String?, onSoundChange: (String?) -> Unit) {
    val context = LocalContext.current
    val defaultSound = Settings.System.DEFAULT_ALARM_ALERT_URI
    val current = sound?.let(Uri::parse) ?: defaultSound
    val title by produceState("", current) {
        value = withContext(Dispatchers.IO) { soundTitle(context, current) }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val picked = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            onSoundChange(picked?.takeIf { it != defaultSound }?.toString())
        }
    }
    FilledTonalButton(
        onClick = {
            picker.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultSound)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current),
            )
        },
    ) {
        Text(title)
    }
}

private fun soundTitle(context: Context, uri: Uri): String {
    val title = try {
        RingtoneManager.getRingtone(context, uri)?.getTitle(context)
    } catch (_: RuntimeException) {
        // The app that has the sound can fail in any way
        null
    }
    return title ?: context.getString(R.string.alarm_sound)
}

/** Chooses, shows and tests the code that stops the alarm. */
@Composable
private fun CodeSection(viewModel: AlarmViewModel) {
    val alarm = viewModel.draft
    Section(stringResource(R.string.alarm_code)) {
        Text(
            stringResource(
                when {
                    alarm.code == null -> R.string.alarm_code_missing
                    alarm.codeTested -> R.string.alarm_code_works
                    else -> R.string.alarm_code_untested
                },
            ),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (alarm.code != null && !alarm.codeTested) {
                Button(onClick = { viewModel.open(AlarmPage.TEST_CODE) }) {
                    Text(stringResource(R.string.alarm_code_test))
                }
            }
            FilledTonalButton(onClick = { viewModel.open(AlarmPage.CHOOSE_CODE) }) {
                Text(stringResource(R.string.alarm_code_scan))
            }
            FilledTonalButton(onClick = viewModel::createCode) {
                Text(stringResource(R.string.alarm_code_create))
            }
        }
        viewModel.createdCode?.let { CreatedCode(it, Modifier.fillMaxWidth()) }
    }
}
