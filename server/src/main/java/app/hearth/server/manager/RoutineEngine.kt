package app.hearth.server.manager

import app.hearth.core.model.ActionType
import app.hearth.core.model.AlertChannel
import app.hearth.core.model.AlertSeverity
import app.hearth.core.model.Routine
import app.hearth.core.model.TriggerType
import app.hearth.server.notifier.HealthAlertNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineEngine @Inject constructor(
    private val healthAlertNotifier: HealthAlertNotifier,
    private val snapshotManager: SnapshotManager,
    private val prootAlpineManager: ProotAlpineManager
) {
    private val _routines = MutableStateFlow<List<Routine>>(emptyList())
    val routines: StateFlow<List<Routine>> = _routines.asStateFlow()

    fun addRoutine(routine: Routine) {
        _routines.value = _routines.value + routine
    }

    fun removeRoutine(routineId: String) {
        _routines.value = _routines.value.filterNot { it.id == routineId }
    }

    fun toggleRoutine(routineId: String) {
        _routines.value = _routines.value.map {
            if (it.id == routineId) it.copy(isEnabled = !it.isEnabled) else it
        }
    }

    fun evaluateTriggers(currentTemp: Float, currentBattery: Int): List<Routine> {
        val triggered = mutableListOf<Routine>()
        _routines.value.filter { it.isEnabled }.forEach { routine ->
            when (routine.triggerType) {
                TriggerType.THERMAL_OVERHEAT -> {
                    if (currentTemp >= 45.0f) {
                        executeRoutineAction(routine)
                        triggered.add(routine)
                    }
                }
                TriggerType.BATTERY_THRESHOLD -> {
                    if (currentBattery >= 80) {
                        executeRoutineAction(routine)
                        triggered.add(routine)
                    }
                }
                TriggerType.SCHEDULED_TIME -> {
                    // Scheduled execution hook
                }
            }
        }
        return triggered
    }

    private fun executeRoutineAction(routine: Routine) {
        val updatedTimestamp = System.currentTimeMillis()
        _routines.value = _routines.value.map {
            if (it.id == routine.id) it.copy(lastTriggeredMillis = updatedTimestamp) else it
        }

        when (routine.actionType) {
            ActionType.TELEGRAM_ALERT -> {
                healthAlertNotifier.dispatchAlert(
                    title = "Routine Triggered: ${routine.name}",
                    message = "Trigger condition met: ${routine.triggerCondition}",
                    severity = AlertSeverity.WARNING,
                    channel = AlertChannel.BATTERY_HIGH_TEMP
                )
            }
            ActionType.SNAPSHOT_BACKUP -> {
                snapshotManager.createSnapshot(name = "Routine: ${routine.name}")
            }
            ActionType.RESTART_SERVICE -> {
                healthAlertNotifier.dispatchAlert(
                    title = "Routine Service Restart",
                    message = "Restarting services per routine rule: ${routine.name}",
                    severity = AlertSeverity.INFO,
                    channel = AlertChannel.SERVER_OFFLINE
                )
            }
            ActionType.RUN_ALPINE_CMD -> {
                prootAlpineManager.runInAlpine("apk update")
            }
        }
    }
}
