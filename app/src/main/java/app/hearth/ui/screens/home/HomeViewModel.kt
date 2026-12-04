package app.hearth.ui.screens.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.core.model.AppTemplate
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.NodeEndpoint
import app.hearth.core.model.Snapshot
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.model.TunnelStatus
import app.hearth.core.model.UserRole
import app.hearth.core.root.RootShellManager
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.core.telemetry.SystemTelemetry
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.BatteryThermalManager
import app.hearth.server.manager.MultiNodeNetworkManager
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.manager.TunnelManager
import app.hearth.server.repository.TemplateDeploymentRepository
import app.hearth.server.service.HearthServerService
import app.hearth.server.state.HearthServerState
import app.hearth.server.state.ServerStateInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val batteryThermalManager: BatteryThermalManager,
    private val templateDeploymentRepository: TemplateDeploymentRepository,
    private val snapshotManager: SnapshotManager,
    private val hardwareTelemetryManager: HardwareTelemetryManager,
    private val httpServer: HearthHttpServer,
    private val rootShellManager: RootShellManager,
    private val tunnelManager: TunnelManager,
    private val multiNodeNetworkManager: MultiNodeNetworkManager
) : ViewModel() {

    private val _userRole = MutableStateFlow(UserRole.ADMIN)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    val telemetry: StateFlow<SystemTelemetry> = hardwareTelemetryManager.telemetry
    val batteryThermalState: StateFlow<BatteryThermalState> = batteryThermalManager.thermalState
    val templates: StateFlow<List<AppTemplate>> = templateDeploymentRepository.templates
    val snapshots: StateFlow<List<Snapshot>> = snapshotManager.snapshots
    val snapshotConfig: StateFlow<SnapshotConfig> = snapshotManager.snapshotConfig
    val isRooted: StateFlow<Boolean> = rootShellManager.isRooted
    val tunnelStatus: StateFlow<TunnelStatus> = tunnelManager.tunnelStatus
    val nodeEndpoints: StateFlow<List<NodeEndpoint>> = multiNodeNetworkManager.nodeEndpoints
    val serverState: StateFlow<ServerStateInfo> = HearthServerState.serverState

    val isServerRunning: Boolean get() = serverState.value.isRunning || (try { httpServer.isRunning } catch (_: Exception) { false })
    val activeUrl: String get() = if (serverState.value.activeUrl.isNotBlank()) serverState.value.activeUrl else if (isServerRunning && !telemetry.value.deviceIp.contains("Disconnected")) "http://${telemetry.value.deviceIp}:$port" else if (isServerRunning) "http://127.0.0.1:$port" else ""
    val sessionPin: String get() = if (serverState.value.activePin.isNotBlank()) serverState.value.activePin else (try { httpServer.sessionPin } catch (_: Exception) { "******" })
    val sessionToken: String get() = try { httpServer.sessionToken } catch (_: Exception) { "" }
    val port: Int get() = if (serverState.value.port != 0) serverState.value.port else (try { httpServer.port } catch (_: Exception) { 8080 })

    init {
        try {
            multiNodeNetworkManager.scanActiveInterfaces()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        viewModelScope.launch {
            try {
                hardwareTelemetryManager.telemetry.collectLatest { sys ->
                    try {
                        batteryThermalManager.evaluateState(
                            currentLevel = sys.batteryLevel,
                            currentTemp = sys.temperatureCelsius,
                            isCharging = sys.isCharging
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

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

    fun toggleGlobalTunnel(enable: Boolean) {
        if (enable) {
            tunnelManager.setConnectingState()
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (enable) {
                    val url = tunnelManager.startGlobalTunnel()
                    multiNodeNetworkManager.updateGlobalRelayState(true, url)
                } else {
                    tunnelManager.stopGlobalTunnel()
                    multiNodeNetworkManager.updateGlobalRelayState(false, "")
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun toggleUserRole() {
        try {
            _userRole.value = if (_userRole.value == UserRole.ADMIN) UserRole.FAMILY else UserRole.ADMIN
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setUserRole(role: UserRole) {
        try {
            _userRole.value = role
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun toggleTemplate(templateId: String) {
        try {
            templateDeploymentRepository.toggleTemplateStatus(templateId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun createSnapshot() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                snapshotManager.createSnapshot()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateTelemetry(level: Int, temp: Float, charging: Boolean) {
        try {
            batteryThermalManager.evaluateState(level, temp, charging)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
