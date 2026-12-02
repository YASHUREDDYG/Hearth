package app.hearth.core.model

enum class AlertChannel {
    BATTERY_HIGH_TEMP,
    BATTERY_FULL,
    SERVER_OFFLINE,
    STORAGE_LOW
}

enum class AlertSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class AlertConfig(
    val webhookUrl: String = "",
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val enabledChannels: Set<AlertChannel> = AlertChannel.entries.toSet(),
    val isEnabled: Boolean = true
)

data class AlertEvent(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity = AlertSeverity.WARNING,
    val timestampMillis: Long = System.currentTimeMillis(),
    val sent: Boolean = true,
    val channel: AlertChannel
)
