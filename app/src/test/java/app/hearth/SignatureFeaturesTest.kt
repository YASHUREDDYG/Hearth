package app.hearth

import app.hearth.core.model.AlertChannel
import app.hearth.core.model.AlertConfig
import app.hearth.core.model.AlertSeverity
import app.hearth.core.model.BackupFrequency
import app.hearth.core.model.BackupTarget
import app.hearth.core.model.SafetyStatus
import app.hearth.core.model.SentryConfig
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.model.TemplateStatus
import app.hearth.core.model.UserRole
import app.hearth.server.manager.BatteryThermalManager
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.notifier.HealthAlertNotifier
import app.hearth.server.repository.TemplateDeploymentRepository
import app.hearth.ui.screens.home.HomeViewModel
import app.hearth.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class SignatureFeaturesTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var healthAlertNotifier: HealthAlertNotifier
    private lateinit var batteryThermalManager: BatteryThermalManager
    private lateinit var templateRepository: TemplateDeploymentRepository
    private lateinit var snapshotManager: SnapshotManager

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        healthAlertNotifier = HealthAlertNotifier()
        batteryThermalManager = BatteryThermalManager(healthAlertNotifier)
        templateRepository = TemplateDeploymentRepository()
        snapshotManager = SnapshotManager()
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
        val state = batteryThermalManager.evaluateState(
            currentLevel = 82,
            currentTemp = 35.0f,
            isCharging = true
        )

        assertEquals(SafetyStatus.WARNING, state.safetyStatus)
        assertFalse(state.isCharging) // Protection halts charging
        assertFalse(state.isThermalThrottling)

        // Verify alert was dispatched
        val alerts = healthAlertNotifier.alertHistory.value
        assertTrue(alerts.any { it.channel == AlertChannel.BATTERY_FULL })
    }

    @Test
    fun `battery sentry triggers critical and throttling on temperature overheat`() {
        val state = batteryThermalManager.evaluateState(
            currentLevel = 70,
            currentTemp = 46.5f, // > 45.0°C limit
            isCharging = true
        )

        assertEquals(SafetyStatus.CRITICAL, state.safetyStatus)
        assertTrue(state.isThermalThrottling)
        assertFalse(state.isCharging)

        // Verify critical alert was dispatched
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

        // With new config (90% limit, 50°C max temp), 85% charge and 46°C should be NORMAL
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
    fun `deploying and uninstalling template updates status correctly`() {
        val templateId = "pihole-alt"

        templateRepository.deployTemplate(templateId)
        var template = templateRepository.getTemplateById(templateId)
        assertEquals(TemplateStatus.INSTALLED, template?.status)

        templateRepository.uninstallTemplate(templateId)
        template = templateRepository.getTemplateById(templateId)
        assertEquals(TemplateStatus.AVAILABLE, template?.status)
    }

    @Test
    fun `toggle template status switches between installed and available`() {
        val templateId = "vault-nas"

        templateRepository.toggleTemplateStatus(templateId)
        val toggledStatus = templateRepository.getTemplateById(templateId)?.status
        assertEquals(TemplateStatus.INSTALLED, toggledStatus)

        templateRepository.toggleTemplateStatus(templateId)
        val revertedStatus = templateRepository.getTemplateById(templateId)?.status
        assertEquals(TemplateStatus.AVAILABLE, revertedStatus)
    }

    // 3. SCHEDULED SNAPSHOT VAULT TESTS
    @Test
    fun `snapshot manager creates new snapshot and updates config timestamp`() {
        val initialCount = snapshotManager.snapshots.value.size

        val newSnapshot = snapshotManager.createSnapshot(name = "Test Snapshot", target = BackupTarget.REMOTE_CLOUD)

        assertEquals(initialCount + 1, snapshotManager.snapshots.value.size)
        assertEquals("Test Snapshot", newSnapshot.name)
        assertEquals(BackupTarget.REMOTE_CLOUD, newSnapshot.target)
        assertEquals(newSnapshot.timestampMillis, snapshotManager.snapshotConfig.value.lastBackupTimestamp)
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
        val viewModel = HomeViewModel(batteryThermalManager, templateRepository, snapshotManager)

        assertEquals(UserRole.ADMIN, viewModel.userRole.value)

        viewModel.toggleUserRole()
        assertEquals(UserRole.FAMILY, viewModel.userRole.value)

        viewModel.setUserRole(UserRole.ADMIN)
        assertEquals(UserRole.ADMIN, viewModel.userRole.value)
    }

    // 5. SERVER HEALTH ALERTS TESTS
    @Test
    fun `health alert notifier dispatches test alert when enabled`() {
        val testAlert = healthAlertNotifier.sendTestAlert()

        assertNotNull(testAlert)
        assertEquals(1, healthAlertNotifier.alertHistory.value.size)
        assertEquals("Hearth Health Alert Test", testAlert?.title)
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
        val viewModel = SettingsViewModel(batteryThermalManager, healthAlertNotifier, snapshotManager)

        viewModel.updateSentryConfig(SentryConfig(targetThresholdPercent = 75))
        assertEquals(75, viewModel.sentryConfig.value.targetThresholdPercent)

        viewModel.updateAlertConfig(AlertConfig(webhookUrl = "https://custom.webhook/alert"))
        assertEquals("https://custom.webhook/alert", viewModel.alertConfig.value.webhookUrl)

        viewModel.updateSnapshotConfig(SnapshotConfig(frequency = BackupFrequency.HOURLY))
        assertEquals(BackupFrequency.HOURLY, viewModel.snapshotConfig.value.frequency)
    }
}
