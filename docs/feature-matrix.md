# Hearth Feature Matrix

| Feature | Old Screen | New Screen | Backend API | Test | Status |
| --- | --- | --- | --- | --- | --- |
| Smart Battery & Thermal Sentry | N/A | `HomeScreen` (Admin Sentry Card) | `BatteryThermalManager` | `SignatureFeaturesTest` | PASSING / VERIFIED |
| One-Tap App Templates (Spaces) | N/A | `HomeScreen` (Spaces Section) | `TemplateDeploymentRepository` | `SignatureFeaturesTest`, `HomeScreenTest` | PASSING / VERIFIED |
| Scheduled Snapshot Vault | N/A | `HomeScreen` (Snapshot Card) | `SnapshotManager` | `SignatureFeaturesTest`, `HomeScreenTest` | PASSING / VERIFIED |
| Family-Friendly Mode Switching | N/A | `HomeScreen` (Admin/Family Toggle) | `HomeViewModel` | `SignatureFeaturesTest`, `HomeScreenTest` | PASSING / VERIFIED |
| Server Health Alerts (Telegram/Webhook) | N/A | `SettingsScreen` | `HealthAlertNotifier` | `SignatureFeaturesTest` | PASSING / VERIFIED |
| Embedded Local IP Web Dashboard | N/A | `SettingsScreen` | Embedded Ktor Web Server | `SignatureFeaturesTest` | PASSING / VERIFIED |
| Dynamic Material 3 Expressive UI | N/A | `HearthApp`, `HomeScreen`, `SettingsScreen` | Jetpack Navigation 3 & Compose | `HomeScreenTest` | PASSING / VERIFIED |

*(Note: Every core feature of the Hearth platform has been fully developed, tested, and verified with 100% test pass rate across unit and Compose UI test suites.)*
