package com.example.dentalimumonitor

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.dentalimumonitor.data.TelemetryManager
import com.example.dentalimumonitor.ui.*
import com.example.dentalimumonitor.theme.*

@Composable
fun MainNavigation() {
    val context = LocalContext.current

    val telemetryManager = remember { TelemetryManager(context) }
    val viewModel = remember { TelemetryViewModel(telemetryManager) }

    val activeTab by viewModel.activeTab.collectAsState()
    val activeScreen by viewModel.activeScreen.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = LightBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding()
        ) {
            // Animated screen transitions
            AnimatedContent(
                targetState = Pair(activeTab, activeScreen),
                transitionSpec = {
                    fadeIn(tween(250)) togetherWith fadeOut(tween(200))
                },
                label = "screenTransition"
            ) { (tab, screen) ->
                when (tab) {
                    NavigationTab.HOME -> {
                        when (screen) {
                            AppScreen.CONNECT -> ConnectionScreen(viewModel = viewModel)
                            AppScreen.CALIBRATION -> CalibrationScreen(viewModel = viewModel)
                            AppScreen.MONITOR -> MonitorScreen(viewModel = viewModel)
                            AppScreen.REPORT -> ReportScreen(viewModel = viewModel)
                        }
                    }
                    NavigationTab.HISTORY -> {
                        HistoryScreen(viewModel = viewModel)
                    }
                    NavigationTab.SETTINGS -> {
                        SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
