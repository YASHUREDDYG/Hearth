package app.hearth.server.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ServerStateInfo(
    val isRunning: Boolean = false,
    val activeUrl: String = "",
    val activePin: String = "",
    val port: Int = 8080,
    val deviceIp: String = "127.0.0.1"
)

object HearthServerState {
    const val ACTION_STATE_CHANGED = "app.hearth.server.STATE_CHANGED"

    private val _serverState = MutableStateFlow(ServerStateInfo())
    val serverState: StateFlow<ServerStateInfo> = _serverState.asStateFlow()

    val isRunning: Boolean
        get() = _serverState.value.isRunning

    val activeUrl: String
        get() = _serverState.value.activeUrl

    val activePin: String
        get() = _serverState.value.activePin

    val port: Int
        get() = _serverState.value.port

    val deviceIp: String
        get() = _serverState.value.deviceIp

    fun updateState(
        isRunning: Boolean,
        port: Int,
        deviceIp: String,
        activePin: String,
        activeUrl: String = ""
    ) {
        val resolvedUrl = when {
            activeUrl.isNotBlank() -> activeUrl
            isRunning && deviceIp.isNotBlank() && !deviceIp.contains("Disconnected") -> "http://$deviceIp:$port"
            isRunning -> "http://127.0.0.1:$port"
            else -> ""
        }
        _serverState.value = ServerStateInfo(
            isRunning = isRunning,
            activeUrl = resolvedUrl,
            activePin = activePin,
            port = port,
            deviceIp = deviceIp
        )
    }
}
