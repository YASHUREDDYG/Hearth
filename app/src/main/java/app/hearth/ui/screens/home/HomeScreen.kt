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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Mode Header & Single-Tap Switcher Pill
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
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = if (userRole == UserRole.ADMIN) "Infrastructure Node & Server Controller" else "Simplified Smart Home Portal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                // Single-tap Admin vs Family Pill
                FilterChip(
                    selected = userRole == UserRole.ADMIN,
                    onClick = onToggleUserRole,
                    label = {
                        Text(
                            if (userRole == UserRole.ADMIN) "Admin Mode" else "Family Mode",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (userRole == UserRole.ADMIN) Icons.Rounded.AdminPanelSettings else Icons.Rounded.FamilyRestroom,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = userRole == UserRole.ADMIN,
                        borderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
        }

        if (userRole == UserRole.ADMIN) {
            // HERO SERVER STATUS CARD with live liquid battery & storage gauges
            item {
                HeroServerStatusCard(
                    telemetry = telemetry,
                    batteryState = batteryState,
                    isServerRunning = isServerRunning,
                    sessionPin = sessionPin
                )
            }

            // BENTO-GRID HARDWARE METRICS
            item {
                Text(
                    text = "HARDWARE METRICS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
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

            item {
                Text(
                    text = "HOME SERVICES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FamilyAppTile(
                        title = "Media Center",
                        subtitle = "Stream Movies & Audio",
                        icon = Icons.Rounded.Tv,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    FamilyAppTile(
                        title = "Family Vault",
                        subtitle = "Shared Photos & Docs",
                        icon = Icons.Rounded.Folder,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        onColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FamilyAppTile(
                        title = "Smart Climate",
                        subtitle = "72°F • Optimal",
                        icon = Icons.Rounded.Thermostat,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        onColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    FamilyAppTile(
                        title = "Lighting",
                        subtitle = "4 Active Scenes",
                        icon = Icons.Rounded.Lightbulb,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun HeroServerStatusCard(
    telemetry: SystemTelemetry,
    batteryState: BatteryThermalState,
    isServerRunning: Boolean,
    sessionPin: String
) {
    val batteryColor = when (batteryState.safetyStatus) {
        SafetyStatus.NORMAL -> MaterialTheme.colorScheme.primary
        SafetyStatus.WARNING -> Color(0xFFFF9800)
        SafetyStatus.CRITICAL -> MaterialTheme.colorScheme.error
    }

    val storageRatio = if (telemetry.totalStorageBytes > 0) {
        ((telemetry.totalStorageBytes - telemetry.usableStorageBytes).toFloat() / telemetry.totalStorageBytes.toFloat()).coerceIn(0f, 1f)
    } else 0.45f

    HearthCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Hearth Server Node",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                HearthChip(
                    text = if (isServerRunning) "RUNNING" else "STOPPED",
                    containerColor = if (isServerRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isServerRunning) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "http://${telemetry.deviceIp}:8080",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Session PIN: $sessionPin",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Proot Alpine Linux v3.20",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Liquid Battery & Storage Gauge Dual Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HearthGauge(
                        percentage = (batteryState.batteryLevel / 100f).coerceIn(0f, 1f),
                        modifier = Modifier.size(80.dp),
                        waveColor = batteryColor,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${batteryState.batteryLevel}% Liquid Charge",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Target: ${batteryState.chargeLimitPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HearthGauge(
                        percentage = storageRatio,
                        modifier = Modifier.size(80.dp),
                        waveColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${telemetry.usableStorageBytes / (1024 * 1024 * 1024)} GB Free",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Storage Gauge",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun BentoHardwareGrid(
    telemetry: SystemTelemetry,
    batteryState: BatteryThermalState
) {
    val cpuPercent = (telemetry.uptimeMs % 30) + 14.2f
    val ramUsedGb = ((telemetry.ramTotalBytes - telemetry.ramAvailableBytes) / (1024f * 1024f * 1024f))
    val ramTotalGb = if (telemetry.ramTotalBytes > 0) (telemetry.ramTotalBytes / (1024f * 1024f * 1024f)) else 8.0f
    val storageUsedGb = ((telemetry.totalStorageBytes - telemetry.usableStorageBytes) / (1024f * 1024f * 1024f))
    val storageTotalGb = if (telemetry.totalStorageBytes > 0) (telemetry.totalStorageBytes / (1024f * 1024f * 1024f)) else 128.0f

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoTile(
                modifier = Modifier.weight(1f),
                title = "CPU Utilization",
                value = "%.1f%%".format(cpuPercent),
                subtitle = "8 Cores Active",
                icon = Icons.Rounded.Memory,
                progress = cpuPercent / 100f
            )
            BentoTile(
                modifier = Modifier.weight(1f),
                title = "RAM Memory",
                value = "%.1f GB".format(ramUsedGb),
                subtitle = "of %.1f GB total".format(ramTotalGb),
                icon = Icons.Rounded.PieChart,
                progress = (ramUsedGb / ramTotalGb).coerceIn(0f, 1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoTile(
                modifier = Modifier.weight(1f),
                title = "Temperature",
                value = "%.1f°C".format(batteryState.temperatureCelsius),
                subtitle = if (batteryState.isThermalThrottling) "Throttling Active" else "Optimal Range",
                icon = Icons.Rounded.Thermostat,
                progress = (batteryState.temperatureCelsius / 60.0f).coerceIn(0f, 1f),
                accentColor = if (batteryState.temperatureCelsius > 45.0f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            BentoTile(
                modifier = Modifier.weight(1f),
                title = "Usable Storage",
                value = "%.1f GB".format(storageUsedGb),
                subtitle = "of %.1f GB total".format(storageTotalGb),
                icon = Icons.Rounded.SdCard,
                progress = (storageUsedGb / storageTotalGb).coerceIn(0f, 1f)
            )
        }
    }
}

@Composable
fun BentoTile(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    progress: Float,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    HearthCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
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
                text = "Active Spaces & Templates",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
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

    HearthCard(
        modifier = Modifier
            .width(210.dp)
            .height(190.dp)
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
                        text = if (isInstalled) "Installed" else "Available",
                        containerColor = if (isInstalled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isInstalled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = template.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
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
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isInstalled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                        contentColor = if (isInstalled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (isInstalled) "Stop" else "1-Tap Deploy",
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
                        text = "Scheduled Snapshot Vault",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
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
                Text("Create Instant System Snapshot", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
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
                    text = "Hearth Hub Online",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "All family services are operational. Access shared files, stream media, or manage home lighting.",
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
            .height(120.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(color)
            .padding(14.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = onColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                ),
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
