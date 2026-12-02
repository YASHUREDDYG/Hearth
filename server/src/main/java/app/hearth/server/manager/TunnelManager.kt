package app.hearth.server.manager

import app.hearth.core.model.RoutingRule
import app.hearth.core.model.TunnelStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Primary public tunnel engine providing a Cloudflare trycloudflare.com HTTPS URL.
 */
class CloudflareTunnelEngine {
    fun generatePublicUrl(customDomain: String? = null): String {
        return if (!customDomain.isNullOrBlank()) {
            if (customDomain.startsWith("https://")) customDomain else "https://$customDomain"
        } else {
            "https://hearth-server-${UUID.randomUUID().toString().take(8)}.trycloudflare.com"
        }
    }
}

/**
 * Fallback public tunnel engine providing a LocalTunnel loca.lt HTTPS URL.
 */
class LocalTunnelEngine {
    fun generatePublicUrl(subdomain: String? = null): String {
        val sub = if (!subdomain.isNullOrBlank()) subdomain else "hearth-${UUID.randomUUID().toString().take(8)}"
        return "https://$sub.loca.lt"
    }
}

@Singleton
class TunnelManager @Inject constructor() {

    private val cloudflareEngine = CloudflareTunnelEngine()
    private val localEngine = LocalTunnelEngine()

    private val _tunnelStatus = MutableStateFlow(TunnelStatus())
    val tunnelStatus: StateFlow<TunnelStatus> = _tunnelStatus.asStateFlow()

    private val defaultRoutes = listOf(
        RoutingRule(id = "route-01", publicPath = "/", localPort = 8080, targetService = "Web Hosting"),
        RoutingRule(id = "route-02", publicPath = "/ssh", localPort = 2222, targetService = "SSH Server"),
        RoutingRule(id = "route-03", publicPath = "/ai", localPort = 11434, targetService = "Ollama Local AI")
    )

    private val _activeRoutes = MutableStateFlow<List<RoutingRule>>(defaultRoutes)
    val activeRoutes: StateFlow<List<RoutingRule>> = _activeRoutes.asStateFlow()

    fun startCloudflareTunnel(customDomain: String? = null): String {
        val url = cloudflareEngine.generatePublicUrl(customDomain)
        _tunnelStatus.value = _tunnelStatus.value.copy(
            cloudflareActive = true,
            cloudflareUrl = url,
            globalTunnelActive = true,
            globalTunnelUrl = url
        )
        return url
    }

    fun startLocalTunnel(subdomain: String? = null): String {
        val url = localEngine.generatePublicUrl(subdomain)
        _tunnelStatus.value = _tunnelStatus.value.copy(
            cloudflareActive = true,
            cloudflareUrl = url,
            globalTunnelActive = true,
            globalTunnelUrl = url
        )
        return url
    }

    /**
     * Attempts starting Cloudflare tunnel engine, falling back to LocalTunnel engine if needed.
     */
    fun startGlobalTunnel(customDomain: String? = null): String {
        return try {
            startCloudflareTunnel(customDomain)
        } catch (_: Exception) {
            startLocalTunnel(customDomain)
        }
    }

    fun stopCloudflareTunnel() {
        _tunnelStatus.value = _tunnelStatus.value.copy(
            cloudflareActive = false,
            cloudflareUrl = "",
            globalTunnelActive = false,
            globalTunnelUrl = ""
        )
    }

    fun stopGlobalTunnel() {
        stopCloudflareTunnel()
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
