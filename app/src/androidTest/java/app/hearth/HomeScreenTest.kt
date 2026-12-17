package app.hearth

import androidx.compose.ui.test.*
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

    private fun launchHome(running: Boolean = false, navigate: (String) -> Unit = {},
        change: (Boolean) -> Unit = {}, snapshot: () -> Unit = {}, toggle: (String) -> Unit = {}) {
        val role = androidx.compose.runtime.mutableStateOf(UserRole.ADMIN)
        composeTestRule.setContent {
            HearthTheme {
                HomeScreenContent(
                    userRole = role.value,
                    batteryState = BatteryThermalState(),
                    telemetry = app.hearth.core.telemetry.SystemTelemetry(deviceIp = "192.168.1.100"),
                    isServerRunning = running,
                    sessionPin = "123456",
                    templates = listOf(AppTemplate(id = "example", name = "Example", category = "Test",
                        description = "Test", iconName = "dns", status = TemplateStatus.AVAILABLE, port = 8053, memoryMb = 128)),
                    snapshots = emptyList(),
                    navigate = navigate,
                    onToggleUserRole = { role.value = if (role.value == UserRole.ADMIN) UserRole.FAMILY else UserRole.ADMIN },
                    onToggleServer = change, onToggleTemplate = toggle, onCreateSnapshot = snapshot
                )
            }
        }
    }

    @Test fun stoppedHomeAndShortcuts() {
        var target = ""
        var start = false
        launchHome(navigate = { target = it }, change = { start = it })
        composeTestRule.onNodeWithText("Server stopped").assertIsDisplayed()
        composeTestRule.onNodeWithText("Session PIN").assertDoesNotExist()
        composeTestRule.onNodeWithText("Start server").performClick()
        assertTrue(start)
        listOf("Hearth DB" to "vault", "AI Assistant" to "ai", "View all" to "pulse").forEach { (label, route) ->
            composeTestRule.onNodeWithText(label).performScrollTo().performClick()
            assertEquals(route, target)
        }
    }

    @Test fun familyCanReturnToAdmin() {
        launchHome()
        composeTestRule.onNodeWithText("Family").performClick()
        composeTestRule.onNodeWithText("Welcome home").assertIsDisplayed()
        composeTestRule.onNodeWithText("Start server").assertDoesNotExist()
        composeTestRule.onNodeWithText("Admin").performClick()
        composeTestRule.onNodeWithText("Start server").assertIsDisplayed()
    }

    @Test fun pinAndDiagnostics() {
        launchHome(true)
        composeTestRule.onNodeWithText("http://192.168.1.100:8080").assertIsDisplayed()
        composeTestRule.onNodeWithText("123456").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Show PIN").performClick()
        composeTestRule.onNodeWithText("123456").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Hide PIN").performClick()
        composeTestRule.onNodeWithContentDescription("Network diagnostics").performClick()
        composeTestRule.onNodeWithText("Server running on port 8080").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").performClick()
    }

    @Test fun stopNeedsConfirmation() {
        var running = true
        launchHome(true, change = { running = it })
        composeTestRule.onNodeWithText("Stop server").performClick()
        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(running)
        composeTestRule.onNodeWithText("Stop server").performClick()
        composeTestRule.onNode(hasText("Stop server") and hasAnyAncestor(isDialog())).performClick()
        assertEquals(false, running)
    }

    @Test fun templatesAndSnapshots() {
        var created = false
        var selected = ""
        launchHome(snapshot = { created = true }, toggle = { selected = it })
        val list = composeTestRule.onAllNodes(hasScrollToIndexAction()).onFirst()
        list.performScrollToNode(hasText("1-Tap Deploy"))
        composeTestRule.onNodeWithText("1-Tap Deploy").performClick()
        assertEquals("example", selected)
        list.performScrollToNode(hasText("Create snapshot"))
        composeTestRule.onNodeWithText("Create snapshot").performClick()
        assertTrue(created)
    }
}
