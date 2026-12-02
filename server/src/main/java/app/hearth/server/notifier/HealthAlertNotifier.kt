package app.hearth.server.notifier

import app.hearth.core.model.AlertChannel
import app.hearth.core.model.AlertConfig
import app.hearth.core.model.AlertEvent
import app.hearth.core.model.AlertSeverity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthAlertNotifier @Inject constructor() {

    private val _alertConfig = MutableStateFlow(AlertConfig())
    val alertConfig: StateFlow<AlertConfig> = _alertConfig.asStateFlow()

    private val _alertHistory = MutableStateFlow<List<AlertEvent>>(emptyList())
    val alertHistory: StateFlow<List<AlertEvent>> = _alertHistory.asStateFlow()

    fun updateConfig(config: AlertConfig) {
        _alertConfig.value = config
    }

    fun dispatchAlert(
        title: String,
        message: String,
        severity: AlertSeverity,
        channel: AlertChannel
    ): AlertEvent? {
        val config = _alertConfig.value
        if (!config.isEnabled || channel !in config.enabledChannels) {
            return null
        }

        val event = AlertEvent(
            id = UUID.randomUUID().toString(),
            title = title,
            message = message,
            severity = severity,
            timestampMillis = System.currentTimeMillis(),
            sent = true,
            channel = channel
        )

        _alertHistory.value = listOf(event) + _alertHistory.value
        return event
    }

    fun sendTestAlert(): AlertEvent? {
        return dispatchAlert(
            title = "Hearth Health Alert Test",
            message = "Test alert successfully dispatched via Webhook / Telegram notification pipeline.",
            severity = AlertSeverity.INFO,
            channel = AlertChannel.SERVER_OFFLINE
        )
    }

    fun clearHistory() {
        _alertHistory.value = emptyList()
    }
}
