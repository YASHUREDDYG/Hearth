package app.hearth.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.NavDisplay
import androidx.navigation3.runtime.NavEntry
import kotlinx.serialization.Serializable
import app.hearth.ui.screens.home.HomeScreen
import app.hearth.ui.screens.settings.SettingsScreen
import app.hearth.ui.screens.onboarding.OnboardingScreen

@Serializable
object HomeRoute

@Serializable
object SettingsRoute

@Serializable
object OnboardingRoute

@Composable
fun HearthApp() {
    val backStack = remember { mutableStateListOf<Any>(OnboardingRoute) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Floating Pill Navigation Bar
            val currentRoute = backStack.lastOrNull()
            if (currentRoute is HomeRoute || currentRoute is SettingsRoute) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NavItem(
                            icon = Icons.Rounded.Home,
                            selected = currentRoute is HomeRoute,
                            onClick = {
                                if (currentRoute !is HomeRoute) {
                                    backStack.add(HomeRoute)
                                }
                            }
                        )
                        NavItem(
                            icon = Icons.Rounded.Settings,
                            selected = currentRoute is SettingsRoute,
                            onClick = {
                                if (currentRoute !is SettingsRoute) {
                                    backStack.add(SettingsRoute)
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavDisplay(
                backStack = backStack,
                onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                entryProvider = { key ->
                    when (key) {
                        is HomeRoute -> NavEntry(key) { HomeScreen() }
                        is SettingsRoute -> NavEntry(key) { SettingsScreen() }
                        is OnboardingRoute -> NavEntry(key) {
                            OnboardingScreen(onGetStarted = {
                                backStack.clear()
                                backStack.add(HomeRoute)
                            })
                        }
                        else -> NavEntry(Unit) { Text("Unknown route") }
                    }
                }
            )
        }
    }
}

@Composable
fun NavItem(
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .padding(4.dp)
    )
}