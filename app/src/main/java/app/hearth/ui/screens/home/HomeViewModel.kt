package app.hearth.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.core.model.AppTemplate
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.Snapshot
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.model.UserRole
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.core.telemetry.SystemTelemetry
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.BatteryThermalManager
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.repository.TemplateDeploymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val batteryThermalManager: BatteryThermalManager,
    private val templateDeploymentRepository: TemplateDeploymentRepository,
    private val snapshotManager: SnapshotManager,
    private val hardwareTelemetryManager: HardwareTelemetryManager,
    private val httpServer: HearthHttpServer
) : ViewModel() {

    private val _userRole = MutableStateFlow(UserRole.ADMIN)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    val telemetry: StateFlow<SystemTelemetry> = hardwareTelemetryManager.telemetry
    val batteryThermalState: StateFlow<BatteryThermalState> = batteryThermalManager.thermalState
    val templates: StateFlow<List<AppTemplate>> = templateDeploymentRepository.templates
    val snapshots: StateFlow<List<Snapshot>> = snapshotManager.snapshots
    val snapshotConfig: StateFlow<SnapshotConfig> = snapshotManager.snapshotConfig

    val isServerRunning: Boolean get() = httpServer.isRunning
    val sessionPin: String get() = httpServer.sessionPin
    val sessionToken: String get() = httpServer.sessionToken

    init {
        viewModelScope.launch {
            hardwareTelemetryManager.telemetry.collectLatest { sys ->
                batteryThermalManager.evaluateState(
                    currentLevel = sys.batteryLevel,
                    currentTemp = sys.temperatureCelsius,
                    isCharging = sys.isCharging
                )
            }
        }
    }

    fun toggleUserRole() {
        _userRole.value = if (_userRole.value == UserRole.ADMIN) UserRole.FAMILY else UserRole.ADMIN
    }

    fun setUserRole(role: UserRole) {
        _userRole.value = role
    }

    fun toggleTemplate(templateId: String) {
        templateDeploymentRepository.toggleTemplateStatus(templateId)
    }

    fun createSnapshot() {
        snapshotManager.createSnapshot()
    }

    fun updateTelemetry(level: Int, temp: Float, charging: Boolean) {
        batteryThermalManager.evaluateState(level, temp, charging)
    }
}
