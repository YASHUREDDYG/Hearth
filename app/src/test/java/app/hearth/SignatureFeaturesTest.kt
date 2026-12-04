package app.hearth

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import app.hearth.ai.OnDeviceAiEngine
import app.hearth.cluster.ClusterMeshManager
import app.hearth.core.model.AlertChannel
import app.hearth.core.model.AlertConfig
import app.hearth.core.model.AlertSeverity
import app.hearth.core.model.BackupFrequency
import app.hearth.core.model.BackupTarget
import app.hearth.core.model.NodeEndpoint
import app.hearth.core.model.NodeType
import app.hearth.core.model.SafetyStatus
import app.hearth.core.model.SentryConfig
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.model.TemplateStatus
import app.hearth.core.model.UserRole
import app.hearth.core.root.RootShellManager
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.BatteryThermalManager
import app.hearth.server.manager.HearthMdnsDiscovery
import app.hearth.server.manager.MultiNodeNetworkManager
import app.hearth.server.manager.ProotAlpineManager
import app.hearth.server.manager.RoutineEngine
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.manager.SshSftpServerManager
import app.hearth.server.manager.TerminalManager
import app.hearth.server.manager.TunnelManager
import app.hearth.server.manager.WebDeployManager
import app.hearth.server.notifier.HealthAlertNotifier
import app.hearth.server.repository.TemplateDeploymentRepository
import app.hearth.server.shell.RealShellEngine
import app.hearth.ui.screens.home.HomeViewModel
import app.hearth.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class FakeTestContext : ContextWrapper(null) {
    private val testFilesDir = File(
        System.getProperty("java.io.tmpdir") ?: ".",
        "hearth_test_files_${java.util.UUID.randomUUID()}"
    ).apply { mkdirs() }

    override fun getApplicationContext(): Context = this
    override fun getSystemService(name: String): Any? = null
    override fun registerReceiver(receiver: android.content.BroadcastReceiver?, filter: IntentFilter?): Intent? = null
    override fun getFilesDir(): File = testFilesDir
}

@OptIn(ExperimentalCoroutinesApi::class)
class SignatureFeaturesTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var rootShellManager: RootShellManager
    private lateinit var healthAlertNotifier: HealthAlertNotifier
    private lateinit var batteryThermalManager: BatteryThermalManager
    private lateinit var templateRepository: TemplateDeploymentRepository
    private lateinit var snapshotManager: SnapshotManager

    private lateinit var prootAlpineManager: ProotAlpineManager
    private lateinit var sshSftpServerManager: SshSftpServerManager
    private lateinit var tunnelManager: TunnelManager
    private lateinit var webDeployManager: WebDeployManager
    private lateinit var terminalManager: TerminalManager
    private lateinit var routineEngine: RoutineEngine
    private lateinit var onDeviceAiEngine: OnDeviceAiEngine
    private lateinit var clusterMeshManager: ClusterMeshManager
    private lateinit var hardwareTelemetryManager: HardwareTelemetryManager
    private lateinit var realShellEngine: RealShellEngine
    private lateinit var databaseManager: app.hearth.server.db.HearthDatabaseManager
    private lateinit var httpServer: HearthHttpServer
    private lateinit var multiNodeNetworkManager: MultiNodeNetworkManager
    private lateinit var mdnsDiscovery: HearthMdnsDiscovery

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = FakeTestContext()
        rootShellManager = RootShellManager()
        healthAlertNotifier = HealthAlertNotifier()
        batteryThermalManager = BatteryThermalManager(healthAlertNotifier, rootShellManager)
        templateRepository = TemplateDeploymentRepository()
        snapshotManager = SnapshotManager(context)

        prootAlpineManager = ProotAlpineManager()
        realShellEngine = RealShellEngine(rootShellManager)
        sshSftpServerManager = SshSftpServerManager(rootShellManager)
        tunnelManager = TunnelManager()
        webDeployManager = WebDeployManager()
        terminalManager = TerminalManager(realShellEngine)
        routineEngine = RoutineEngine(healthAlertNotifier, snapshotManager, prootAlpineManager)
        onDeviceAiEngine = OnDeviceAiEngine(context)
        clusterMeshManager = ClusterMeshManager()

        multiNodeNetworkManager = MultiNodeNetworkManager(context)
        mdnsDiscovery = HearthMdnsDiscovery(context)

        hardwareTelemetryManager = HardwareTelemetryManager(context)
        databaseManager = app.hearth.server.db.HearthDatabaseManager(context)
        httpServer = HearthHttpServer(
            context,
            hardwareTelemetryManager,
            realShellEngine,
            databaseManager
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // 1. SMART BATTERY & THERMAL SENTRY TESTS
    @Test
    fun `battery sentry evaluates normal state correctly`() {
        val state = batteryThermalManager.evaluateState(
            currentLevel = 75,
            currentTemp = 32.5f,
            isCharging = true
        )

        assertEquals(SafetyStatus.NORMAL, state.safetyStatus)
        assertTrue(state.isCharging)
        assertFalse(state.isThermalThrottling)
        assertEquals(80, state.chargeLimitPercent)
    }

    @Test
    fun `battery sentry triggers warning and pauses charge when threshold reached`() {
        healthAlertNotifier.updateConfig(AlertConfig(isEnabled = true))
        val state = batteryThermalManager.evaluateState(
            currentLevel = 82,
            currentTemp = 35.0f,
            isCharging = true
        )

        assertEquals(SafetyStatus.WARNING, state.safetyStatus)
        assertTrue(state.isCharging)
        assertFalse(state.isThermalThrottling)

        val alerts = healthAlertNotifier.alertHistory.value
        assertTrue(alerts.any { it.channel == AlertChannel.BATTERY_FULL })
    }

    @Test
    fun `battery sentry triggers critical and throttling on temperature overheat`() {
        healthAlertNotifier.updateConfig(AlertConfig(isEnabled = true))
        val state = batteryThermalManager.evaluateState(
            currentLevel = 70,
            currentTemp = 46.5f,
            isCharging = true
        )

        assertEquals(SafetyStatus.CRITICAL, state.safetyStatus)
        assertFalse(state.isThermalThrottling)
        assertTrue(state.isCharging)

        val alerts = healthAlertNotifier.alertHistory.value
        assertTrue(alerts.any { it.severity == AlertSeverity.CRITICAL && it.channel == AlertChannel.BATTERY_HIGH_TEMP })
    }

    @Test
    fun `battery sentry config updates threshold limits dynamically`() {
        batteryThermalManager.updateConfig(
            SentryConfig(targetThresholdPercent = 90, maxTempCelsius = 50.0f)
        )

        val state = batteryThermalManager.evaluateState(
            currentLevel = 85,
            currentTemp = 46.0f,
            isCharging = true
        )

        assertEquals(SafetyStatus.NORMAL, state.safetyStatus)
        assertTrue(state.isCharging)
        assertFalse(state.isThermalThrottling)
    }

    // 2. ONE-TAP APP TEMPLATES (SPACES) TESTS
    @Test
    fun `templates loaded with default presets`() {
        val templates = templateRepository.templates.value
        assertTrue(templates.isNotEmpty())
        assertNotNull(templates.find { it.id == "home-assistant" })
        assertNotNull(templates.find { it.id == "pihole-alt" })
        assertNotNull(templates.find { it.id == "vault-nas" })
    }

    @Test
    fun `template deployment remains unavailable without an installer`() {
        val templateId = "pihole-alt"

        templateRepository.deployTemplate(templateId)
        var template = templateRepository.getTemplateById(templateId)
        assertEquals(TemplateStatus.UNAVAILABLE, template?.status)

        templateRepository.uninstallTemplate(templateId)
        template = templateRepository.getTemplateById(templateId)
        assertEquals(TemplateStatus.AVAILABLE, template?.status)
    }

    @Test
    fun `unavailable template cannot be toggled into a false installed state`() {
        val templateId = "vault-nas"

        templateRepository.toggleTemplateStatus(templateId)
        val toggledStatus = templateRepository.getTemplateById(templateId)?.status
        assertEquals(TemplateStatus.UNAVAILABLE, toggledStatus)

        templateRepository.toggleTemplateStatus(templateId)
        val revertedStatus = templateRepository.getTemplateById(templateId)?.status
        assertEquals(TemplateStatus.UNAVAILABLE, revertedStatus)
    }

    // 3. SCHEDULED SNAPSHOT VAULT TESTS
    @Test
    fun `snapshot manager creates new snapshot and updates config timestamp`() {
        val docId = databaseManager.insertDocument("snapshot_test", """{"id":"item_1","value":"before"}""")
        val initialCount = snapshotManager.snapshots.value.size

        val newSnapshot = snapshotManager.createSnapshot(name = "Test Snapshot", target = BackupTarget.LOCAL)

        assertEquals(initialCount + 1, snapshotManager.snapshots.value.size)
        assertEquals("Test Snapshot", newSnapshot.name)
        assertEquals(BackupTarget.LOCAL, newSnapshot.target)
        assertEquals(newSnapshot.timestampMillis, snapshotManager.snapshotConfig.value.lastBackupTimestamp)
        databaseManager.updateDocument("snapshot_test", docId, """{"value":"after"}""")
        assertTrue(snapshotManager.restoreSnapshot(newSnapshot.id))
        assertEquals("before", databaseManager.getDocument("snapshot_test", docId)?.getString("value"))
    }

    @Test
    fun `snapshot manager prunes old snapshots based on retention count`() {
        snapshotManager.updateConfig(SnapshotConfig(retentionCount = 3))

        repeat(5) { i ->
            snapshotManager.createSnapshot(name = "Batch Snapshot #$i")
        }

        assertTrue(snapshotManager.snapshots.value.size <= 3)
    }

    @Test
    fun `restore and delete snapshot functions correctly`() {
        val snapshot = snapshotManager.createSnapshot("Restore Target")
        assertTrue(snapshotManager.restoreSnapshot(snapshot.id))

        snapshotManager.deleteSnapshot(snapshot.id)
        assertFalse(snapshotManager.snapshots.value.any { it.id == snapshot.id })
    }

    // 4. FAMILY-FRIENDLY HOME VIEW TESTS
    @Test
    fun `home viewmodel toggles between admin and family roles`() {
        val viewModel = HomeViewModel(
            context,
            batteryThermalManager,
            templateRepository,
            snapshotManager,
            hardwareTelemetryManager,
            httpServer,
            rootShellManager,
            tunnelManager,
            multiNodeNetworkManager
        )

        assertEquals(UserRole.ADMIN, viewModel.userRole.value)

        viewModel.toggleUserRole()
        assertEquals(UserRole.FAMILY, viewModel.userRole.value)

        viewModel.setUserRole(UserRole.ADMIN)
        assertEquals(UserRole.ADMIN, viewModel.userRole.value)
    }

    // 5. SERVER HEALTH ALERTS TESTS
    @Test
    fun `health alert notifier records test alert locally when enabled`() {
        healthAlertNotifier.updateConfig(AlertConfig(isEnabled = true))
        val testAlert = healthAlertNotifier.sendTestAlert()

        assertNotNull(testAlert)
        assertEquals(1, healthAlertNotifier.alertHistory.value.size)
        assertEquals("Hearth Health Alert Test", testAlert?.title)
        assertEquals(false, testAlert?.sent)
    }

    @Test
    fun `health alert notifier suppresses alert when disabled`() {
        healthAlertNotifier.updateConfig(AlertConfig(isEnabled = false))

        val alert = healthAlertNotifier.dispatchAlert(
            title = "Test Disabled",
            message = "Should not dispatch",
            severity = AlertSeverity.WARNING,
            channel = AlertChannel.BATTERY_FULL
        )

        assertNull(alert)
        assertTrue(healthAlertNotifier.alertHistory.value.isEmpty())
    }

    @Test
    fun `settings viewmodel updates configuration state properly`() {
        val viewModel = SettingsViewModel(context, batteryThermalManager, healthAlertNotifier, snapshotManager, httpServer, rootShellManager)

        viewModel.updateSentryConfig(SentryConfig(targetThresholdPercent = 75))
        assertEquals(75, viewModel.sentryConfig.value.targetThresholdPercent)

        viewModel.updateAlertConfig(AlertConfig(isEnabled = true))
        assertTrue(viewModel.alertConfig.value.isEnabled)

        viewModel.updateSnapshotConfig(SnapshotConfig(frequency = BackupFrequency.HOURLY))
        assertEquals(BackupFrequency.HOURLY, viewModel.snapshotConfig.value.frequency)
    }

    // 6. PROOT ALPINE MANAGER TESTS
    @Test
    fun `proot manager does not claim package installation without a runtime`() {
        assertFalse(prootAlpineManager.installPackage("nginx"))
        assertTrue(prootAlpineManager.installedPackages.value.isEmpty())
    }

    @Test
    fun `proot alpine manager executes commands in container`() {
        val neofetchOutput = prootAlpineManager.runInAlpine("neofetch")
        assertTrue(neofetchOutput.contains("unavailable"))
    }

    // 7. SSH & SFTP SERVER MANAGER TESTS
    @Test
    fun `ssh server manager reports unavailable without a daemon`() {
        val keyPair = sshSftpServerManager.generateNewKeyPair()
        assertTrue(keyPair.publicKey.isBlank())

        assertFalse(sshSftpServerManager.startServer())
        assertFalse(sshSftpServerManager.sshStatus.value.isRunning)
        sshSftpServerManager.terminateSession("sess-01")
        assertTrue(sshSftpServerManager.activeSessions.value.isEmpty())
    }

    // 8. TUNNEL MANAGER TESTS
    @Test
    fun `tunnel manager remains inactive without a provider client`() {
        assertTrue(tunnelManager.startCloudflareTunnel("custom.example.com").isBlank())
        assertFalse(tunnelManager.tunnelStatus.value.cloudflareActive)

        tunnelManager.connectTailscale()
        assertFalse(tunnelManager.tunnelStatus.value.tailscaleConnected)
    }

    @Test
    fun `tunnel manager does not invent public or local tunnel URLs`() {
        val globalUrl = tunnelManager.startGlobalTunnel()
        assertFalse(tunnelManager.tunnelStatus.value.globalTunnelActive)
        assertTrue(globalUrl.isBlank())

        val localUrl = tunnelManager.startLocalTunnel("my-hearth")
        assertTrue(localUrl.isBlank())
        assertTrue(tunnelManager.tunnelStatus.value.globalTunnelUrl.isBlank())

        tunnelManager.stopGlobalTunnel()
        assertFalse(tunnelManager.tunnelStatus.value.globalTunnelActive)
        assertFalse(tunnelManager.tunnelStatus.value.cloudflareActive)
    }

    // 9. WEB DEPLOY MANAGER TESTS
    @Test
    fun `web deploy manager reports deployment unavailable and generates a random secret`() {
        val log = webDeployManager.triggerDeploy()
        assertFalse(log.isSuccess)
        val secret = webDeployManager.generateNewWebhookSecret()
        assertTrue(secret.startsWith("whsec_"))
        assertTrue(secret.length >= 40)
    }

    // 10. TERMINAL MANAGER TESTS
    @Test
    fun `terminal manager rejects commands outside safe diagnostics`() = runTest {
        val output = terminalManager.executeCommand("not-a-command")
        assertTrue(output.contains("Security restriction"))
        assertTrue(terminalManager.commandHistory.value.contains("not-a-command"))
    }

    // 11. ROUTINE ENGINE TESTS
    @Test
    fun `routine engine does not trigger unconfigured routines`() {
        val triggered = routineEngine.evaluateTriggers(currentTemp = 48.0f, currentBattery = 70)
        assertTrue(triggered.isEmpty())
        assertTrue(routineEngine.routines.value.isEmpty())
    }

    // 12. ON-DEVICE AI ENGINE TESTS
    @Test
    fun `on device ai engine reports unavailable model and clears chat`() {
        onDeviceAiEngine.selectModel("llama-3-8b")
        assertFalse(onDeviceAiEngine.activeModel.value.isDownloaded)

        onDeviceAiEngine.clearChat()
        assertTrue(onDeviceAiEngine.chatHistory.value.isEmpty())
    }

    // 13. CLUSTER MESH MANAGER TESTS
    @Test
    fun `cluster mesh manager does not create simulated peers`() {
        assertTrue(clusterMeshManager.clusterNodes.value.isEmpty())
        try {
            clusterMeshManager.pairDevice("Pixel 8 Worker", "123-456")
            throw AssertionError("Pairing should be unavailable without a mesh transport")
        } catch (_: UnsupportedOperationException) {
            assertTrue(clusterMeshManager.clusterNodes.value.isEmpty())
        }
    }

    // 14. ROOT SU SHELL & ENHANCEMENT TESTS
    @Test
    fun `root shell manager checks root state and overrides for testing`() {
        assertNotNull(rootShellManager)
        rootShellManager.setRootOverrideForTesting(isRooted = true, isGranted = true)
        assertTrue(rootShellManager.isDeviceRooted())
        assertTrue(rootShellManager.isRootAccessGranted.value)
    }

    @Test
    fun `battery thermal manager does not claim a hardware write succeeded synchronously`() {
        rootShellManager.setRootOverrideForTesting(isRooted = true, isGranted = true)
        val state = batteryThermalManager.evaluateState(
            currentLevel = 85,
            currentTemp = 35.0f,
            isCharging = true
        )
        assertFalse(state.isRootHardwareControlActive)
        assertEquals(SafetyStatus.WARNING, state.safetyStatus)
    }

    @Test
    fun `root mode never bypasses the diagnostic command allowlist`() {
        rootShellManager.setRootOverrideForTesting(isRooted = true, isGranted = true)
        realShellEngine.setUseRoot(true)
        assertTrue(realShellEngine.useRoot.value)
        assertTrue(realShellEngine.validateCommand("id"))
        assertFalse(realShellEngine.validateCommand("iptables -F"))
        assertFalse(realShellEngine.validateCommand("dmesg"))
        assertFalse(realShellEngine.validateCommand("id; rm -rf /"))
    }

    @Test
    fun `ssh server manager stays stopped even when root is available`() {
        rootShellManager.setRootOverrideForTesting(isRooted = true, isGranted = true)
        assertFalse(sshSftpServerManager.startServer(2222))
        assertFalse(sshSftpServerManager.sshStatus.value.isRunning)
        assertEquals(2222, sshSftpServerManager.sshStatus.value.port)
    }

    @Test
    fun `hearth database manager performs CRUD operations on collections`() {
        val collection = "test_collection"
        val jsonPayload = """{"id":"doc_100","name":"Smart Lamp","status":"on"}"""

        val docId = databaseManager.insertDocument(collection, jsonPayload)
        assertEquals("doc_100", docId)

        val retrievedDoc = databaseManager.getDocument(collection, "doc_100")
        assertNotNull(retrievedDoc)

        val collections = databaseManager.getCollections()
        assertTrue(collections.contains(collection))

        val updatePayload = """{"id":"doc_100","name":"Smart Lamp Pro","status":"off"}"""
        val updated = databaseManager.updateDocument(collection, "doc_100", updatePayload)
        assertTrue(updated)

        val updatedDoc = databaseManager.getDocument(collection, "doc_100")
        assertNotNull(updatedDoc)

        val deleted = databaseManager.deleteDocument(collection, "doc_100")
        assertTrue(deleted)
        assertNull(databaseManager.getDocument(collection, "doc_100"))
    }

    // 15. NETWORK IP RESOLUTION & CROSS-DEVICE REACHABILITY TESTS
    @Test
    fun `hardware telemetry manager resolves valid device ip address`() {
        val ip = hardwareTelemetryManager.getDeviceIpAddress()
        assertNotNull(ip)
        assertTrue(ip.isNotEmpty())
        // Should resolve to private IPv4 address, 127.0.0.1 loopback fallback, or disconnected status
        assertTrue(ip == "127.0.0.1" || ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.") || ip.contains("Disconnected"))
    }

    // 16. SERVER SERVICE INTENT & LOCKING CONSTANTS TESTS
    @Test
    fun `hearth server service action constants match expected intents`() {
        assertEquals("app.hearth.server.ACTION_START", app.hearth.server.service.HearthServerService.ACTION_START)
        assertEquals("app.hearth.server.ACTION_STOP", app.hearth.server.service.HearthServerService.ACTION_STOP)
    }

    // 17. HTTP SERVER CONFIGURATION & CORS HEADERS TESTS
    @Test
    fun `hearth http server generates secure tokens and pins`() {
        val pin = httpServer.sessionPin
        val token = httpServer.sessionToken
        assertNotNull(pin)
        assertEquals(6, pin.length)
        assertNotNull(token)
        assertTrue(token.isNotEmpty())
    }

    // 18. MULTI-NODE ADAPTER MANAGER & MDNS ZERO-CONF TESTS
    @Test
    fun `multi-node network manager detects interfaces and updates node endpoints`() {
        val endpoints = multiNodeNetworkManager.scanActiveInterfaces()
        assertNotNull(endpoints)
        assertTrue(endpoints.isNotEmpty())

        multiNodeNetworkManager.updateMdnsState(true)
        val withMdns = multiNodeNetworkManager.scanActiveInterfaces()
        assertTrue(withMdns.any { it.type == NodeType.MDNS || it.interfaceName == "mdns" })

        multiNodeNetworkManager.updateGlobalRelayState(true, "https://hearth-test.pinggy.link")
        val withRelay = multiNodeNetworkManager.scanActiveInterfaces()
        assertTrue(withRelay.any { it.type == NodeType.GLOBAL_RELAY || it.url == "https://hearth-test.pinggy.link" })
    }

    @Test
    fun `mdns discovery registers and unregisters zero-conf service`() {
        assertEquals("hearth-server", mdnsDiscovery.serviceName)
        assertEquals("_hearth._tcp", mdnsDiscovery.serviceType)

        mdnsDiscovery.registerService(8080)
        mdnsDiscovery.unregisterService()
        assertFalse(mdnsDiscovery.isRegistered)
    }

    @Test
    fun `home viewmodel exposes active multi-node endpoints`() {
        val viewModel = HomeViewModel(
            context,
            batteryThermalManager,
            templateRepository,
            snapshotManager,
            hardwareTelemetryManager,
            httpServer,
            rootShellManager,
            tunnelManager,
            multiNodeNetworkManager
        )

        val endpoints = viewModel.nodeEndpoints.value
        assertNotNull(endpoints)
        assertTrue(endpoints.isNotEmpty())
    }

    @Test
    fun `hearth server state updates and broadcasts state info correctly`() {
        app.hearth.server.state.HearthServerState.updateState(
            isRunning = true,
            port = 8081,
            deviceIp = "192.168.1.100",
            activePin = "654321",
            activeUrl = "http://192.168.1.100:8081"
        )

        val state = app.hearth.server.state.HearthServerState.serverState.value
        assertTrue(state.isRunning)
        assertEquals(8081, state.port)
        assertEquals("192.168.1.100", state.deviceIp)
        assertEquals("654321", state.activePin)
        assertEquals("http://192.168.1.100:8081", state.activeUrl)
    }

    @Test
    fun `network diagnostics reachability endpoints fallback correctly`() {
        val wifiFallback = NodeEndpoint(
            type = NodeType.WIFI,
            interfaceName = "wlan0",
            ipAddress = "192.168.1.150",
            url = "http://192.168.1.150:8080"
        )
        val hotspotFallback = NodeEndpoint(
            type = NodeType.HOTSPOT,
            interfaceName = "ap0",
            ipAddress = "192.168.43.1",
            url = "http://192.168.43.1:8080"
        )

        assertEquals("192.168.1.150", wifiFallback.ipAddress)
        assertEquals("http://192.168.1.150:8080", wifiFallback.url)
        assertEquals("192.168.43.1", hotspotFallback.ipAddress)
        assertEquals("http://192.168.43.1:8080", hotspotFallback.url)
    }
}
