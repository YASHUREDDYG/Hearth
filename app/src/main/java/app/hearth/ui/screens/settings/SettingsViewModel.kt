package app.hearth.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import app.hearth.core.model.AlertConfig
import app.hearth.core.model.AlertEvent
import app.hearth.core.model.SentryConfig
import app.hearth.core.model.SnapshotConfig
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.BatteryThermalManager
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.notifier.HealthAlertNotifier
import app.hearth.server.service.HearthServerService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val batteryThermalManager: BatteryThermalManager,
    private val healthAlertNotifier: HealthAlertNotifier,
    private val snapshotManager: SnapshotManager,
    private val httpServer: HearthHttpServer
) : ViewModel() {

    val sentryConfig: StateFlow<SentryConfig> = batteryThermalManager.sentryConfig
    val alertConfig: StateFlow<AlertConfig> = healthAlertNotifier.alertConfig
    val snapshotConfig: StateFlow<SnapshotConfig> = snapshotManager.snapshotConfig
    val alertHistory: StateFlow<List<AlertEvent>> = healthAlertNotifier.alertHistory

    val isServerRunning: Boolean get() = httpServer.isRunning
    val sessionPin: String get() = httpServer.sessionPin
    val sessionToken: String get() = httpServer.sessionToken

    fun toggleServer(enable: Boolean) {
        if (enable) {
            HearthServerService.startService(context)
        } else {
            HearthServerService.stopService(context)
        }
    }

    fun updateSentryConfig(config: SentryConfig) {
        batteryThermalManager.updateConfig(config)
    }

    fun updateAlertConfig(config: AlertConfig) {
        healthAlertNotifier.updateConfig(config)
    }

    fun updateSnapshotConfig(config: SnapshotConfig) {
        snapshotManager.updateConfig(config)
    }

    fun sendTestAlert(): AlertEvent? {
        return healthAlertNotifier.sendTestAlert()
    }

    fun clearAlertHistory() {
        healthAlertNotifier.clearHistory()
    }
}
