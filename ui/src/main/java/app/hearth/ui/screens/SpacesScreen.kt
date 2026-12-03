package app.hearth.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.core.model.AppTemplate
import app.hearth.core.model.PresetAppTemplates
import app.hearth.core.model.TemplateStatus
import app.hearth.ui.components.HearthCard
import app.hearth.ui.components.HearthServerEngineCard
import app.hearth.ui.theme.HearthTheme

data class ServiceControlItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val icon: ImageVector,
    val isRunning: Boolean,
    val portOrUrl: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpacesScreen(
    services: List<ServiceControlItem> = listOf(
        ServiceControlItem("ssh", "SSH / SFTP Server", "Secure Remote Terminal Access", Icons.Rounded.Terminal, true, "Port 2222"),
        ServiceControlItem("cloudflare", "Cloudflare Tunnel", "Public HTTPS Zero-Trust Domain", Icons.Rounded.Cloud, true, "hearth-edge.trycloudflare.com"),
        ServiceControlItem("tailscale", "Tailscale VPN", "Mesh VPN Network Connector", Icons.Rounded.VpnKey, true, "100.115.42.89"),
        ServiceControlItem("alpine", "Alpine Linux Proot", "Chrooted Linux Environment", Icons.Rounded.Layers, true, "v3.20 (42 pkgs)"),
        ServiceControlItem("web", "Web Deploy Server", "Static & Node.js Hosting", Icons.Rounded.Public, true, "Port 8080")
    ),
    templates: List<AppTemplate> = PresetAppTemplates.defaultTemplates,
    isServerRunning: Boolean = true,
    deviceIp: String = "192.168.1.100",
    port: Int = 8080,
    sessionPin: String = "849201",
    isGlobalTunnelActive: Boolean = false,
    globalTunnelUrl: String = "",
    isConnecting: Boolean = false,
    onToggleServer: (Boolean) -> Unit = {},
    onToggleGlobalTunnel: (Boolean) -> Unit = {},
    onToggleService: (String, Boolean) -> Unit = { _, _ -> },
    onToggleTemplate: (String) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Service Spaces",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Core Infrastructure Daemons & 1-Tap Deployment Templates",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // HERO HEARTH SERVER ENGINE TOGGLE CARD AT THE TOP OF SPACES
            item {
                HearthServerEngineCard(
                    isServerRunning = isServerRunning,
                    deviceIp = deviceIp,
                    port = port,
                    sessionPin = sessionPin,
                    onToggleServer = onToggleServer,
                    isGlobalTunnelActive = isGlobalTunnelActive,
                    globalTunnelUrl = globalTunnelUrl,
                    isConnecting = isConnecting,
                    onToggleGlobalTunnel = onToggleGlobalTunnel,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                Text(
                    text = "CORE DAEMONS & SERVICE TOGGLES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(services) { service ->
                ServiceCard(
                    service = service,
                    onToggle = { isRunning -> onToggleService(service.id, isRunning) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "1-TAP DEPLOYMENT TEMPLATES GRID",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    templates.chunked(2).forEach { rowTemplates ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTemplates.forEach { template ->
                                Box(modifier = Modifier.weight(1f)) {
                                    SpacesTemplateCard(
                                        template = template,
                                        onToggle = { onToggleTemplate(template.id) }
                                    )
                                }
                            }
                            if (rowTemplates.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceCard(
    service: ServiceControlItem,
    onToggle: (Boolean) -> Unit
) {
    HearthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (service.isRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Icon(
                        imageVector = service.icon,
                        contentDescription = null,
                        tint = if (service.isRunning) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = service.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = service.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = service.portOrUrl,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Switch(
                checked = service.isRunning,
                onCheckedChange = { onToggle(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun SpacesTemplateCard(
    template: AppTemplate,
    onToggle: () -> Unit
) {
    val isInstalled = template.status == TemplateStatus.INSTALLED

    HearthCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isInstalled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isInstalled) "RUNNING" else "OFF",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (isInstalled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onToggle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isInstalled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                    contentColor = if (isInstalled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = if (isInstalled) "Stop Space" else "1-Tap Deploy",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SpacesScreenPreview() {
    HearthTheme {
        SpacesScreen()
    }
}
