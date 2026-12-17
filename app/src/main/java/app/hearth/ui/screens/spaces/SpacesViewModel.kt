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
import kotlinx.coroutines.delay
import javax.inject.Inject

@HiltViewModel
class SpacesViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val httpServer: HearthHttpServer,
    private val alpineManager: ProotAlpineManager,
    private val sshManager: SshSftpServerManager,
    private val tunnelManager: TunnelManager,
    private val webDeployManager: WebDeployManager,
    private val templateDeploymentRepository: TemplateDeploymentRepository,
    private val hardwareTelemetryManager: HardwareTelemetryManager
) : ViewModel() {

    private val termux = TermuxCommandBroker(context)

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
        viewModelScope.launch {
            termux.requested.collectLatest { updateServicesList() }
        }
    }

    private fun updateServicesList() {
        try {
            val isHttpServerRunning = try { httpServer.isRunning } catch (_: Exception) { false }
            val httpPort = try { httpServer.port } catch (_: Exception) { 8080 }

            val list = listOf(ServiceControlItem(
                id = "hearth_http",
                name = "Hearth Dashboard & API",
                subtitle = "PIN-protected local web dashboard and JSON API",
                icon = Icons.Rounded.Public,
                isRunning = isHttpServerRunning,
                portOrUrl = "Port $httpPort",
                isAvailable = true
            ), ServiceControlItem(
                id = "ssh",
                name = "SSH / SFTP",
                subtitle = "Secure file access (requires an SSH runtime)",
                icon = Icons.Rounded.Terminal,
                isRunning = sshManager.sshStatus.value.isRunning || "ssh" in termux.requested.value,
                portOrUrl = "Port ${sshManager.sshStatus.value.port}",
                isAvailable = termux.available()
            ), ServiceControlItem(
                id = "alpine",
                name = "Alpine workspace",
                subtitle = "Linux command space (requires a local rootfs)",
                icon = Icons.Rounded.Layers,
                isRunning = alpineManager.alpineStatus.value.isRunning || "alpine" in termux.requested.value,
                portOrUrl = "Runtime not installed",
                isAvailable = termux.available()
            ), ServiceControlItem(
                id = "cloudflare",
                name = "Public tunnel",
                subtitle = "Optional internet access (provider not configured)",
                icon = Icons.Rounded.Cloud,
                isRunning = tunnelStatus.value.globalTunnelActive || "cloudflare" in termux.requested.value,
                portOrUrl = "Provider required",
                isAvailable = termux.available()
            ))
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
            refreshAfterServiceChange()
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
                    if (enable) termux.start("alpine") else termux.stop("alpine")
                }
                "ssh" -> {
                    if (enable) termux.start("ssh") else termux.stop("ssh")
                }
                "cloudflare" -> {
                    if (enable) termux.start("cloudflare") else termux.stop("cloudflare")
                }
                "tailscale" -> {
                    if (enable) tunnelManager.connectTailscale() else tunnelManager.disconnectTailscale()
                }
            }
            refreshAfterServiceChange()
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
                refreshAfterServiceChange()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun refreshAfterServiceChange() {
        updateServicesList()
        viewModelScope.launch {
            repeat(12) {
                delay(250)
                updateServicesList()
                if (services.value.firstOrNull { it.id == "hearth_http" }?.isRunning == isServerRunning) return@repeat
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
