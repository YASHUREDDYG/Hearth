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
    private val defaultRoutines = listOf(
        Routine(
            id = "rt-01",
            name = "Thermal Overheat Protection",
            triggerType = TriggerType.THERMAL_OVERHEAT,
            triggerCondition = "Temperature > 45.0°C",
            actionType = ActionType.TELEGRAM_ALERT,
            actionDetail = "Send Telegram alert & throttle workload",
            isEnabled = true,
            lastTriggeredMillis = System.currentTimeMillis() - 14400000L
        ),
        Routine(
            id = "rt-02",
            name = "Nightly Snapshot Vault",
            triggerType = TriggerType.SCHEDULED_TIME,
            triggerCondition = "Daily at 02:00 AM",
            actionType = ActionType.SNAPSHOT_BACKUP,
            actionDetail = "Create automated full snapshot",
            isEnabled = true,
            lastTriggeredMillis = System.currentTimeMillis() - 43200000L
        ),
        Routine(
            id = "rt-03",
            name = "Battery Full Safety Pause",
            triggerType = TriggerType.BATTERY_THRESHOLD,
            triggerCondition = "Battery Level >= 80%",
            actionType = ActionType.RESTART_SERVICE,
            actionDetail = "Pause charging sentry & restart SSH",
            isEnabled = true,
            lastTriggeredMillis = null
        ),
        Routine(
            id = "rt-04",
            name = "Alpine Maintenance Sync",
            triggerType = TriggerType.SCHEDULED_TIME,
            triggerCondition = "Weekly on Sunday",
            actionType = ActionType.RUN_ALPINE_CMD,
            actionDetail = "apk update && apk upgrade",
            isEnabled = false,
            lastTriggeredMillis = null
        )
    )

    private val _routines = MutableStateFlow<List<Routine>>(defaultRoutines)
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
