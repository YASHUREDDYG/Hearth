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
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hearth.core.model.AppTemplate
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.SafetyStatus
import app.hearth.core.model.Snapshot
import app.hearth.core.model.TemplateStatus
import app.hearth.core.model.UserRole
import app.hearth.core.telemetry.SystemTelemetry
import app.hearth.ui.components.HearthCard
import app.hearth.ui.components.HearthChip
import app.hearth.ui.components.HearthGauge
import app.hearth.ui.theme.HearthTheme
import java.text.SimpleDateFormat
import java.util.Date
import androidx.hilt.navigation.compose.hiltViewModel
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val userRole by viewModel.userRole.collectAsState()
    val batteryState by viewModel.batteryThermalState.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val templates by viewModel.templates.collectAsState()
    val snapshots by viewModel.snapshots.collectAsState()
    val isRooted by viewModel.isRooted.collectAsState()

    HomeScreenContent(
        userRole = userRole,
        batteryState = batteryState,
        telemetry = telemetry,
        isServerRunning = viewModel.isServerRunning,
        sessionPin = viewModel.sessionPin,
        templates = templates,
        snapshots = snapshots,
        isRooted = isRooted,
        onToggleUserRole = viewModel::toggleUserRole,
        onToggleTemplate = viewModel::toggleTemplate,
        onCreateSnapshot = viewModel::createSnapshot
    )
}

@Composable
fun HomeScreenContent(
    userRole: UserRole,
    batteryState: BatteryThermalState,
    telemetry: SystemTelemetry,
    isServerRunning: Boolean,
    sessionPin: String,
    templates: List<AppTemplate>,
    snapshots: List<Snapshot>,
    isRooted: Boolean = false,
    onToggleUserRole: () -> Unit,
    onToggleTemplate: (String) -> Unit,
    onCreateSnapshot: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Mode Header & Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (userRole == UserRole.ADMIN) "Admin Dashboard" else "Family Home",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                        HearthChip(
                            text = if (isRooted) "SU Root Active" else "Unrooted",
                            containerColor = if (isRooted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isRooted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (userRole == UserRole.ADMIN) "Server & Infrastructure Node" else "Simplified Home Controls",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Mode Toggle Button
                FilterChip(
                    selected = userRole == UserRole.ADMIN,
                    onClick = onToggleUserRole,
                    label = {
                        Text(if (userRole == UserRole.ADMIN) "Admin" else "Family")
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (userRole == UserRole.ADMIN) Icons.Rounded.AdminPanelSettings else Icons.Rounded.FamilyRestroom,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        if (userRole == UserRole.ADMIN) {
            // ADMIN MODE UI
            item {
                ServerStatusCard(
                    telemetry = telemetry,
                    isServerRunning = isServerRunning,
                    sessionPin = sessionPin
                )
            }

            item {
                BatteryThermalSentryCard(batteryState = batteryState)
            }

            item {
                OneTapSpacesSection(
                    templates = templates,
                    onToggleTemplate = onToggleTemplate
                )
            }

            item {
                SnapshotVaultCard(
                    snapshots = snapshots,
                    onCreateSnapshot = onCreateSnapshot
                )
            }
        } else {
            // FAMILY MODE UI (Simplified, clean)
            item {
                FamilyWelcomeCard()
            }

            item {
                Text(
                    text = "Home Services",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FamilyAppTile(
                        title = "Media Player",
                        subtitle = "Stream Movies",
                        icon = Icons.Rounded.Tv,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    FamilyAppTile(
                        title = "Family Vault",
                        subtitle = "Shared Files",
                        icon = Icons.Rounded.Folder,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        onColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FamilyAppTile(
                        title = "Smart Climate",
                        subtitle = "72°F • Comfortable",
                        icon = Icons.Rounded.Thermostat,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        onColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    FamilyAppTile(
                        title = "Lighting",
                        subtitle = "4 Active Lights",
                        icon = Icons.Rounded.Lightbulb,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        onColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun ServerStatusCard(
    telemetry: SystemTelemetry,
    isServerRunning: Boolean,
    sessionPin: String
) {
    HearthCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Embedded HTTP Server",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                HearthChip(
                    text = if (isServerRunning) "RUNNING" else "STOPPED",
                    containerColor = if (isServerRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isServerRunning) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "http://${telemetry.deviceIp}:8080",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PIN: $sessionPin",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Storage: ${telemetry.usableStorageBytes / (1024 * 1024 * 1024)}GB free",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun BatteryThermalSentryCard(batteryState: BatteryThermalState) {
    val statusColor = when (batteryState.safetyStatus) {
        SafetyStatus.NORMAL -> MaterialTheme.colorScheme.primary
        SafetyStatus.WARNING -> Color(0xFFFF9800)
        SafetyStatus.CRITICAL -> MaterialTheme.colorScheme.error
    }

    val statusText = when (batteryState.safetyStatus) {
        SafetyStatus.NORMAL -> "SAFE (Sentry Active)"
        SafetyStatus.WARNING -> "CHARGE LIMIT REACHED"
        SafetyStatus.CRITICAL -> "OVERHEAT - THROTTLED"
    }

    HearthCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Smart Battery & Thermal Sentry",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                HearthChip(
                    text = statusText,
                    containerColor = statusColor.copy(alpha = 0.15f),
                    contentColor = statusColor
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HearthGauge(
                        percentage = (batteryState.batteryLevel / 100f).coerceIn(0f, 1f),
                        modifier = Modifier.size(90.dp),
                        waveColor = statusColor,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${batteryState.batteryLevel}% Charge",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Target: ${batteryState.chargeLimitPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Thermostat,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "%.1f°C".format(batteryState.temperatureCelsius),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Thermal State",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (batteryState.isThermalThrottling) "Throttled" else "Normal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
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
                text = "One-Tap Spaces & App Templates",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$installedCount Active",
                style = MaterialTheme.typography.labelMedium,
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
    val isDeploying = template.status == TemplateStatus.DEPLOYING

    HearthCard(
        modifier = Modifier
            .width(220.dp)
            .height(200.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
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
                        text = when (template.status) {
                            TemplateStatus.INSTALLED -> "Installed"
                            TemplateStatus.DEPLOYING -> "Deploying..."
                            TemplateStatus.AVAILABLE -> "Available"
                            TemplateStatus.FAILED -> "Failed"
                        },
                        containerColor = if (isInstalled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isInstalled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )

                Button(
                    onClick = onToggle,
                    enabled = !isDeploying,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = if (isInstalled) "Stop" else "1-Tap Deploy",
                        style = MaterialTheme.typography.labelMedium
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
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scheduled Snapshot Vault",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${snapshots.size} Snapshots",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (latestSnapshot != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Latest: ${latestSnapshot.name}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${dateFormat.format(Date(latestSnapshot.timestampMillis))} • ${latestSnapshot.sizeBytes / (1024 * 1024)} MB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HearthChip(
                        text = latestSnapshot.target.name,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onCreateSnapshot,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Instant System Snapshot")
            }
        }
    }
}

@Composable
fun FamilyWelcomeCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(24.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Hearth Hub Online",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "All family services are operational. Enjoy streaming media, access files, or control smart home appliances.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
fun FamilyAppTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(130.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .padding(16.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = onColor,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = onColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = onColor.copy(alpha = 0.8f)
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
