package com.example.dentalimumonitor.ui

import androidx.lifecycle.ViewModel
import com.example.dentalimumonitor.data.ConnectionState
import com.example.dentalimumonitor.data.SessionReport
import com.example.dentalimumonitor.data.TelemetryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppScreen {
    CONNECT, CALIBRATION, MONITOR, REPORT
}

enum class NavigationTab {
    HOME, HISTORY, SETTINGS
}

class TelemetryViewModel(val telemetryManager: TelemetryManager) : ViewModel() {

    // Active Home Screen flow (navigates within the HOME tab workflow)
    private val _activeScreen = MutableStateFlow(AppScreen.CONNECT)
    val activeScreen: StateFlow<AppScreen> = _activeScreen.asStateFlow()

    // Active Tab flow (manages the bottom navigation tabs)
    private val _activeTab = MutableStateFlow(NavigationTab.HOME)
    val activeTab: StateFlow<NavigationTab> = _activeTab.asStateFlow()

    // Current session report to view
    private val _activeReport = MutableStateFlow<SessionReport?>(null)
    val activeReport: StateFlow<SessionReport?> = _activeReport.asStateFlow()

    // History of reports
    private val _reportsHistory = MutableStateFlow<List<SessionReport>>(emptyList())
    val reportsHistory: StateFlow<List<SessionReport>> = _reportsHistory.asStateFlow()

    fun navigateToScreen(screen: AppScreen) {
        _activeScreen.value = screen
    }

    fun navigateToTab(tab: NavigationTab) {
        _activeTab.value = tab
    }

    fun viewReport(report: SessionReport) {
        _activeReport.value = report
        _activeTab.value = NavigationTab.HOME
        _activeScreen.value = AppScreen.REPORT
    }

    fun saveReport(report: SessionReport) {
        val updatedList = _reportsHistory.value.toMutableList()
        updatedList.add(0, report) // add latest to the top
        _reportsHistory.value = updatedList
    }

    fun startSession() {
        telemetryManager.startSession()
        navigateToScreen(AppScreen.MONITOR)
    }

    fun endSession() {
        val report = telemetryManager.endSession()
        saveReport(report)
        _activeReport.value = report
        navigateToScreen(AppScreen.REPORT)
    }

    fun handleConnectClick(address: String, name: String) {
        telemetryManager.connect(address, name)
    }

    fun handleDisconnectClick() {
        telemetryManager.disconnect()
        navigateToScreen(AppScreen.CONNECT)
    }

    fun handleSetHomeClick() {
        telemetryManager.calibrateHome()
        startSession()
    }

    fun handleCancelCalibrationClick() {
        telemetryManager.resetCalibration()
        navigateToScreen(AppScreen.CONNECT)
    }

    fun handleNewSessionClick() {
        telemetryManager.resetCalibration()
        _activeReport.value = null
        navigateToScreen(AppScreen.CONNECT)
    }
}
