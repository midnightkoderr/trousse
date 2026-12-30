package com.trousse.ui.tool

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.trousse.R
import com.trousse.tools.Tool
import com.trousse.ui.alarm.QrAlarmTool
import com.trousse.ui.audio.SoundMeterTool
import com.trousse.ui.audio.TunerTool
import com.trousse.ui.convert.ConverterTool
import com.trousse.ui.light.ColorPickerTool
import com.trousse.ui.light.FlashlightTool
import com.trousse.ui.light.MagnifierTool
import com.trousse.ui.light.MirrorTool
import com.trousse.ui.light.ScreenLight
import com.trousse.ui.measure.CompassTool
import com.trousse.ui.measure.LevelTool
import com.trousse.ui.measure.ProtractorTool
import com.trousse.ui.measure.RulerTool

/** The frame around every tool. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScreen(tool: Tool, onBack: () -> Unit) {
    var screenLight by rememberSaveable { mutableStateOf(false) }
    if (screenLight) {
        ScreenLight(onClose = { screenLight = false })
        return
    }

    // Leads to the previous page of a tool that has more than one
    var innerBack by remember { mutableStateOf<(() -> Unit)?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(tool.title)) },
                navigationIcon = {
                    IconButton(onClick = { (innerBack ?: onBack)() }) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        val modifier = Modifier
            .padding(padding)
            .fillMaxSize()
        when (tool) {
            Tool.RULER -> RulerTool(modifier)
            Tool.LEVEL -> LevelTool(modifier)
            Tool.COMPASS -> CompassTool(modifier)
            Tool.PROTRACTOR -> ProtractorTool(modifier)
            Tool.FLASHLIGHT -> FlashlightTool(onScreenLight = { screenLight = true }, modifier)
            Tool.MAGNIFIER -> MagnifierTool(modifier)
            Tool.MIRROR -> MirrorTool(modifier)
            Tool.COLOR_PICKER -> ColorPickerTool(modifier)
            Tool.SOUND_METER -> SoundMeterTool(modifier)
            Tool.TUNER -> TunerTool(modifier)
            Tool.CONVERTER -> ConverterTool(modifier)
            Tool.QR_ALARM -> QrAlarmTool(onInnerBack = { innerBack = it }, modifier)
        }
    }
}
