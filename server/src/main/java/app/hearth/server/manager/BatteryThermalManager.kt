package app.hearth.server.manager

import app.hearth.core.model.AlertChannel
import app.hearth.core.model.AlertSeverity
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.SafetyStatus
import app.hearth.core.model.SentryConfig
import app.hearth.core.root.RootShellManager
import app.hearth.server.notifier.HealthAlertNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BatteryThermalManager @Inject constructor(
    private val healthAlertNotifier: HealthAlertNotifier,
    private val rootShellManager: RootShellManager
) {
    @Volatile private var rootPermissionRequestStarted = false
    @Volatile private var chargingPausedByHearth = false

    private val _sentryConfig = MutableStateFlow(SentryConfig())
    val sentryConfig: StateFlow<SentryConfig> = _sentryConfig.asStateFlow()

    private val _thermalState = MutableStateFlow(BatteryThermalState())
    val thermalState: StateFlow<BatteryThermalState> = _thermalState.asStateFlow()

    fun updateConfig(config: SentryConfig) {
        _sentryConfig.value = config
        if (config.enableProtection && rootShellManager.isDeviceRooted() &&
            !rootShellManager.isRootAccessGranted.value && !rootPermissionRequestStarted
        ) {
            rootPermissionRequestStarted = true
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    rootShellManager.requestRootPermission()
                } finally {
                    rootPermissionRequestStarted = false
                    evaluateState(
                        currentLevel = _thermalState.value.batteryLevel,
                        currentTemp = _thermalState.value.temperatureCelsius,
                        isCharging = _thermalState.value.isCharging
                    )
                }
            }
        }
        evaluateState(
            currentLevel = _thermalState.value.batteryLevel,
            currentTemp = _thermalState.value.temperatureCelsius,
            isCharging = _thermalState.value.isCharging
        )
    }

    fun evaluateState(
        currentLevel: Int,
        currentTemp: Float,
        isCharging: Boolean
    ): BatteryThermalState {
        val config = _sentryConfig.value
        val isOverheated = currentTemp >= config.maxTempCelsius
        val isChargeLimitReached = currentLevel >= config.targetThresholdPercent
        val isRooted = rootShellManager.isDeviceRooted()

        val safetyStatus = when {
            isOverheated -> SafetyStatus.CRITICAL
            isChargeLimitReached -> SafetyStatus.WARNING
            else -> SafetyStatus.NORMAL
        }

        val hasValidTelemetry = currentLevel in 0..100 && currentTemp >= 0f
        val shouldThrottle = false
        val shouldHaltCharging = config.enableProtection && (isOverheated || isChargeLimitReached)
        val rootControlAvailable = isRooted && rootShellManager.isRootAccessGranted.value && config.enableProtection
        val shouldApplyHardwareLimit = rootControlAvailable && hasValidTelemetry && shouldHaltCharging
        if ((shouldApplyHardwareLimit && !chargingPausedByHearth) || (!shouldApplyHardwareLimit && chargingPausedByHearth)) {
            CoroutineScope(Dispatchers.IO).launch {
                val value = if (shouldApplyHardwareLimit) "0" else "1"
                val command = """
                    if echo $value > /sys/class/power_supply/battery/charging_enabled 2>/dev/null; then
                      test "$(cat /sys/class/power_supply/battery/charging_enabled 2>/dev/null)" = "$value"
                    elif echo $value > /sys/class/power_supply/battery/battery_charging_enabled 2>/dev/null; then
                      test "$(cat /sys/class/power_supply/battery/battery_charging_enabled 2>/dev/null)" = "$value"
                    else
                      exit 1
                    fi
                """.trimIndent()
                try {
                    val result = rootShellManager.execRoot(command)
                    if (result.exitCode == 0) {
                        chargingPausedByHearth = shouldApplyHardwareLimit
                        _thermalState.value = _thermalState.value.copy(isRootHardwareControlActive = chargingPausedByHearth)
                    }
                } catch (_: Exception) {
                    // Keep the last known applied state; do not report a successful hardware change.
                }
            }
        }

        val newState = BatteryThermalState(
            batteryLevel = currentLevel,
            temperatureCelsius = currentTemp,
            isCharging = isCharging,
            isThermalThrottling = shouldThrottle,
            safetyStatus = safetyStatus,
            chargeLimitPercent = config.targetThresholdPercent,
            isRootHardwareControlActive = chargingPausedByHearth
        )

        val wasOverheated = _thermalState.value.temperatureCelsius >= config.maxTempCelsius
        val wasChargeLimitReached = _thermalState.value.batteryLevel >= config.targetThresholdPercent
        _thermalState.value = newState

        if (isOverheated && !wasOverheated) {
            healthAlertNotifier.dispatchAlert(
                title = "CRITICAL: Battery Overheat Warning",
                message = "Device temperature reached ${currentTemp}°C, above the configured limit of ${config.maxTempCelsius}°C. Hearth cannot throttle CPU frequency.",
                severity = AlertSeverity.CRITICAL,
                channel = AlertChannel.BATTERY_HIGH_TEMP
            )
        } else if (isChargeLimitReached && isCharging && !wasChargeLimitReached) {
            healthAlertNotifier.dispatchAlert(
                title = "Battery Charge Limit Reached",
                message = "Battery reached target threshold ${currentLevel}%. Charging control is attempted only when protection is enabled on a compatible rooted device.",
                severity = AlertSeverity.WARNING,
                channel = AlertChannel.BATTERY_FULL
            )
        }

        return newState
    }
}
