package app.hearth.core.model

enum class SafetyStatus {
    NORMAL,
    WARNING,
    CRITICAL
}

data class BatteryThermalState(
    val batteryLevel: Int = -1,
    val temperatureCelsius: Float = -1.0f,
    val isCharging: Boolean = false,
    val isThermalThrottling: Boolean = false,
    val safetyStatus: SafetyStatus = SafetyStatus.NORMAL,
    val chargeLimitPercent: Int = 80,
    val isRootHardwareControlActive: Boolean = false
)

data class SentryConfig(
    val targetThresholdPercent: Int = 80,
    val maxTempCelsius: Float = 45.0f,
    val enableProtection: Boolean = false,
    val autoThrottleOnOverheat: Boolean = false
)
