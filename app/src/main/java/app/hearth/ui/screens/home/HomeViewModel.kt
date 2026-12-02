package app.hearth.ui.screens.home

import androidx.lifecycle.ViewModel
import app.hearth.core.model.AppTemplate
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.Snapshot
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.model.UserRole
import app.hearth.server.manager.BatteryThermalManager
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.repository.TemplateDeploymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val batteryThermalManager: BatteryThermalManager,
    private val templateDeploymentRepository: TemplateDeploymentRepository,
    private val snapshotManager: SnapshotManager
) : ViewModel() {

    private val _userRole = MutableStateFlow(UserRole.ADMIN)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    val batteryThermalState: StateFlow<BatteryThermalState> = batteryThermalManager.thermalState
    val templates: StateFlow<List<AppTemplate>> = templateDeploymentRepository.templates
    val snapshots: StateFlow<List<Snapshot>> = snapshotManager.snapshots
    val snapshotConfig: StateFlow<SnapshotConfig> = snapshotManager.snapshotConfig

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
