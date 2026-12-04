package app.hearth.server.manager

import app.hearth.core.model.RoutingRule
import app.hearth.core.model.TunnelStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Reports tunnel integrations only after a real provider client is installed. */
@Singleton
class TunnelManager @Inject constructor() {

    private val _tunnelStatus = MutableStateFlow(TunnelStatus())
    val tunnelStatus: StateFlow<TunnelStatus> = _tunnelStatus.asStateFlow()

    private val _activeRoutes = MutableStateFlow<List<RoutingRule>>(emptyList())
    val activeRoutes: StateFlow<List<RoutingRule>> = _activeRoutes.asStateFlow()

    fun setConnectingState() {
        _tunnelStatus.value = TunnelStatus(isConnecting = false)
    }

    fun startGlobalTunnel(customDomain: String? = null): String {
        _tunnelStatus.value = TunnelStatus()
        return ""
    }

    fun stopGlobalTunnel() {
        _tunnelStatus.value = TunnelStatus()
    }

    fun startCloudflareTunnel(customDomain: String? = null): String = startGlobalTunnel(customDomain)

    fun startLocalTunnel(subdomain: String? = null): String = startGlobalTunnel(subdomain)

    fun stopCloudflareTunnel() = stopGlobalTunnel()

    fun toggleGlobalTunnel(enable: Boolean, customDomain: String? = null): String =
        if (enable) startGlobalTunnel(customDomain) else {
            stopGlobalTunnel()
            ""
        }

    fun connectTailscale(authKey: String? = null) {
        _tunnelStatus.value = _tunnelStatus.value.copy(tailscaleConnected = false, tailscaleIp = "")
    }

    fun disconnectTailscale() {
        _tunnelStatus.value = _tunnelStatus.value.copy(tailscaleConnected = false, tailscaleIp = "")
    }

    fun addRoute(publicPath: String, localPort: Int, targetService: String) {
        // A route has no effect until a tunnel provider is configured.
    }

    fun removeRoute(ruleId: String) {
        _activeRoutes.value = _activeRoutes.value.filterNot { it.id == ruleId }
    }
}
