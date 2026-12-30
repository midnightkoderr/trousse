package com.trousse

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trousse.alarm.AlarmService
import com.trousse.tools.Tool
import com.trousse.tools.ToolShortcuts
import com.trousse.ui.TrousseApp
import com.trousse.ui.alarm.AlarmActivity
import com.trousse.ui.theme.TrousseTheme

class MainActivity : ComponentActivity() {
    /** A tool that a shortcut asked for and that is not on screen yet. */
    private var requestedTool by mutableStateOf<Tool?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A recreated activity still has its old intent, but restores its own screen
        if (savedInstanceState == null) requestedTool = ToolShortcuts.toolOf(intent)

        val repository = (application as TrousseApplication).preferences
        setContent {
            val preferences by repository.preferences.collectAsStateWithLifecycle(initialValue = null)
            // Nothing is drawn for the moment it takes to load, so that the wrong colors never flash up
            val loaded = preferences ?: return@setContent

            TrousseTheme(wallpaperColors = loaded.wallpaperColors) {
                TrousseApp(
                    requestedTool = requestedTool,
                    onRequestHandled = { requestedTool = null },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // The scanner stays reachable without its notification
        if (AlarmService.ringing.value != null) startActivity(Intent(this, AlarmActivity::class.java))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ToolShortcuts.toolOf(intent)?.let { requestedTool = it }
    }
}
