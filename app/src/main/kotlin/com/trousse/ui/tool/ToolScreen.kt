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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.trousse.R
import com.trousse.tools.Tool
import com.trousse.ui.measure.CompassTool
import com.trousse.ui.measure.LevelTool
import com.trousse.ui.measure.ProtractorTool
import com.trousse.ui.measure.RulerTool

/** The frame around every tool. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolScreen(tool: Tool, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(tool.title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            else -> ToolMessage(tool, stringResource(R.string.tool_not_ready), modifier)
        }
    }
}
