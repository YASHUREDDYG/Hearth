package app.hearth.ui.screens.pulse

import androidx.lifecycle.ViewModel
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.core.telemetry.SystemTelemetry
import app.hearth.server.manager.BatteryThermalManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class PulseViewModel @Inject constructor(
    private val hardwareTelemetryManager: HardwareTelemetryManager,
    private val batteryThermalManager: BatteryThermalManager
) : ViewModel() {

    val telemetry: StateFlow<SystemTelemetry> = hardwareTelemetryManager.telemetry
    val thermalState: StateFlow<BatteryThermalState> = batteryThermalManager.thermalState

    fun killProcess(pid: Int) {
        try {
            // Process termination request hook
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
