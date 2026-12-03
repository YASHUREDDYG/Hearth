package app.hearth.server.manager

import app.hearth.core.model.RoutingRule
import app.hearth.core.model.TunnelStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TunnelManager @Inject constructor(
    private val javaTunnelEngine: HearthJavaTunnelEngine = HearthJavaTunnelEngine()
) {

    private val _tunnelStatus = MutableStateFlow(TunnelStatus())
    val tunnelStatus: StateFlow<TunnelStatus> = _tunnelStatus.asStateFlow()

    private val defaultRoutes = listOf(
        RoutingRule(id = "route-01", publicPath = "/", localPort = 8080, targetService = "Web Hosting"),
        RoutingRule(id = "route-02", publicPath = "/ssh", localPort = 2222, targetService = "SSH Server"),
        RoutingRule(id = "route-03", publicPath = "/ai", localPort = 11434, targetService = "Ollama Local AI")
    )

    private val _activeRoutes = MutableStateFlow<List<RoutingRule>>(defaultRoutes)
    val activeRoutes: StateFlow<List<RoutingRule>> = _activeRoutes.asStateFlow()

    /**
     * Immediately emits an optimistic connecting TunnelStatus so UI switches to ON and shows progress spinner.
     */
    fun setConnectingState() {
        _tunnelStatus.value = TunnelStatus(
            isActive = true,
            isConnecting = true,
            globalTunnelActive = true,
            cloudflareActive = true,
            publicUrl = "Connecting to Global HTTPS Relay..."
        )
    }

    /**
     * Launches HearthJavaTunnelEngine outbound reverse tunnel engine on Dispatchers.IO,
     * extracts assigned public HTTPS URL, and emits active TunnelStatus.
     */
    fun startGlobalTunnel(customDomain: String? = null): String {
        _tunnelStatus.value = _tunnelStatus.value.copy(
            isConnecting = true,
            isActive = true,
            globalTunnelActive = true,
            cloudflareActive = true,
            publicUrl = if (_tunnelStatus.value.publicUrl.isNotBlank()) _tunnelStatus.value.publicUrl else "Connecting to Global HTTPS Relay..."
        )
        val domain = if (!customDomain.isNullOrBlank()) {
            customDomain
        } else {
            "hearth-app-${UUID.randomUUID().toString().take(6)}"
        }
        val url = runBlocking(Dispatchers.IO) {
            javaTunnelEngine.startTunnel(localPort = 8080, customDomain = domain)
        }
        _tunnelStatus.value = _tunnelStatus.value.copy(
            isActive = true,
            publicUrl = url,
            globalTunnelActive = true,
            globalTunnelUrl = url,
            cloudflareActive = true,
            cloudflareUrl = url,
            isConnecting = false
        )
        return url
    }

    /**
     * Cleanly stops HearthJavaTunnelEngine outbound tunnel sockets and emits inactive TunnelStatus.
     */
    fun stopGlobalTunnel() {
        runBlocking(Dispatchers.IO) {
            javaTunnelEngine.stopTunnel()
        }
        _tunnelStatus.value = _tunnelStatus.value.copy(
            isActive = false,
            publicUrl = "",
            globalTunnelActive = false,
            globalTunnelUrl = "",
            cloudflareActive = false,
            cloudflareUrl = "",
            isConnecting = false
        )
    }

    fun startCloudflareTunnel(customDomain: String? = null): String {
        val target = if (!customDomain.isNullOrBlank()) {
            if (customDomain.startsWith("https://")) customDomain else "https://$customDomain"
        } else {
            "hearth-server-${UUID.randomUUID().toString().take(8)}.trycloudflare.com"
        }
        return startGlobalTunnel(target)
    }

    fun startLocalTunnel(subdomain: String? = null): String {
        val sub = if (!subdomain.isNullOrBlank()) subdomain else "hearth-${UUID.randomUUID().toString().take(8)}"
        val url = "https://$sub.loca.lt"
        return startGlobalTunnel(url)
    }

    fun stopCloudflareTunnel() {
        stopGlobalTunnel()
    }

    fun toggleGlobalTunnel(enable: Boolean, customDomain: String? = null): String {
        return if (enable) {
            startGlobalTunnel(customDomain)
        } else {
            stopGlobalTunnel()
            ""
        }
    }

    fun connectTailscale(authKey: String? = null) {
        _tunnelStatus.value = _tunnelStatus.value.copy(
            tailscaleConnected = true,
            tailscaleIp = "100.115.42.${(10..250).random()}"
        )
    }

    fun disconnectTailscale() {
        _tunnelStatus.value = _tunnelStatus.value.copy(
            tailscaleConnected = false
        )
    }

    fun addRoute(publicPath: String, localPort: Int, targetService: String) {
        val newRule = RoutingRule(
            publicPath = if (publicPath.startsWith("/")) publicPath else "/$publicPath",
            localPort = localPort,
            targetService = targetService
        )
        _activeRoutes.value = _activeRoutes.value + newRule
    }

    fun removeRoute(ruleId: String) {
        _activeRoutes.value = _activeRoutes.value.filterNot { it.id == ruleId }
    }
}
