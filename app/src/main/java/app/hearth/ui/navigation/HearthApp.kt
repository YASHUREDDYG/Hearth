package app.hearth.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.hearth.ui.rememberHearthHaptics
import app.hearth.ui.screens.AiChatScreen
import app.hearth.ui.screens.ClusterScreen
import app.hearth.ui.screens.PulseScreen
import app.hearth.ui.screens.RoutinesScreen
import app.hearth.ui.screens.SpacesScreen
import app.hearth.ui.screens.TerminalScreen
import app.hearth.ui.screens.VaultScreen
import app.hearth.ui.screens.ai.AiViewModel
import app.hearth.ui.screens.cluster.ClusterViewModel
import app.hearth.ui.screens.home.HomeScreenContent
import app.hearth.ui.screens.home.HomeViewModel
import app.hearth.ui.screens.pulse.PulseViewModel
import app.hearth.ui.screens.routines.RoutinesViewModel
import app.hearth.ui.screens.settings.SettingsScreenContent
import app.hearth.ui.screens.settings.SettingsViewModel
import app.hearth.ui.screens.spaces.SpacesViewModel
import app.hearth.ui.screens.terminal.TerminalViewModel
import app.hearth.ui.screens.vault.VaultViewModel

data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isPrimary: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HearthApp() {
    var currentRoute by rememberSaveable { mutableStateOf("home") }
    var showSecondaryMenu by remember { mutableStateOf(false) }
    val haptics = rememberHearthHaptics()

    // Clean, crash-proof ViewModels instantiated safely at HearthApp level
    val homeVm: HomeViewModel = hiltViewModel()
    val spacesVm: SpacesViewModel = hiltViewModel()
    val aiVm: AiViewModel = hiltViewModel()
    val vaultVm: VaultViewModel = hiltViewModel()
    val pulseVm: PulseViewModel = hiltViewModel()
    val terminalVm: TerminalViewModel = hiltViewModel()
    val routinesVm: RoutinesViewModel = hiltViewModel()
    val clusterVm: ClusterViewModel = hiltViewModel()
    val settingsVm: SettingsViewModel = hiltViewModel()

    // Telemetry & header states
    val userRole by homeVm.userRole.collectAsState()
    val batteryState by homeVm.batteryThermalState.collectAsState()
    val telemetry by homeVm.telemetry.collectAsState()
    val isRooted by homeVm.isRooted.collectAsState()

    val primaryTabs = listOf(
        NavTab("home", "Home", Icons.Rounded.Home),
        NavTab("spaces", "Spaces", Icons.Rounded.GridView),
        NavTab("ai", "AI", Icons.Rounded.AutoAwesome),
        NavTab("terminal", "Terminal", Icons.Rounded.Terminal),
        NavTab("settings", "Settings", Icons.Rounded.Settings)
    )

    val secondaryTabs = listOf(
        NavTab("vault", "Vault", Icons.Rounded.FolderZip, false),
        NavTab("pulse", "Pulse", Icons.Rounded.MonitorHeart, false),
        NavTab("routines", "Routines", Icons.Rounded.AutoFixHigh, false),
        NavTab("cluster", "Cluster", Icons.Rounded.Hub, false)
    )

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Hearth",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        // Real-time server IP badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (homeVm.isServerRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = "http://${telemetry.deviceIp}:8080",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Live battery & thermal pill
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryChargingFull,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${batteryState.batteryLevel}% • ${batteryState.temperatureCelsius.toInt()}°C",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        // SU Root badge
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isRooted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = if (isRooted) "SU Root" else "User",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isRooted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Secondary Tab Selector Card (when More is open or a secondary tab is active)
                    if (showSecondaryMenu || secondaryTabs.any { it.route == currentRoute }) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                secondaryTabs.forEach { tab ->
                                    val isSelected = currentRoute == tab.route
                                    Surface(
                                        onClick = {
                                            haptics.performTick()
                                            currentRoute = tab.route
                                            showSecondaryMenu = false
                                        },
                                        shape = CircleShape,
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Primary Floating Pill Navigation Bar
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            primaryTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                FloatingNavPillItem(
                                    tab = tab,
                                    selected = selected,
                                    onClick = {
                                        haptics.performTick()
                                        currentRoute = tab.route
                                        showSecondaryMenu = false
                                    }
                                )
                            }

                            // Secondary Menu Toggle Pill ("+ More")
                            val secondaryActive = secondaryTabs.any { it.route == currentRoute }
                            Surface(
                                onClick = {
                                    haptics.performTick()
                                    showSecondaryMenu = !showSecondaryMenu
                                },
                                shape = CircleShape,
                                color = if (secondaryActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showSecondaryMenu) Icons.Rounded.Close else Icons.Rounded.MoreHoriz,
                                        contentDescription = "More Tools",
                                        tint = if (secondaryActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Crossfade(
                targetState = currentRoute,
                label = "screen_transition"
            ) { route ->
                when (route) {
                    "home" -> {
                        val templates by homeVm.templates.collectAsState()
                        val snapshots by homeVm.snapshots.collectAsState()
                        HomeScreenContent(
                            userRole = userRole,
                            batteryState = batteryState,
                            telemetry = telemetry,
                            isServerRunning = homeVm.isServerRunning,
                            sessionPin = homeVm.sessionPin,
                            templates = templates,
                            snapshots = snapshots,
                            isRooted = isRooted,
                            onToggleUserRole = homeVm::toggleUserRole,
                            onToggleTemplate = homeVm::toggleTemplate,
                            onCreateSnapshot = homeVm::createSnapshot
                        )
                    }

                    "spaces" -> {
                        val services by spacesVm.services.collectAsState()
                        val templates by spacesVm.templates.collectAsState()
                        SpacesScreen(
                            services = services,
                            templates = templates,
                            onToggleService = spacesVm::toggleService,
                            onToggleTemplate = spacesVm::toggleTemplate
                        )
                    }

                    "ai" -> {
                        val activeModel by aiVm.activeModel.collectAsState()
                        val availableModels by aiVm.availableModels.collectAsState()
                        val messages by aiVm.messages.collectAsState()
                        val isGenerating by aiVm.isGenerating.collectAsState()

                        AiChatScreen(
                            activeModel = activeModel,
                            availableModels = availableModels,
                            messages = messages,
                            isGenerating = isGenerating,
                            onSelectModel = aiVm::selectModel,
                            onSendMessage = aiVm::sendMessage,
                            onClearChat = aiVm::clearChat
                        )
                    }

                    "terminal" -> {
                        val outputLines by terminalVm.outputLines.collectAsState()
                        val useRoot by terminalVm.useRoot.collectAsState()
                        val rooted by terminalVm.isRooted.collectAsState()

                        TerminalScreen(
                            outputLines = outputLines,
                            useRoot = useRoot,
                            isRooted = rooted,
                            onExecuteCommand = terminalVm::executeCommand,
                            onClearConsole = terminalVm::clearConsole,
                            onToggleUseRoot = terminalVm::toggleUseRoot
                        )
                    }

                    "vault" -> {
                        val snapshots by vaultVm.snapshots.collectAsState()
                        val config by vaultVm.webDeployConfig.collectAsState()
                        val logs by vaultVm.deployLogs.collectAsState()

                        VaultScreen(
                            snapshots = snapshots,
                            webDeployConfig = config,
                            deployLogs = logs,
                            onCreateSnapshot = vaultVm::createSnapshot,
                            onRestoreSnapshot = vaultVm::restoreSnapshot,
                            onDeleteSnapshot = vaultVm::deleteSnapshot,
                            onTriggerDeploy = vaultVm::triggerDeploy,
                            onGenerateSecret = vaultVm::generateSecret
                        )
                    }

                    "pulse" -> {
                        val telemetryState by pulseVm.telemetry.collectAsState()
                        val thermal by pulseVm.thermalState.collectAsState()

                        PulseScreen(
                            cpuPercent = 18.5f,
                            ramUsedGb = ((telemetryState.ramTotalBytes - telemetryState.ramAvailableBytes) / (1024f * 1024f * 1024f)),
                            ramTotalGb = (telemetryState.ramTotalBytes / (1024f * 1024f * 1024f)),
                            storageUsedGb = ((telemetryState.totalStorageBytes - telemetryState.usableStorageBytes) / (1024f * 1024f * 1024f)),
                            storageTotalGb = (telemetryState.totalStorageBytes / (1024f * 1024f * 1024f)),
                            thermalState = thermal,
                            onKillProcess = pulseVm::killProcess
                        )
                    }

                    "routines" -> {
                        val routines by routinesVm.routines.collectAsState()
                        RoutinesScreen(
                            routines = routines,
                            onToggleRoutine = routinesVm::toggleRoutine,
                            onDeleteRoutine = routinesVm::deleteRoutine,
                            onCreateRoutine = routinesVm::createRoutine
                        )
                    }

                    "cluster" -> {
                        val nodes by clusterVm.nodes.collectAsState()
                        val tasks by clusterVm.tasks.collectAsState()
                        val migrations by clusterVm.migrations.collectAsState()
                        val isDiscovering by clusterVm.isDiscovering.collectAsState()

                        ClusterScreen(
                            nodes = nodes,
                            tasks = tasks,
                            migrations = migrations,
                            isDiscovering = isDiscovering,
                            onDiscoverNodes = clusterVm::discoverNodes,
                            onPairDevice = { code -> clusterVm.pairDevice("Cluster Node", code) },
                            onUnpairDevice = clusterVm::unpairDevice,
                            onOffloadTask = clusterVm::offloadTask,
                            onMigrateService = clusterVm::migrateService
                        )
                    }

                    "settings" -> {
                        SettingsScreenContent(
                            sentryConfig = settingsVm.sentryConfig.collectAsState().value,
                            alertConfig = settingsVm.alertConfig.collectAsState().value,
                            snapshotConfig = settingsVm.snapshotConfig.collectAsState().value,
                            alertHistoryCount = settingsVm.alertHistory.collectAsState().value.size,
                            testAlertStatus = null,
                            isRooted = isRooted,
                            batteryState = batteryState,
                            onUpdateSentryConfig = settingsVm::updateSentryConfig,
                            onUpdateAlertConfig = settingsVm::updateAlertConfig,
                            onUpdateSnapshotConfig = settingsVm::updateSnapshotConfig,
                            onSendTestAlert = { settingsVm.sendTestAlert() }
                        )
                    }

                    else -> {
                        val templates by homeVm.templates.collectAsState()
                        val snapshots by homeVm.snapshots.collectAsState()
                        HomeScreenContent(
                            userRole = userRole,
                            batteryState = batteryState,
                            telemetry = telemetry,
                            isServerRunning = homeVm.isServerRunning,
                            sessionPin = homeVm.sessionPin,
                            templates = templates,
                            snapshots = snapshots,
                            isRooted = isRooted,
                            onToggleUserRole = homeVm::toggleUserRole,
                            onToggleTemplate = homeVm::toggleTemplate,
                            onCreateSnapshot = homeVm::createSnapshot
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingNavPillItem(
    tab: NavTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            if (selected) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
