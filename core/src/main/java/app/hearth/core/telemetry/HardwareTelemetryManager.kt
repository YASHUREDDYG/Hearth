package app.hearth.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class SystemTelemetry(
    val batteryLevel: Int = 100,
    val batteryScale: Int = 100,
    val temperatureCelsius: Float = 25.0f,
    val isCharging: Boolean = false,
    val pluggedType: Int = 0,
    val usableStorageBytes: Long = 16_000_000_000L,
    val totalStorageBytes: Long = 64_000_000_000L,
    val ramAvailableBytes: Long = 2_000_000_000L,
    val ramTotalBytes: Long = 4_000_000_000L,
    val deviceIp: String = "127.0.0.1",
    val uptimeMs: Long = 0L
)

@Singleton
class HardwareTelemetryManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _telemetry = MutableStateFlow(getLatestTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    init {
        scope.launch {
            while (true) {
                try {
                    _telemetry.value = getLatestTelemetry()
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
                delay(3000)
            }
        }
    }

    fun getLatestTelemetry(): SystemTelemetry {
        val batteryInfo = readBatteryInfo()
        val storageInfo = readStorageInfo()
        val ramInfo = readRamInfo()
        val deviceIp = discoverDeviceIp()
        val uptimeMs = readUptimeMs()

        return SystemTelemetry(
            batteryLevel = batteryInfo.level,
            batteryScale = batteryInfo.scale,
            temperatureCelsius = batteryInfo.temperatureCelsius,
            isCharging = batteryInfo.isCharging,
            pluggedType = batteryInfo.pluggedType,
            usableStorageBytes = storageInfo.usable,
            totalStorageBytes = storageInfo.total,
            ramAvailableBytes = ramInfo.available,
            ramTotalBytes = ramInfo.total,
            deviceIp = deviceIp,
            uptimeMs = uptimeMs
        )
    }

    private data class BatteryInfo(
        val level: Int,
        val scale: Int,
        val temperatureCelsius: Float,
        val isCharging: Boolean,
        val pluggedType: Int
    )

    private fun readBatteryInfo(): BatteryInfo {
        return try {
            val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus = try {
                context.registerReceiver(null, intentFilter)
            } catch (e: Throwable) {
                null
            }

            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
            val tempRaw = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 250
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val plugged = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0

            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            BatteryInfo(
                level = if (level >= 0) level else 100,
                scale = if (scale > 0) scale else 100,
                temperatureCelsius = tempRaw / 10.0f,
                isCharging = isCharging,
                pluggedType = plugged
            )
        } catch (e: Throwable) {
            BatteryInfo(100, 100, 25.0f, false, 0)
        }
    }

    private data class StorageInfo(val usable: Long, val total: Long)

    private fun readStorageInfo(): StorageInfo {
        val defaultUsable = 16_000_000_000L
        val defaultTotal = 64_000_000_000L
        return try {
            val dataDir = try {
                Environment.getDataDirectory()?.path
            } catch (e: Throwable) {
                null
            } ?: "/data"
            val statFs = try {
                StatFs(dataDir)
            } catch (e: Throwable) {
                null
            }
            val usable = statFs?.availableBytes ?: 0L
            val total = statFs?.totalBytes ?: 0L
            if (usable <= 0L || total <= 0L) {
                StorageInfo(defaultUsable, defaultTotal)
            } else {
                StorageInfo(usable, total)
            }
        } catch (e: Throwable) {
            StorageInfo(defaultUsable, defaultTotal)
        }
    }

    private data class RamInfo(val available: Long, val total: Long)

    private fun readRamInfo(): RamInfo {
        val defaultAvail = 2_000_000_000L
        val defaultTotal = 4_000_000_000L
        return try {
            val activityManager = try {
                context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            } catch (e: Throwable) {
                null
            }
            val memInfo = ActivityManager.MemoryInfo()
            if (activityManager != null) {
                try {
                    activityManager.getMemoryInfo(memInfo)
                    val avail = if (memInfo.availMem > 0L) memInfo.availMem else defaultAvail
                    val total = if (memInfo.totalMem > 0L) memInfo.totalMem else defaultTotal
                    RamInfo(avail, total)
                } catch (e: Throwable) {
                    val runtime = Runtime.getRuntime()
                    RamInfo(runtime.freeMemory().coerceAtLeast(defaultAvail), runtime.totalMemory().coerceAtLeast(defaultTotal))
                }
            } else {
                val runtime = Runtime.getRuntime()
                RamInfo(runtime.freeMemory().coerceAtLeast(defaultAvail), runtime.totalMemory().coerceAtLeast(defaultTotal))
            }
        } catch (e: Throwable) {
            RamInfo(defaultAvail, defaultTotal)
        }
    }

    private fun readUptimeMs(): Long {
        return try {
            SystemClock.elapsedRealtime()
        } catch (e: Throwable) {
            System.currentTimeMillis()
        }
    }

    fun getDeviceIpAddress(): String {
        return discoverDeviceIp()
    }

    private fun discoverDeviceIp(): String {
        val disconnectedMsg = "Wi-Fi Disconnected - Connect to Wi-Fi or turn on Hotspot to share server"
        try {
            val interfaces = try {
                NetworkInterface.getNetworkInterfaces()
            } catch (e: Throwable) {
                null
            }

            if (interfaces != null) {
                var bestWlanIp: String? = null
                var bestApIp: String? = null
                var bestEthIp: String? = null
                var bestRndisIp: String? = null
                var bestOtherIp: String? = null

                while (interfaces.hasMoreElements()) {
                    val ni = try {
                        interfaces.nextElement()
                    } catch (e: Throwable) {
                        null
                    } ?: continue

                    val name = ni.name.lowercase(Locale.US)
                    val isUp = try { ni.isUp } catch (e: Throwable) { false }
                    val isLoopback = try { ni.isLoopback } catch (e: Throwable) { true }
                    if (!isUp || isLoopback) continue

                    if (isIgnoredInterface(name)) continue

                    val addrs = try { ni.inetAddresses } catch (e: Throwable) { null } ?: continue
                    while (addrs.hasMoreElements()) {
                        val addr = try { addrs.nextElement() } catch (e: Throwable) { null } ?: continue
                        if (!addr.isLoopbackAddress && addr is Inet4Address) {
                            val hostAddress = try { addr.hostAddress } catch (e: Throwable) { null }
                            if (!hostAddress.isNullOrEmpty() && isValidPrivateIp(hostAddress)) {
                                when {
                                    (name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("softap") || name.startsWith("tether")) && bestApIp == null -> bestApIp = hostAddress
                                    name.startsWith("wlan") && bestWlanIp == null -> bestWlanIp = hostAddress
                                    name.startsWith("eth") && bestEthIp == null -> bestEthIp = hostAddress
                                    (name.startsWith("rndis") || name.startsWith("usb")) && bestRndisIp == null -> bestRndisIp = hostAddress
                                    bestOtherIp == null -> bestOtherIp = hostAddress
                                }
                            }
                        }
                    }
                }

                val prioritizedIp = bestWlanIp ?: bestApIp ?: bestEthIp ?: bestRndisIp ?: bestOtherIp
                if (prioritizedIp != null) {
                    return prioritizedIp
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        // Secondary fallback querying WifiManager
        val wifiIp = getWifiManagerIp()
        if (wifiIp != null) {
            return wifiIp
        }

        return disconnectedMsg
    }

    private fun isIgnoredInterface(name: String): Boolean {
        val lower = name.lowercase(Locale.US)
        return lower.contains("p2p") ||
                lower.contains("direct") ||
                lower.contains("rmnet") ||
                lower.contains("ccmni") ||
                lower.contains("pdp") ||
                lower.contains("wwan") ||
                lower.contains("dummy") ||
                lower.contains("tun") ||
                lower.contains("tap") ||
                lower.contains("v4-") ||
                lower.contains("clat") ||
                lower.startsWith("lo")
    }

    private fun isValidPrivateIp(ip: String): Boolean {
        if (ip == "127.0.0.1" || ip.startsWith("127.")) return false
        if (ip.startsWith("192.168.49.")) return false

        if (ip.startsWith("10.")) return true
        if (ip.startsWith("192.168.")) return true

        val parts = ip.split(".")
        if (parts.size == 4) {
            if (parts[0] == "172") {
                val second = parts[1].toIntOrNull()
                if (second != null && second in 16..31) {
                    return true
                }
            }
        }

        return false
    }

    private fun getWifiManagerIp(): String? {
        return try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                ?: return null

            @Suppress("DEPRECATION")
            val ipInt = wifiManager.connectionInfo?.ipAddress ?: wifiManager.dhcpInfo?.ipAddress ?: 0
            if (ipInt == 0) return null

            val ip = String.format(
                Locale.US,
                "%d.%d.%d.%d",
                ipInt and 0xff,
                ipInt shr 8 and 0xff,
                ipInt shr 16 and 0xff,
                ipInt shr 24 and 0xff
            )

            if (isValidPrivateIp(ip)) ip else null
        } catch (e: Throwable) {
            null
        }
    }
}
