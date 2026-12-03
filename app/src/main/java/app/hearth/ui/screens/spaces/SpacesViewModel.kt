package app.hearth.ui.screens.spaces

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VpnKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.core.model.AppTemplate
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.ProotAlpineManager
import app.hearth.server.manager.SshSftpServerManager
import app.hearth.server.manager.TunnelManager
import app.hearth.server.manager.WebDeployManager
import app.hearth.server.repository.TemplateDeploymentRepository
import app.hearth.server.service.HearthServerService
import app.hearth.ui.screens.ServiceControlItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SpacesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val httpServer: HearthHttpServer,
    private val alpineManager: ProotAlpineManager,
    private val sshManager: SshSftpServerManager,
    private val tunnelManager: TunnelManager,
    private val webDeployManager: WebDeployManager,
    private val templateDeploymentRepository: TemplateDeploymentRepository,
    private val hardwareTelemetryManager: HardwareTelemetryManager
) : ViewModel() {

    val templates: StateFlow<List<AppTemplate>> = templateDeploymentRepository.templates
    val tunnelStatus = tunnelManager.tunnelStatus

    private val _services = MutableStateFlow<List<ServiceControlItem>>(emptyList())
    val services: StateFlow<List<ServiceControlItem>> = _services.asStateFlow()

    val isServerRunning: Boolean get() = try { httpServer.isRunning } catch (_: Exception) { false }
    val sessionPin: String get() = try { httpServer.sessionPin } catch (_: Exception) { "******" }
    val port: Int get() = try { httpServer.port } catch (_: Exception) { 8080 }
    val deviceIp: String get() = try { hardwareTelemetryManager.getLatestTelemetry().deviceIp } catch (_: Exception) { "192.168.1.100" }

    init {
        updateServicesList()
        viewModelScope.launch {
            try {
                alpineManager.alpineStatus.collectLatest { updateServicesList() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        viewModelScope.launch {
            try {
                sshManager.sshStatus.collectLatest { updateServicesList() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        viewModelScope.launch {
            try {
                tunnelManager.tunnelStatus.collectLatest { updateServicesList() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        viewModelScope.launch {
            try {
                webDeployManager.hostingStatus.collectLatest { updateServicesList() }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun updateServicesList() {
        try {
            val alpine = alpineManager.alpineStatus.value
            val ssh = sshManager.sshStatus.value
            val tunnel = tunnelManager.tunnelStatus.value
            val web = webDeployManager.hostingStatus.value
            val isHttpServerRunning = try { httpServer.isRunning } catch (_: Exception) { false }
            val httpPort = try { httpServer.port } catch (_: Exception) { 8080 }
            val httpPin = try { httpServer.sessionPin } catch (_: Exception) { "******" }

            val list = listOf(
                ServiceControlItem(
                    id = "hearth_http",
                    name = "Embedded HTTP Server",
                    subtitle = "Web API & Dashboard Service",
                    icon = Icons.Rounded.Public,
                    isRunning = isHttpServerRunning,
                    portOrUrl = "Port $httpPort (PIN: $httpPin)"
                ),
                ServiceControlItem(
                    id = "ssh",
                    name = "SSH / SFTP Server",
                    subtitle = "Secure Remote Terminal Access",
                    icon = Icons.Rounded.Terminal,
                    isRunning = ssh.isRunning,
                    portOrUrl = "Port ${ssh.port}"
                ),
                ServiceControlItem(
                    id = "cloudflare",
                    name = "Cloudflare Tunnel",
                    subtitle = "Public HTTPS Zero-Trust Domain",
                    icon = Icons.Rounded.Cloud,
                    isRunning = tunnel.cloudflareActive,
                    portOrUrl = tunnel.cloudflareUrl
                ),
                ServiceControlItem(
                    id = "tailscale",
                    name = "Tailscale VPN",
                    subtitle = "Mesh VPN Network Connector",
                    icon = Icons.Rounded.VpnKey,
                    isRunning = tunnel.tailscaleConnected,
                    portOrUrl = tunnel.tailscaleIp
                ),
                ServiceControlItem(
                    id = "alpine",
                    name = "Alpine Linux Proot",
                    subtitle = "Chrooted Linux Environment",
                    icon = Icons.Rounded.Layers,
                    isRunning = alpine.isRunning,
                    portOrUrl = "${alpine.version} (${alpine.installedPackageCount} pkgs)"
                )
            )
            _services.value = list
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun toggleServer(enable: Boolean) {
        try {
            if (enable) {
                HearthServerService.startService(context)
            } else {
                HearthServerService.stopService(context)
            }
            updateServicesList()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun toggleService(serviceId: String, enable: Boolean) {
        try {
            when (serviceId) {
                "hearth_http", "web" -> {
                    if (enable) {
                        HearthServerService.startService(context)
                    } else {
                        HearthServerService.stopService(context)
                    }
                }
                "alpine" -> {
                    if (enable) alpineManager.startAlpineEnvironment() else alpineManager.stopAlpineEnvironment()
                }
                "ssh" -> {
                    if (enable) sshManager.startServer() else sshManager.stopServer()
                }
                "cloudflare" -> {
                    if (enable) tunnelManager.startCloudflareTunnel() else tunnelManager.stopCloudflareTunnel()
                }
                "tailscale" -> {
                    if (enable) tunnelManager.connectTailscale() else tunnelManager.disconnectTailscale()
                }
            }
            updateServicesList()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun toggleGlobalTunnel(enable: Boolean) {
        if (enable) {
            tunnelManager.setConnectingState()
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                if (enable) {
                    tunnelManager.startGlobalTunnel()
                } else {
                    tunnelManager.stopGlobalTunnel()
                }
                updateServicesList()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun toggleTemplate(templateId: String) {
        try {
            templateDeploymentRepository.toggleTemplateStatus(templateId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
