package app.hearth.core.model

enum class SafetyStatus {
    NORMAL,
    WARNING,
    CRITICAL
}

data class BatteryThermalState(
    val batteryLevel: Int = 75,
    val temperatureCelsius: Float = 32.5f,
    val isCharging: Boolean = true,
    val isThermalThrottling: Boolean = false,
    val safetyStatus: SafetyStatus = SafetyStatus.NORMAL,
    val chargeLimitPercent: Int = 80,
    val isRootHardwareControlActive: Boolean = false
)

data class SentryConfig(
    val targetThresholdPercent: Int = 80,
    val maxTempCelsius: Float = 45.0f,
    val enableProtection: Boolean = true,
    val autoThrottleOnOverheat: Boolean = true
)
