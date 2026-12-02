package app.hearth.server.manager

import app.hearth.core.model.RoutingRule
import app.hearth.core.model.TunnelStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TunnelManager @Inject constructor() {

    private val _tunnelStatus = MutableStateFlow(TunnelStatus())
    val tunnelStatus: StateFlow<TunnelStatus> = _tunnelStatus.asStateFlow()

    private val defaultRoutes = listOf(
        RoutingRule(id = "route-01", publicPath = "/", localPort = 8080, targetService = "Web Hosting"),
        RoutingRule(id = "route-02", publicPath = "/ssh", localPort = 2222, targetService = "SSH Server"),
        RoutingRule(id = "route-03", publicPath = "/ai", localPort = 11434, targetService = "Ollama Local AI")
    )

    private val _activeRoutes = MutableStateFlow<List<RoutingRule>>(defaultRoutes)
    val activeRoutes: StateFlow<List<RoutingRule>> = _activeRoutes.asStateFlow()

    fun startCloudflareTunnel(customDomain: String? = null) {
        val url = customDomain?.let { "https://$it" } ?: "https://hearth-${UUID.randomUUID().toString().take(6)}.trycloudflare.com"
        _tunnelStatus.value = _tunnelStatus.value.copy(
            cloudflareActive = true,
            cloudflareUrl = url
        )
    }

    fun stopCloudflareTunnel() {
        _tunnelStatus.value = _tunnelStatus.value.copy(
            cloudflareActive = false
        )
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
