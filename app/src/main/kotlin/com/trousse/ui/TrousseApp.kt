package com.trousse.ui

import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.trousse.tools.Tool
import com.trousse.tools.ToolCategory
import com.trousse.ui.dashboard.DashboardScreen
import com.trousse.ui.tool.ToolScreen

private const val DASHBOARD = "dashboard"
private const val TOOL_ID = "id"
private const val TOOL = "tool/{$TOOL_ID}"

/** These tools are used while the device turns, which must not turn the screen or restart the camera. */
private val FIXED_ORIENTATION = setOf(ToolCategory.MEASURE, ToolCategory.LIGHT)

private fun toolRoute(tool: Tool) = "tool/${tool.id}"

@Composable
fun TrousseApp(requestedTool: Tool?, onRequestHandled: () -> Unit) {
    val navController = rememberNavController()

    NavHost(navController, startDestination = DASHBOARD) {
        composable(DASHBOARD) {
            DashboardScreen(
                onOpen = { tool -> navController.navigate(toolRoute(tool)) { launchSingleTop = true } },
            )
        }
        composable(TOOL, arguments = listOf(navArgument(TOOL_ID) { type = NavType.StringType })) { entry ->
            Tool.fromId(entry.arguments?.getString(TOOL_ID))?.let { tool ->
                // Naming the target means this never leaves an empty screen after a double tap
                ToolScreen(tool, onBack = { navController.popBackStack(DASHBOARD, inclusive = false) })
            }
        }
    }

    val activity = LocalActivity.current
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentTool = Tool.fromId(currentEntry?.arguments?.getString(TOOL_ID))
    LaunchedEffect(activity, currentTool) {
        activity?.requestedOrientation = if (currentTool?.category in FIXED_ORIENTATION) {
            ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // After NavHost, because the graph has to be set before navigating
    LaunchedEffect(requestedTool) {
        if (requestedTool != null) {
            // Back always leads from a tool to the dashboard, also when a shortcut replaces an open tool
            navController.navigate(toolRoute(requestedTool)) { popUpTo(DASHBOARD) }
            onRequestHandled()
        }
    }
}
