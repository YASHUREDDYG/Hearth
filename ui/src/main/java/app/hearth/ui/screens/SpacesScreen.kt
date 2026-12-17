package app.hearth.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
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
    val portOrUrl: String,
    val isAvailable: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpacesScreen(
    tools: @Composable () -> Unit = {},
    services: List<ServiceControlItem> = emptyList(),
    templates: List<AppTemplate> = PresetAppTemplates.defaultTemplates,
    isServerRunning: Boolean = false,
    deviceIp: String = "Unavailable",
    port: Int = 8080,
    sessionPin: String = "******",
    isGlobalTunnelActive: Boolean = false,
    globalTunnelUrl: String = "",
    isConnecting: Boolean = false,
    onToggleServer: (Boolean) -> Unit = {},
    onToggleGlobalTunnel: (Boolean) -> Unit = {},
    onToggleService: (String, Boolean) -> Unit = { _, _ -> },
    onToggleTemplate: (String) -> Unit = {}
) {
    Box {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()

                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // HERO HEARTH SERVER ENGINE TOGGLE CARD AT THE TOP OF SPACES
            item {
                HearthServerEngineCard(
                    compact = true,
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
                    text = "Active services",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                ListItem(modifier = Modifier.clip(RoundedCornerShape(18.dp)), headlineContent = { Text("Hearth DB") },
                    supportingContent = { Text("Local document store · Dashboard API") },
                    leadingContent = { Icon(Icons.Rounded.Storage, null) },
                    trailingContent = { Text(if (isServerRunning) "Running" else "Stopped",
                        color = if (isServerRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary) })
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
                    text = "Available templates",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(templates) { template ->
                SpacesTemplateCard(template) { onToggleTemplate(template.id) }
            }
            item { tools() }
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
                            fontFamily = FontFamily.SansSerif,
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
                enabled = service.isAvailable,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            if (!service.isAvailable) {
                Text(
                    text = "Unavailable in this build",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }
    }
}

@Composable
fun SpacesTemplateCard(
    template: AppTemplate,
    onToggle: () -> Unit
) {
    val isInstalled = template.status == TemplateStatus.INSTALLED
    val isUnavailable = template.status == TemplateStatus.UNAVAILABLE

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
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isInstalled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (isInstalled) "RUNNING" else if (isUnavailable) "UNAVAILABLE" else "OFF",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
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

            if (isUnavailable) return@Column
            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onToggle,
                enabled = !isUnavailable,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isInstalled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                    contentColor = if (isInstalled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = if (isInstalled) "Stop Space" else if (isUnavailable) "Unavailable" else "1-Tap Deploy",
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
