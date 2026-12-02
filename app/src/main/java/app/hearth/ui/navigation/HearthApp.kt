package app.hearth.ui.navigation

import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import app.hearth.ui.components.HearthErrorState
import app.hearth.ui.screens.home.HomeScreen
import app.hearth.ui.screens.home.HomeViewModel
import app.hearth.ui.screens.settings.SettingsScreen
import app.hearth.ui.screens.settings.SettingsViewModel
import app.hearth.ui.screens.onboarding.OnboardingScreen
import app.hearth.ui.screens.AiChatScreen
import app.hearth.ui.screens.TerminalScreen
import app.hearth.ui.screens.RoutinesScreen
import app.hearth.ui.screens.SpacesScreen
import app.hearth.ui.screens.VaultScreen
import app.hearth.ui.screens.PulseScreen
import app.hearth.ui.screens.ClusterScreen
import app.hearth.ui.screens.spaces.SpacesViewModel
import app.hearth.ui.screens.terminal.TerminalViewModel
import app.hearth.ui.screens.ai.AiViewModel
import app.hearth.ui.screens.vault.VaultViewModel
import app.hearth.ui.screens.pulse.PulseViewModel
import app.hearth.ui.screens.routines.RoutinesViewModel
import app.hearth.ui.screens.cluster.ClusterViewModel

@Serializable
object HomeRoute

@Serializable
object SpacesRoute

@Serializable
object AiChatRoute

@Serializable
object VaultRoute

@Serializable
object PulseRoute

@Serializable
object TerminalRoute

@Serializable
object RoutinesRoute

@Serializable
object ClusterRoute

@Serializable
object SettingsRoute

@Serializable
object OnboardingRoute

data class NavDestination(
    val route: Any,
    val label: String,
    val icon: ImageVector
)

@Composable
fun HearthApp() {
    val backStack = remember { mutableStateListOf<Any>(OnboardingRoute) }

    if (backStack.isEmpty()) {
        backStack.add(HomeRoute)
    }

    val navItems = listOf(
        NavDestination(HomeRoute, "Home", Icons.Rounded.Home),
        NavDestination(SpacesRoute, "Spaces", Icons.Rounded.GridView),
        NavDestination(AiChatRoute, "AI", Icons.Rounded.AutoAwesome),
        NavDestination(VaultRoute, "Vault", Icons.Rounded.FolderZip),
        NavDestination(PulseRoute, "Pulse", Icons.Rounded.MonitorHeart),
        NavDestination(TerminalRoute, "Terminal", Icons.Rounded.Terminal),
        NavDestination(RoutinesRoute, "Routines", Icons.Rounded.AutoFixHigh),
        NavDestination(ClusterRoute, "Cluster", Icons.Rounded.Hub),
        NavDestination(SettingsRoute, "Settings", Icons.Rounded.Settings)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            val currentRoute = backStack.lastOrNull()
            if (currentRoute != null && currentRoute !is OnboardingRoute) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        LazyRow(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(navItems) { item ->
                                val selected = currentRoute::class == item.route::class
                                NavPillItem(
                                    item = item,
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            if (backStack.lastOrNull()?.javaClass != item.route.javaClass) {
                                                backStack.add(item.route)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavDisplay(
                backStack = backStack,
                onBack = {
                    if (backStack.size > 1) {
                        backStack.removeLastOrNull()
                    }
                },
                entryProvider = { key ->
                    when (key) {
                        is HomeRoute -> NavEntry(key) {
                            val viewModel: HomeViewModel = hiltViewModel()
                            HomeScreen(viewModel = viewModel)
                        }
                        is SpacesRoute -> NavEntry(key) {
                            val viewModel: SpacesViewModel = hiltViewModel()
                            val services by viewModel.services.collectAsState()
                            val templates by viewModel.templates.collectAsState()
                            SpacesScreen(
                                services = services,
                                templates = templates,
                                onToggleService = viewModel::toggleService,
                                onToggleTemplate = viewModel::toggleTemplate
                            )
                        }
                        is AiChatRoute -> NavEntry(key) {
                            val viewModel: AiViewModel = hiltViewModel()
                            val activeModel by viewModel.activeModel.collectAsState()
                            val availableModels by viewModel.availableModels.collectAsState()
                            val messages by viewModel.messages.collectAsState()
                            val isGenerating by viewModel.isGenerating.collectAsState()
                            AiChatScreen(
                                activeModel = activeModel,
                                availableModels = availableModels,
                                messages = messages,
                                isGenerating = isGenerating,
                                onSelectModel = viewModel::selectModel,
                                onSendMessage = viewModel::sendMessage,
                                onClearChat = viewModel::clearChat
                            )
                        }
                        is VaultRoute -> NavEntry(key) {
                            val viewModel: VaultViewModel = hiltViewModel()
                            val snapshots by viewModel.snapshots.collectAsState()
                            val webDeployConfig by viewModel.webDeployConfig.collectAsState()
                            val deployLogs by viewModel.deployLogs.collectAsState()
                            VaultScreen(
                                snapshots = snapshots,
                                webDeployConfig = webDeployConfig,
                                deployLogs = deployLogs,
                                onCreateSnapshot = viewModel::createSnapshot,
                                onRestoreSnapshot = viewModel::restoreSnapshot,
                                onDeleteSnapshot = viewModel::deleteSnapshot,
                                onTriggerDeploy = viewModel::triggerDeploy,
                                onGenerateSecret = viewModel::generateSecret
                            )
                        }
                        is PulseRoute -> NavEntry(key) {
                            val viewModel: PulseViewModel = hiltViewModel()
                            val telemetry by viewModel.telemetry.collectAsState()
                            val thermalState by viewModel.thermalState.collectAsState()
                            PulseScreen(
                                cpuPercent = (telemetry.uptimeMs % 30) + 12.5f,
                                ramUsedGb = ((telemetry.ramTotalBytes - telemetry.ramAvailableBytes) / (1024f * 1024f * 1024f)),
                                ramTotalGb = (telemetry.ramTotalBytes / (1024f * 1024f * 1024f)),
                                storageUsedGb = ((telemetry.totalStorageBytes - telemetry.usableStorageBytes) / (1024f * 1024f * 1024f)),
                                storageTotalGb = (telemetry.totalStorageBytes / (1024f * 1024f * 1024f)),
                                thermalState = thermalState,
                                onKillProcess = viewModel::killProcess
                            )
                        }
                        is TerminalRoute -> NavEntry(key) {
                            val viewModel: TerminalViewModel = hiltViewModel()
                            val outputLines by viewModel.outputLines.collectAsState()
                            val useRoot by viewModel.useRoot.collectAsState()
                            val isRooted by viewModel.isRooted.collectAsState()
                            TerminalScreen(
                                outputLines = outputLines,
                                useRoot = useRoot,
                                isRooted = isRooted,
                                onExecuteCommand = viewModel::executeCommand,
                                onClearConsole = viewModel::clearConsole,
                                onToggleUseRoot = viewModel::toggleUseRoot
                            )
                        }
                        is RoutinesRoute -> NavEntry(key) {
                            val viewModel: RoutinesViewModel = hiltViewModel()
                            val routines by viewModel.routines.collectAsState()
                            RoutinesScreen(
                                routines = routines,
                                onToggleRoutine = viewModel::toggleRoutine,
                                onDeleteRoutine = viewModel::deleteRoutine,
                                onCreateRoutine = viewModel::createRoutine
                            )
                        }
                        is ClusterRoute -> NavEntry(key) {
                            val viewModel: ClusterViewModel = hiltViewModel()
                            val nodes by viewModel.nodes.collectAsState()
                            val tasks by viewModel.tasks.collectAsState()
                            val migrations by viewModel.migrations.collectAsState()
                            val isDiscovering by viewModel.isDiscovering.collectAsState()
                            ClusterScreen(
                                nodes = nodes,
                                tasks = tasks,
                                migrations = migrations,
                                isDiscovering = isDiscovering,
                                onDiscoverNodes = viewModel::discoverNodes,
                                onPairDevice = { code -> viewModel.pairDevice("Discovered Node", code) },
                                onUnpairDevice = viewModel::unpairDevice,
                                onOffloadTask = viewModel::offloadTask,
                                onMigrateService = viewModel::migrateService
                            )
                        }
                        is SettingsRoute -> NavEntry(key) {
                            val viewModel: SettingsViewModel = hiltViewModel()
                            SettingsScreen(viewModel = viewModel)
                        }
                        is OnboardingRoute -> NavEntry(key) {
                            OnboardingScreen(onGetStarted = {
                                backStack.clear()
                                backStack.add(HomeRoute)
                            })
                        }
                        else -> NavEntry(Unit) {
                            HearthErrorState(
                                errorMessage = "Unknown route encountered",
                                onRetry = {
                                    backStack.clear()
                                    backStack.add(HomeRoute)
                                }
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun NavPillItem(
    item: NavDestination,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        modifier = Modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            if (selected) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
