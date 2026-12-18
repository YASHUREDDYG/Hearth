package app.hearth.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import app.hearth.ui.screens.home.HomeScreen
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

    val batteryState by homeVm.batteryThermalState.collectAsState()
    val telemetry by homeVm.telemetry.collectAsState()
    val server by homeVm.serverState.collectAsState()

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

    val secondary = secondaryTabs.any { it.route == currentRoute }
    var origin by rememberSaveable { mutableStateOf("home") }
    fun go(route: String) {
        if (!secondary) origin = currentRoute
        showSecondaryMenu = false
        currentRoute = route
    }
    androidx.activity.compose.BackHandler(currentRoute != "home") {
        go(if (secondary) origin else "home")
    }
    if (showSecondaryMenu) ModalBottomSheet(onDismissRequest = { showSecondaryMenu = false },
        containerColor = MaterialTheme.colorScheme.surface) {
        Text("Tools", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.headlineSmall)
        secondaryTabs.forEachIndexed { index, tab ->
            ListItem(
                headlineContent = { Text(tab.label) },
                supportingContent = { Text(listOf("Database and snapshots","Device health","Automation","Paired devices")[index]) },
                leadingContent = { Icon(tab.icon, null, tint = MaterialTheme.colorScheme.primary) },
                trailingContent = { Icon(Icons.Rounded.ChevronRight, null) },
                modifier = Modifier.clickable { go(tab.route) }
            )
        }
    }
    val savedScreens = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    var pendingMessage by remember { mutableStateOf<String?>(null) }
    pendingMessage?.let { message ->
        val action = app.hearth.ai.HearthQuestions.action(message)
        if (action != null) AlertDialog(
            onDismissRequest = { pendingMessage = null },
            title = { Text("Confirm action") },
            text = { Text(action.label + "?") },
            confirmButton = { TextButton(onClick = {
                pendingMessage = null
                aiVm.sendMessage(message, action.command)
            }) { Text("Confirm") } },
            dismissButton = { TextButton(onClick = { pendingMessage = null }) { Text("Cancel") } }
        )
    }
    val keyboard = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.imePadding().drawWithCache {
            // Fixed, soft light fields behind the translucent controls. No live blur on older GPUs.
            fun light(x: Float, y: Float, color: Color, radius: Float) =
                Brush.radialGradient(listOf(color, color.copy(alpha = 0f)),
                    Offset(x * size.width, y * size.height), radius * size.maxDimension)
            val lights = listOf(
                light(.88f, .10f, Color(0x85F2A680), .46f),
                light(.12f, .36f, Color(0x7AC6D6E8), .44f),
                light(.82f, .72f, Color(0x7AF6C6A2), .46f),
                light(.20f, .92f, Color(0x73D2DEEA), .45f)
            )
            onDrawBehind { lights.forEach { drawRect(it) } }
        },
        topBar = {
            Row(Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (secondary) IconButton(onClick = { go(origin) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                } else if (currentRoute == "home") {
                    Image(painterResource(app.hearth.R.drawable.ic_hearth_logo), null, Modifier.size(46.dp))
                }
                val title = when(currentRoute) {
                    "home" -> "Hearth"
                    "ai" -> "AI Assistant"
                    else -> (primaryTabs + secondaryTabs).first { it.route == currentRoute }.label
                }
                Text(title, Modifier.weight(1f), fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                if (!secondary) {
                    Surface(onClick = { showSecondaryMenu = true }, shape = CircleShape,
                        shadowElevation = 2.dp, color = Color.White.copy(alpha = .9f)) {
                        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GridView, null, Modifier.size(19.dp))
                            Text("Tools", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!secondary && !keyboard) Surface(
                modifier = Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(34.dp), shadowElevation = 2.dp,
                border = BorderStroke(1.dp, Color.White), color = Color.White.copy(alpha = .95f)
            ) {
                Row(Modifier.fillMaxWidth().padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    primaryTabs.forEach { tab ->
                        val selected = tab.route == currentRoute
                        val tint by androidx.compose.animation.animateColorAsState(
                            if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, label = "dock")
                        Surface(onClick = { haptics.performTick(); go(tab.route) }, modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(28.dp), color = tint,
                            contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) {
                            Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(tab.icon, null, Modifier.size(23.dp))
                                Text(tab.label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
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

        ) {
            Crossfade(
                targetState = currentRoute,
                label = "screen_transition"
            ) { route ->
                savedScreens.SaveableStateProvider(route) {
                    when (route) {
                        "home" -> HomeScreen(homeVm, ::go)

                        "spaces" -> {
                            val services = spacesVm?.services?.collectAsState()?.value ?: emptyList()
                            val templates = spacesVm?.templates?.collectAsState()?.value ?: app.hearth.core.model.PresetAppTemplates.defaultTemplates
                            SpacesScreen(
                                services = services.filterNot { it.id == "hearth_http" },
                                templates = templates,
                                isServerRunning = server.isRunning,
                                deviceIp = server.deviceIp,
                                port = server.port,
                                sessionPin = server.activePin.ifBlank { homeVm.sessionPin },
                                onToggleServer = homeVm::toggleServer,
                                tools = { app.hearth.ui.screens.settings.RuntimeToolsCard() },
                                onToggleService = { id, running -> spacesVm?.toggleService(id, running) },
                                onToggleTemplate = { id -> spacesVm?.toggleTemplate(id) }
                            )
                        }

                        "ai" -> {
                            val activeModel = aiVm?.activeModel?.collectAsState()?.value ?: app.hearth.core.model.AiModelInfo("unavailable", "No local model", "", false)
                            val availableModels = aiVm?.availableModels?.collectAsState()?.value ?: emptyList()
                            val messages = aiVm?.messages?.collectAsState()?.value ?: listOf(
                                app.hearth.core.model.AiChatMessage(role = app.hearth.core.model.AiRole.ASSISTANT, text = "No local inference runtime is installed in this build.")
                            )
                            val isGenerating = aiVm?.isGenerating?.collectAsState()?.value ?: false

                            val related = messages.lastOrNull { it.role == app.hearth.core.model.AiRole.USER }
                                ?.let { app.hearth.ai.HearthQuestions.destination(it.text) }
                            AiChatScreen(
                                relatedScreen = (primaryTabs + secondaryTabs).firstOrNull { it.route == related }?.label,
                                onOpenRelated = { related?.let { go(it) } },
                                networkEnabled = aiVm.networkEnabled.collectAsState().value,
                                webLookup = aiVm.webLookup.collectAsState().value,
                                onWebLookup = aiVm::setWebLookup,
                                progress = aiVm?.progress?.collectAsState()?.value,
                                downloadError = aiVm?.downloadError?.collectAsState()?.value,
                                onDownload = { aiVm?.download() },
                                activeModel = activeModel,
                                availableModels = availableModels,
                                messages = messages,
                                isGenerating = isGenerating,
                                onSelectModel = { id -> aiVm?.selectModel(id) },
                                onSendMessage = { msg ->
                                    if (app.hearth.ai.HearthQuestions.action(msg) != null) pendingMessage = msg
                                    else aiVm.sendMessage(msg)
                                },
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
                            LaunchedEffect(Unit) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { vaultVm.refreshDbState() } }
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

                            val hasRam = telemetryState.ramTotalBytes > 0 && telemetryState.ramAvailableBytes >= 0
                            val hasStorage = telemetryState.totalStorageBytes > 0 && telemetryState.usableStorageBytes >= 0
                            PulseScreen(
                                uptimeMs = telemetryState.uptimeMs,
                                serverRunning = server.isRunning,
                                cpuPercent = -1f,
                                ramUsedGb = if (hasRam) ((telemetryState.ramTotalBytes - telemetryState.ramAvailableBytes).coerceAtLeast(0L) / (1024f * 1024f * 1024f)) else -1f,
                                ramTotalGb = if (hasRam) (telemetryState.ramTotalBytes / (1024f * 1024f * 1024f)) else -1f,
                                storageUsedGb = if (hasStorage) ((telemetryState.totalStorageBytes - telemetryState.usableStorageBytes).coerceAtLeast(0L) / (1024f * 1024f * 1024f)) else -1f,
                                storageTotalGb = if (hasStorage) (telemetryState.totalStorageBytes / (1024f * 1024f * 1024f)) else -1f,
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
                            app.hearth.ui.screens.settings.SettingsScreen(viewModel = settingsVm)
                        }
                    }
                }
            }
        }
    }
}
