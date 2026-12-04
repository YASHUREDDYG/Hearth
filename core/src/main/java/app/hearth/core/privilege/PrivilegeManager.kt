package app.hearth.core.privilege

import android.accessibilityservice.AccessibilityService
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import app.hearth.core.root.RootShellManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class PrivilegeCapability(
    val id: String,
    val label: String,
    val available: Boolean,
    val detail: String
)

@Singleton
class PrivilegeManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val rootShellManager: RootShellManager
) {
    private val _capabilities = MutableStateFlow<List<PrivilegeCapability>>(emptyList())
    val capabilities: StateFlow<List<PrivilegeCapability>> = _capabilities.asStateFlow()

    init { refresh() }

    fun refresh() {
        val pm = runCatching { context.packageManager }.getOrNull()
        val shizukuInstalled = runCatching { pm?.getPackageInfo("moe.shizuku.privileged.api", 0) }.getOrNull() != null
        val accessibilityEnabled = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.contains(context.packageName, ignoreCase = true) == true
        }.getOrDefault(false)
        val deviceOwner = runCatching {
            context.getSystemService(DevicePolicyManager::class.java)?.isDeviceOwnerApp(context.packageName) == true
        }.getOrDefault(false)
        val standard = listOf(
            android.Manifest.permission.INTERNET,
            android.Manifest.permission.ACCESS_NETWORK_STATE,
            android.Manifest.permission.ACCESS_WIFI_STATE
        ).all { pm?.checkPermission(it, context.packageName) == PackageManager.PERMISSION_GRANTED }
        _capabilities.value = listOf(
            PrivilegeCapability("root", "Root / SU", rootShellManager.isRootAccessGranted.value, if (rootShellManager.isRootAccessGranted.value) "Authorized" else "Not authorized"),
            PrivilegeCapability("shizuku", "Shizuku", shizukuInstalled, if (shizukuInstalled) "Installed; authorization is checked when requested" else "Not installed"),
            PrivilegeCapability("adb", "ADB / wireless debugging", false, "Android does not expose ADB authorization to ordinary apps"),
            PrivilegeCapability("accessibility", "Accessibility service", accessibilityEnabled, if (accessibilityEnabled) "Enabled" else "Disabled"),
            PrivilegeCapability("device_owner", "Device Owner", deviceOwner, if (deviceOwner) "Active" else "Not active"),
            PrivilegeCapability("standard", "Standard network permissions", standard, if (standard) "Available" else "Missing")
        )
    }

    fun summary(): String = capabilities.value.joinToString("; ") { "${it.label}: ${if (it.available) "available" else "unavailable"} (${it.detail})" }
}
