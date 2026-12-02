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
    private val _sentryConfig = MutableStateFlow(SentryConfig())
    val sentryConfig: StateFlow<SentryConfig> = _sentryConfig.asStateFlow()

    private val _thermalState = MutableStateFlow(BatteryThermalState())
    val thermalState: StateFlow<BatteryThermalState> = _thermalState.asStateFlow()

    fun updateConfig(config: SentryConfig) {
        _sentryConfig.value = config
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

        val shouldThrottle = isOverheated && config.autoThrottleOnOverheat
        val shouldHaltCharging = config.enableProtection && (isOverheated || isChargeLimitReached)
        val effectiveCharging = if (shouldHaltCharging) {
            false
        } else {
            isCharging
        }

        if (isRooted && config.enableProtection) {
            val enableChargeSysfs = !shouldHaltCharging
            val sysfsCmd = if (enableChargeSysfs) {
                "echo 1 > /sys/class/power_supply/battery/charging_enabled || echo 1 > /sys/class/power_supply/battery/battery_charging_enabled || echo 0 > /sys/class/power_supply/battery/store_mode"
            } else {
                "echo 0 > /sys/class/power_supply/battery/charging_enabled || echo 0 > /sys/class/power_supply/battery/battery_charging_enabled || echo 1 > /sys/class/power_supply/battery/store_mode"
            }
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    rootShellManager.execRoot(sysfsCmd)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        val newState = BatteryThermalState(
            batteryLevel = currentLevel,
            temperatureCelsius = currentTemp,
            isCharging = effectiveCharging,
            isThermalThrottling = shouldThrottle,
            safetyStatus = safetyStatus,
            chargeLimitPercent = config.targetThresholdPercent,
            isRootHardwareControlActive = isRooted && config.enableProtection
        )

        _thermalState.value = newState

        if (isOverheated) {
            healthAlertNotifier.dispatchAlert(
                title = "CRITICAL: Battery Overheat Warning",
                message = "Device temperature reached ${currentTemp}°C exceeding limit of ${config.maxTempCelsius}°C. Thermal throttling enabled.",
                severity = AlertSeverity.CRITICAL,
                channel = AlertChannel.BATTERY_HIGH_TEMP
            )
        } else if (isChargeLimitReached && isCharging) {
            healthAlertNotifier.dispatchAlert(
                title = "Battery Charge Limit Reached",
                message = "Battery reached target threshold ${currentLevel}%. Charging paused to protect battery health.",
                severity = AlertSeverity.WARNING,
                channel = AlertChannel.BATTERY_FULL
            )
        }

        return newState
    }
}
