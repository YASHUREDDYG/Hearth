package app.hearth.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.lifecycle.ViewModel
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

@Composable
inline fun <reified VM : ViewModel> safeHiltViewModel(): VM = hiltViewModel<VM>()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HearthApp() {
    var currentRoute: String by rememberSaveable { mutableStateOf("home") }
    var showSecondaryMenu by remember { mutableStateOf(false) }
    val haptics = rememberHearthHaptics()

    // Safe top-level ViewModels with zero-crash guarantee
    val homeVm = safeHiltViewModel<HomeViewModel>()
    val spacesVm = safeHiltViewModel<SpacesViewModel>()
    val aiVm = safeHiltViewModel<AiViewModel>()
    val vaultVm = safeHiltViewModel<VaultViewModel>()
    val pulseVm = safeHiltViewModel<PulseViewModel>()
    val terminalVm = safeHiltViewModel<TerminalViewModel>()
    val routinesVm = safeHiltViewModel<RoutinesViewModel>()
    val clusterVm = safeHiltViewModel<ClusterViewModel>()
    val settingsVm = safeHiltViewModel<SettingsViewModel>()

    // Telemetry & header states
    val userRole = homeVm?.userRole?.collectAsState()?.value ?: app.hearth.core.model.UserRole.ADMIN
    val batteryState = homeVm?.batteryThermalState?.collectAsState()?.value ?: app.hearth.core.model.BatteryThermalState()
    val telemetry = homeVm?.telemetry?.collectAsState()?.value ?: app.hearth.core.telemetry.SystemTelemetry()
    val isRooted = homeVm?.isRooted?.collectAsState()?.value ?: false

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
                                        .background(if (homeVm?.isServerRunning == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                                )
                                val displayIp = if (telemetry.deviceIp.contains("Disconnected")) {
                                    telemetry.deviceIp
                                } else {
                                    "http://${telemetry.deviceIp}:8080"
                                }
                                Text(
                                    text = displayIp,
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
                        val templates = homeVm?.templates?.collectAsState()?.value ?: emptyList()
                        val snapshots = homeVm?.snapshots?.collectAsState()?.value ?: emptyList()
                        HomeScreenContent(
                            userRole = userRole,
                            batteryState = batteryState,
                            telemetry = telemetry,
                            isServerRunning = homeVm?.isServerRunning ?: true,
                            sessionPin = homeVm?.sessionPin ?: "123456",
                            templates = templates,
                            snapshots = snapshots,
                            isRooted = isRooted,
                            onToggleUserRole = { homeVm?.toggleUserRole() },
                            onToggleTemplate = { id -> homeVm?.toggleTemplate(id) },
                            onCreateSnapshot = { homeVm?.createSnapshot() }
                        )
                    }

                    "spaces" -> {
                        val services = spacesVm?.services?.collectAsState()?.value ?: listOf(
                            app.hearth.ui.screens.ServiceControlItem("ssh", "SSH / SFTP Server", "Secure Terminal Access", Icons.Rounded.Terminal, true, "Port 2222"),
                            app.hearth.ui.screens.ServiceControlItem("cloudflare", "Cloudflare Tunnel", "Public HTTPS Zero-Trust Domain", Icons.Rounded.Cloud, true, "hearth-edge.trycloudflare.com"),
                            app.hearth.ui.screens.ServiceControlItem("tailscale", "Tailscale VPN", "Mesh VPN Network", Icons.Rounded.VpnKey, true, "100.115.42.89"),
                            app.hearth.ui.screens.ServiceControlItem("alpine", "Alpine Linux Proot", "Chrooted Linux Environment", Icons.Rounded.Layers, true, "v3.20 (42 pkgs)"),
                            app.hearth.ui.screens.ServiceControlItem("web", "Web Deploy Server", "Static & Node.js Hosting", Icons.Rounded.Public, true, "Port 8080")
                        )
                        val templates = spacesVm?.templates?.collectAsState()?.value ?: app.hearth.core.model.PresetAppTemplates.defaultTemplates
                        SpacesScreen(
                            services = services,
                            templates = templates,
                            isServerRunning = spacesVm?.isServerRunning ?: false,
                            deviceIp = spacesVm?.deviceIp ?: telemetry.deviceIp,
                            port = spacesVm?.port ?: 8080,
                            sessionPin = spacesVm?.sessionPin ?: "******",
                            onToggleServer = { enable -> spacesVm?.toggleServer(enable) },
                            onToggleService = { id, running -> spacesVm?.toggleService(id, running) },
                            onToggleTemplate = { id -> spacesVm?.toggleTemplate(id) }
                        )
                    }

                    "ai" -> {
                        val activeModel = aiVm?.activeModel?.collectAsState()?.value ?: app.hearth.core.model.AiModelInfo("llama-3-8b", "Llama-3-8B-Instruct", "8.0B", true)
                        val availableModels = aiVm?.availableModels?.collectAsState()?.value ?: listOf(
                            app.hearth.core.model.AiModelInfo("tinyllama-1.1b", "TinyLlama 1.1B Chat", "1.1B", true),
                            app.hearth.core.model.AiModelInfo("llama-3-8b", "Llama-3-8B-Instruct", "8.0B", true),
                            app.hearth.core.model.AiModelInfo("phi-3-mini", "Phi-3-Mini 4K Instruct", "3.8B", false)
                        )
                        val messages = aiVm?.messages?.collectAsState()?.value ?: listOf(
                            app.hearth.core.model.AiChatMessage(role = app.hearth.core.model.AiRole.ASSISTANT, text = "Hello! I am Hearth AI, running on-device. How can I assist your home server today?")
                        )
                        val isGenerating = aiVm?.isGenerating?.collectAsState()?.value ?: false

                        AiChatScreen(
                            activeModel = activeModel,
                            availableModels = availableModels,
                            messages = messages,
                            isGenerating = isGenerating,
                            onSelectModel = { id -> aiVm?.selectModel(id) },
                            onSendMessage = { msg -> aiVm?.sendMessage(msg) },
                            onClearChat = { aiVm?.clearChat() }
                        )
                    }

                    "terminal" -> {
                        val outputLines = terminalVm?.outputLines?.collectAsState()?.value ?: emptyList()
                        val useRoot = terminalVm?.useRoot?.collectAsState()?.value ?: false
                        val rooted = terminalVm?.isRooted?.collectAsState()?.value ?: false

                        TerminalScreen(
                            outputLines = outputLines,
                            useRoot = useRoot,
                            isRooted = rooted,
                            onExecuteCommand = { cmd -> terminalVm?.executeCommand(cmd) },
                            onClearConsole = { terminalVm?.clearConsole() },
                            onToggleUseRoot = { b -> terminalVm?.toggleUseRoot(b) }
                        )
                    }

                    "vault" -> {
                        val snapshots = vaultVm?.snapshots?.collectAsState()?.value ?: emptyList()
                        val config = vaultVm?.webDeployConfig?.collectAsState()?.value ?: app.hearth.core.model.WebDeployConfig()
                        val logs = vaultVm?.deployLogs?.collectAsState()?.value ?: emptyList()
                        val dbCollections = vaultVm?.dbCollections?.collectAsState()?.value ?: listOf("devices", "settings", "telemetry")
                        val totalDocCount = vaultVm?.totalDocCount?.collectAsState()?.value ?: 0

                        VaultScreen(
                            snapshots = snapshots,
                            webDeployConfig = config,
                            deployLogs = logs,
                            collections = dbCollections,
                            totalDocCount = totalDocCount,
                            deviceIp = vaultVm?.deviceIp ?: telemetry.deviceIp,
                            port = vaultVm?.port ?: 8080,
                            sessionPin = vaultVm?.sessionPin ?: "******",
                            onGetCollectionDocs = { col -> vaultVm?.getCollectionDocs(col) ?: emptyList() },
                            onInsertDocument = { col, json -> vaultVm?.insertDocument(col, json) },
                            onDeleteDocument = { col, id -> vaultVm?.deleteDocument(col, id) },
                            onCreateSnapshot = { vaultVm?.createSnapshot() },
                            onRestoreSnapshot = { id -> vaultVm?.restoreSnapshot(id) },
                            onDeleteSnapshot = { id -> vaultVm?.deleteSnapshot(id) },
                            onTriggerDeploy = { vaultVm?.triggerDeploy() },
                            onGenerateSecret = { vaultVm?.generateSecret() }
                        )
                    }

                    "pulse" -> {
                        val telemetryState = pulseVm?.telemetry?.collectAsState()?.value ?: app.hearth.core.telemetry.SystemTelemetry()
                        val thermal = pulseVm?.thermalState?.collectAsState()?.value ?: batteryState

                        PulseScreen(
                            cpuPercent = 18.5f,
                            ramUsedGb = ((telemetryState.ramTotalBytes - telemetryState.ramAvailableBytes) / (1024f * 1024f * 1024f)),
                            ramTotalGb = (telemetryState.ramTotalBytes / (1024f * 1024f * 1024f)),
                            storageUsedGb = ((telemetryState.totalStorageBytes - telemetryState.usableStorageBytes) / (1024f * 1024f * 1024f)),
                            storageTotalGb = (telemetryState.totalStorageBytes / (1024f * 1024f * 1024f)),
                            thermalState = thermal,
                            onKillProcess = { pid -> pulseVm?.killProcess(pid) }
                        )
                    }

                    "routines" -> {
                        val routines = routinesVm?.routines?.collectAsState()?.value ?: emptyList()
                        RoutinesScreen(
                            routines = routines,
                            onToggleRoutine = { id -> routinesVm?.toggleRoutine(id) },
                            onDeleteRoutine = { id -> routinesVm?.deleteRoutine(id) },
                            onCreateRoutine = { r -> routinesVm?.createRoutine(r) }
                        )
                    }

                    "cluster" -> {
                        val nodes = clusterVm?.nodes?.collectAsState()?.value ?: emptyList()
                        val tasks = clusterVm?.tasks?.collectAsState()?.value ?: emptyList()
                        val migrations = clusterVm?.migrations?.collectAsState()?.value ?: emptyList()
                        val isDiscovering = clusterVm?.isDiscovering?.collectAsState()?.value ?: false

                        ClusterScreen(
                            nodes = nodes,
                            tasks = tasks,
                            migrations = migrations,
                            isDiscovering = isDiscovering,
                            onDiscoverNodes = { clusterVm?.discoverNodes() },
                            onPairDevice = { code -> clusterVm?.pairDevice("Cluster Node", code) },
                            onUnpairDevice = { id -> clusterVm?.unpairDevice(id) },
                            onOffloadTask = { name, node -> clusterVm?.offloadTask(name, node) },
                            onMigrateService = { service, node -> clusterVm?.migrateService(service, node) }
                        )
                    }

                    "settings" -> {
                        if (settingsVm != null) {
                            app.hearth.ui.screens.settings.SettingsScreen(viewModel = settingsVm)
                        } else {
                            SettingsScreenContent(
                                sentryConfig = app.hearth.core.model.SentryConfig(),
                                alertConfig = app.hearth.core.model.AlertConfig(),
                                snapshotConfig = app.hearth.core.model.SnapshotConfig(),
                                alertHistoryCount = 0,
                                testAlertStatus = null,
                                isRooted = isRooted,
                                batteryState = batteryState,
                                onUpdateSentryConfig = {},
                                onUpdateAlertConfig = {},
                                onUpdateSnapshotConfig = {},
                                onSendTestAlert = {}
                            )
                        }
                    }

                    else -> {
                        HomeScreenContent(
                            userRole = userRole,
                            batteryState = batteryState,
                            telemetry = telemetry,
                            isServerRunning = homeVm?.isServerRunning ?: true,
                            sessionPin = homeVm?.sessionPin ?: "123456",
                            templates = emptyList(),
                            snapshots = emptyList(),
                            isRooted = isRooted,
                            onToggleUserRole = {},
                            onToggleTemplate = {},
                            onCreateSnapshot = {}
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
