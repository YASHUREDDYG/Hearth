package app.hearth.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import app.hearth.core.model.AlertConfig
import app.hearth.core.model.AlertEvent
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.SentryConfig
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.root.RootShellManager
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
    @param:ApplicationContext private val context: Context,
    private val batteryThermalManager: BatteryThermalManager,
    private val healthAlertNotifier: HealthAlertNotifier,
    private val snapshotManager: SnapshotManager,
    private val httpServer: HearthHttpServer,
    private val rootShellManager: RootShellManager
) : ViewModel() {

    val sentryConfig: StateFlow<SentryConfig> = batteryThermalManager.sentryConfig
    val alertConfig: StateFlow<AlertConfig> = healthAlertNotifier.alertConfig
    val snapshotConfig: StateFlow<SnapshotConfig> = snapshotManager.snapshotConfig
    val alertHistory: StateFlow<List<AlertEvent>> = healthAlertNotifier.alertHistory
    val isRooted: StateFlow<Boolean> = rootShellManager.isRooted
    val batteryThermalState: StateFlow<BatteryThermalState> = batteryThermalManager.thermalState

    val isServerRunning: Boolean get() = try { httpServer.isRunning } catch (_: Exception) { false }
    val sessionPin: String get() = try { httpServer.sessionPin } catch (_: Exception) { "******" }
    val sessionToken: String get() = try { httpServer.sessionToken } catch (_: Exception) { "" }

    fun toggleServer(enable: Boolean) {
        try {
            if (enable) {
                HearthServerService.startService(context)
            } else {
                HearthServerService.stopService(context)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun updateSentryConfig(config: SentryConfig) {
        try {
            batteryThermalManager.updateConfig(config)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun updateAlertConfig(config: AlertConfig) {
        try {
            healthAlertNotifier.updateConfig(config)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun selectBackupFolder(uri: android.net.Uri) {
        context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        context.getSharedPreferences("backup-destination", Context.MODE_PRIVATE)
            .edit().putString("tree", uri.toString()).apply()
        snapshotManager.updateConfig(snapshotConfig.value.copy(backupTarget = app.hearth.core.model.BackupTarget.REMOTE_CLOUD))
    }

    fun updateSnapshotConfig(config: SnapshotConfig) {
        try {
            snapshotManager.updateConfig(config)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun sendTestAlert(): AlertEvent? {
        return try {
            healthAlertNotifier.sendTestAlert()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearAlertHistory() {
        try {
            healthAlertNotifier.clearHistory()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
