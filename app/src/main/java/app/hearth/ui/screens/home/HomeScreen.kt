package app.hearth.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.hearth.core.model.AppTemplate
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.NodeEndpoint
import app.hearth.core.model.SafetyStatus
import app.hearth.core.model.Snapshot
import app.hearth.core.model.TemplateStatus
import app.hearth.core.model.UserRole
import app.hearth.core.telemetry.SystemTelemetry
import app.hearth.ui.components.HearthCard
import app.hearth.ui.components.HearthChip
import app.hearth.ui.components.HearthGauge
import app.hearth.ui.components.HearthServerEngineCard
import app.hearth.ui.theme.HearthTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(), navigate: (String) -> Unit = {}
) {
    val userRole by viewModel.userRole.collectAsState()
    val batteryState by viewModel.batteryThermalState.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val templates by viewModel.templates.collectAsState()
    val snapshots by viewModel.snapshots.collectAsState()
    val isRooted by viewModel.isRooted.collectAsState()
    val tunnelStatus by viewModel.tunnelStatus.collectAsState()
    val nodeEndpoints by viewModel.nodeEndpoints.collectAsState()
    val serverState by viewModel.serverState.collectAsState()

    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    val isServerRunning = serverState.isRunning || viewModel.isServerRunning
    val activeUrl = if (serverState.activeUrl.isNotBlank()) serverState.activeUrl else viewModel.activeUrl
    val sessionPin = if (serverState.activePin.isNotBlank()) serverState.activePin else viewModel.sessionPin
    val port = if (serverState.port != 0) serverState.port else viewModel.port

    HomeScreenContent(
        navigate = navigate,
        userRole = userRole,
        batteryState = batteryState,
        telemetry = telemetry,
        isServerRunning = isServerRunning,
        activeUrl = activeUrl,
        sessionPin = sessionPin,
        port = port,
        isGlobalTunnelActive = tunnelStatus.globalTunnelActive || tunnelStatus.cloudflareActive || tunnelStatus.isActive,
        globalTunnelUrl = if (tunnelStatus.publicUrl.isNotBlank()) tunnelStatus.publicUrl else if (tunnelStatus.globalTunnelUrl.isNotBlank()) tunnelStatus.globalTunnelUrl else tunnelStatus.cloudflareUrl,
        isConnecting = tunnelStatus.isConnecting,
        nodeEndpoints = nodeEndpoints,
        templates = templates,
        snapshots = snapshots,
        isRooted = isRooted,
        showDiagnosticsDialog = showDiagnosticsDialog,
        onToggleUserRole = viewModel::toggleUserRole,
        onToggleTemplate = viewModel::toggleTemplate,
        onCreateSnapshot = viewModel::createSnapshot,
        onToggleServer = viewModel::toggleServer,
        onToggleGlobalTunnel = viewModel::toggleGlobalTunnel,
        onOpenDiagnostics = { showDiagnosticsDialog = true },
        onDismissDiagnostics = { showDiagnosticsDialog = false }
    )
}

@Composable
fun HomeScreenContent(
    userRole: UserRole,
    navigate: (String) -> Unit = {},
    batteryState: BatteryThermalState,
    telemetry: SystemTelemetry,
    isServerRunning: Boolean,
    sessionPin: String,
    port: Int = 8080,
    activeUrl: String = "",
    isGlobalTunnelActive: Boolean = false,
    globalTunnelUrl: String = "",
    isConnecting: Boolean = false,
    nodeEndpoints: List<NodeEndpoint> = emptyList(),
    templates: List<AppTemplate>,
    snapshots: List<Snapshot>,
    isRooted: Boolean = false,
    showDiagnosticsDialog: Boolean = false,
    onToggleUserRole: () -> Unit,
    onToggleTemplate: (String) -> Unit,
    onCreateSnapshot: () -> Unit,
    onToggleServer: (Boolean) -> Unit = {},
    onToggleGlobalTunnel: (Boolean) -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onDismissDiagnostics: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(Modifier.fillMaxWidth().padding(4.dp)) {
                    listOf("Admin","Family").forEachIndexed { index, label ->
                        val selected = (userRole == UserRole.ADMIN) == (index == 0)
                        Surface(onClick = { if (!selected) onToggleUserRole() }, modifier = Modifier.weight(1f),
                            shape = CircleShape, color = if (selected) Color.White else Color.Transparent,
                            shadowElevation = if (selected) 2.dp else 0.dp) {
                            Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                                Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }

        if (userRole == UserRole.ADMIN) {
            // HERO HEARTH SERVER ENGINE TOGGLE CARD
            item {
                HearthServerEngineCard(
                    isServerRunning = isServerRunning,
                    deviceIp = telemetry.deviceIp,
                    port = port,
                    sessionPin = sessionPin,
                    activeUrl = activeUrl,
                    onToggleServer = onToggleServer,
                    isGlobalTunnelActive = isGlobalTunnelActive,
                    globalTunnelUrl = globalTunnelUrl,
                    isConnecting = isConnecting,
                    nodeEndpoints = nodeEndpoints,
                    onToggleGlobalTunnel = onToggleGlobalTunnel,
                    showDiagnosticsDialog = showDiagnosticsDialog,
                    onOpenDiagnostics = onOpenDiagnostics,
                    onDismissDiagnostics = onDismissDiagnostics
                )
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("Hearth DB" to "vault", "AI Assistant" to "ai").forEach { (label, route) ->
                        Surface(onClick = { navigate(route) }, modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp), color = Color.White.copy(alpha = .68f), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White)) {
                            Row(Modifier.heightIn(min = 64.dp).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (route == "ai") Icons.Rounded.AutoAwesome else Icons.Rounded.Storage, null,
                                    Modifier.size(23.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(label, Modifier.weight(1f).padding(start = 5.dp), style = MaterialTheme.typography.labelLarge)
                                Icon(Icons.Rounded.ChevronRight, null, Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Device health", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { navigate("pulse") }) { Text("View all") }
                }
            }
            item {
                BentoHardwareGrid(
                    telemetry = telemetry,
                    batteryState = batteryState
                )
            }

            // ACTIVE SPACES CONTAINER GRID
            item {
                OneTapSpacesSection(
                    templates = templates,
                    onToggleTemplate = onToggleTemplate
                )
            }

            // SCHEDULED SNAPSHOT VAULT CARD
            item {
                SnapshotVaultCard(
                    snapshots = snapshots,
                    onCreateSnapshot = onCreateSnapshot
                )
            }
        } else {
            // FAMILY MODE UI (Clean Warm Paper Tile Layout)
            item {
                FamilyWelcomeCard()
            }

        }
    }
}

@Composable
fun BentoHardwareGrid(
    telemetry: SystemTelemetry,
    batteryState: BatteryThermalState
) {
    val gib = 1024f * 1024f * 1024f
    val hasRam = telemetry.ramTotalBytes > 0 && telemetry.ramAvailableBytes >= 0
    val ramUsedGb = if (hasRam) ((telemetry.ramTotalBytes - telemetry.ramAvailableBytes).coerceAtLeast(0L) / gib) else 0f
    val ramTotalGb = if (hasRam) telemetry.ramTotalBytes / gib else 0f
    val hasStorage = telemetry.totalStorageBytes > 0 && telemetry.usableStorageBytes >= 0
    val minutes = telemetry.uptimeMs / 60000
    val entries = listOf(
        "Battery" to if (batteryState.batteryLevel in 0..100) "${batteryState.batteryLevel}%" else "Unavailable",
        "Temperature" to if (batteryState.temperatureCelsius >= 0) "%.1f°C".format(batteryState.temperatureCelsius) else "Unavailable",
        "Memory" to if (hasRam) "%.1f / %.1f GB".format(ramUsedGb, ramTotalGb) else "Unavailable",
        "Storage" to if (hasStorage) "%.1f GB available".format(telemetry.usableStorageBytes/gib) else "Unavailable"
    )
    HearthCard(Modifier.fillMaxWidth()) {
        entries.chunked(2).forEach { pair ->
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (label, value) ->
                    Column(Modifier.weight(1f)) {
                        Text(label, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
                        Text(value, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            HorizontalDivider()
        }
        Text("Device uptime   ${minutes / 60}h ${minutes % 60}m", Modifier.padding(16.dp))
    }
}

@Composable
fun OneTapSpacesSection(
    templates: List<AppTemplate>,
    onToggleTemplate: (String) -> Unit
) {
    val installedCount = templates.count { it.status == TemplateStatus.INSTALLED }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Active Spaces",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "$installedCount Active",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(templates, key = { it.id }) { template ->
                TemplateCard(template = template, onToggle = { onToggleTemplate(template.id) })
            }
        }
    }
}

@Composable
fun TemplateCard(
    template: AppTemplate,
    onToggle: () -> Unit
) {
    val isInstalled = template.status == TemplateStatus.INSTALLED
    val isUnavailable = template.status == TemplateStatus.UNAVAILABLE

    HearthCard(
        modifier = Modifier
            .width(210.dp)
            .heightIn(min = 190.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = template.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    HearthChip(
                        text = if (isInstalled) "Installed" else if (isUnavailable) "Unavailable" else "Available",
                        containerColor = if (isInstalled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isInstalled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 2
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ":${template.port} • ${template.memoryMb}MB",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.secondary
                )

                Button(
                    onClick = onToggle,
                    enabled = template.status != TemplateStatus.UNAVAILABLE,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isInstalled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        contentColor = if (isInstalled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (isInstalled) "Stop" else if (isUnavailable) "Unavailable" else "1-Tap Deploy",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
fun SnapshotVaultCard(
    snapshots: List<Snapshot>,
    onCreateSnapshot: () -> Unit
) {
    val latestSnapshot = snapshots.firstOrNull()
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    HearthCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Snapshots",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${snapshots.size} Snapshots",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (latestSnapshot != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Latest: ${latestSnapshot.name}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${dateFormat.format(Date(latestSnapshot.timestampMillis))} • ${latestSnapshot.sizeBytes / (1024 * 1024)} MB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    HearthChip(
                        text = latestSnapshot.target.name,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onCreateSnapshot,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create snapshot", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
fun FamilyWelcomeCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Welcome home",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "No family services configured.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )
        }
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    HearthTheme {
        HomeScreenContent(
            userRole = UserRole.ADMIN,
            batteryState = BatteryThermalState(),
            telemetry = SystemTelemetry(),
            isServerRunning = true,
            sessionPin = "123456",
            templates = emptyList(),
            snapshots = emptyList(),
            isRooted = true,
            onToggleUserRole = {},
            onToggleTemplate = {},
            onCreateSnapshot = {}
        )
    }
}
