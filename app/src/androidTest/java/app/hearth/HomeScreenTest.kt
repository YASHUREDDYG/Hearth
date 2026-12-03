package app.hearth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.hearth.core.model.AppTemplate
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.SafetyStatus
import app.hearth.core.model.TemplateStatus
import app.hearth.core.model.UserRole
import app.hearth.ui.screens.home.HomeScreenContent
import app.hearth.ui.theme.HearthTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testAdminModeRendering() {
        composeTestRule.setContent {
            HearthTheme {
                HomeScreenContent(
                    userRole = UserRole.ADMIN,
                    batteryState = BatteryThermalState(
                        batteryLevel = 80,
                        temperatureCelsius = 30.0f,
                        safetyStatus = SafetyStatus.NORMAL
                    ),
                    templates = listOf(
                        AppTemplate(
                            id = "pihole-alt",
                            name = "Pi-hole DNS",
                            category = "DNS",
                            description = "Ad blocking",
                            iconName = "dns",
                            status = TemplateStatus.AVAILABLE,
                            port = 8053,
                            memoryMb = 128
                        )
                    ),
                    snapshots = emptyList(),
                    onToggleUserRole = {},
                    onToggleTemplate = {},
                    onCreateSnapshot = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Admin Dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithText("Smart Battery & Thermal Sentry").assertIsDisplayed()
        composeTestRule.onNodeWithText("One-Tap Spaces & App Templates").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scheduled Snapshot Vault").assertIsDisplayed()
    }

    @Test
    fun testFamilyModeRendering() {
        composeTestRule.setContent {
            HearthTheme {
                HomeScreenContent(
                    userRole = UserRole.FAMILY,
                    batteryState = BatteryThermalState(),
                    templates = emptyList(),
                    snapshots = emptyList(),
                    onToggleUserRole = {},
                    onToggleTemplate = {},
                    onCreateSnapshot = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Family Home").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hearth Hub Online").assertIsDisplayed()
        composeTestRule.onNodeWithText("Home Services").assertIsDisplayed()
        composeTestRule.onNodeWithText("Media Player").assertIsDisplayed()
    }

    @Test
    fun testModeSwitchingInteraction() {
        var currentRole = UserRole.ADMIN
        composeTestRule.setContent {
            HearthTheme {
                HomeScreenContent(
                    userRole = currentRole,
                    batteryState = BatteryThermalState(),
                    templates = emptyList(),
                    snapshots = emptyList(),
                    onToggleUserRole = {
                        currentRole = if (currentRole == UserRole.ADMIN) UserRole.FAMILY else UserRole.ADMIN
                    },
                    onToggleTemplate = {},
                    onCreateSnapshot = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Admin").assertIsDisplayed()
        composeTestRule.onNodeWithText("Admin").performClick()
        assertEquals(UserRole.FAMILY, currentRole)
    }

    @Test
    fun testButtonInteractions() {
        var snapshotCreated = false
        var templateToggled: String? = null

        composeTestRule.setContent {
            HearthTheme {
                HomeScreenContent(
                    userRole = UserRole.ADMIN,
                    batteryState = BatteryThermalState(),
                    templates = listOf(
                        AppTemplate(
                            id = "pihole-alt",
                            name = "Pi-hole DNS",
                            category = "DNS",
                            description = "Ad blocking",
                            iconName = "dns",
                            status = TemplateStatus.AVAILABLE,
                            port = 8053,
                            memoryMb = 128
                        )
                    ),
                    snapshots = emptyList(),
                    onToggleUserRole = {},
                    onToggleTemplate = { templateToggled = it },
                    onCreateSnapshot = { snapshotCreated = true }
                )
            }
        }

        composeTestRule.onNodeWithText("1-Tap Deploy").performClick()
        assertEquals("pihole-alt", templateToggled)

        composeTestRule.onNodeWithText("Create Instant System Snapshot").performClick()
        assertTrue(snapshotCreated)
    }

    @Test
    fun testNetworkDiagnosticsDialogInteraction() {
        composeTestRule.setContent {
            HearthTheme {
                HomeScreenContent(
                    userRole = UserRole.ADMIN,
                    batteryState = BatteryThermalState(),
                    telemetry = app.hearth.core.telemetry.SystemTelemetry(deviceIp = "192.168.1.100"),
                    isServerRunning = true,
                    sessionPin = "123456",
                    port = 8080,
                    templates = emptyList(),
                    snapshots = emptyList(),
                    onToggleUserRole = {},
                    onToggleTemplate = {},
                    onCreateSnapshot = {}
                )
            }
        }

        composeTestRule.onNodeWithText("🔍 Network Connection Diagnostics").assertIsDisplayed()
        composeTestRule.onNodeWithText("🔍 Network Connection Diagnostics").performClick()

        composeTestRule.onNodeWithText("Network Connection Diagnostics").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bound to 0.0.0.0:8080").assertIsDisplayed()
        composeTestRule.onNodeWithText("http://192.168.1.100:8080").assertIsDisplayed()
        composeTestRule.onNodeWithText("http://192.168.43.1:8080").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hotspot Method (Recommended)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Global Tunnel Method").assertIsDisplayed()
        composeTestRule.onNodeWithText("Router AP Isolation").assertIsDisplayed()

        composeTestRule.onNodeWithText("Close Diagnostics").performClick()
    }
}
