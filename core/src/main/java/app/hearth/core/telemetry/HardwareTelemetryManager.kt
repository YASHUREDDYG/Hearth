package app.hearth.core.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import javax.inject.Inject
import javax.inject.Singleton

data class SystemTelemetry(
    val batteryLevel: Int = 100,
    val batteryScale: Int = 100,
    val temperatureCelsius: Float = 25.0f,
    val isCharging: Boolean = false,
    val pluggedType: Int = 0,
    val usableStorageBytes: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val ramAvailableBytes: Long = 0L,
    val ramTotalBytes: Long = 0L,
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
                _telemetry.value = getLatestTelemetry()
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
            val batteryStatus = context.registerReceiver(null, intentFilter)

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
        } catch (e: Exception) {
            BatteryInfo(100, 100, 25.0f, false, 0)
        }
    }

    private data class StorageInfo(val usable: Long, val total: Long)

    private fun readStorageInfo(): StorageInfo {
        return try {
            val statFs = StatFs(Environment.getDataDirectory().path)
            StorageInfo(
                usable = statFs.availableBytes,
                total = statFs.totalBytes
            )
        } catch (e: Exception) {
            StorageInfo(0L, 0L)
        }
    }

    private data class RamInfo(val available: Long, val total: Long)

    private fun readRamInfo(): RamInfo {
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            if (activityManager != null) {
                activityManager.getMemoryInfo(memInfo)
                RamInfo(memInfo.availMem, memInfo.totalMem)
            } else {
                val runtime = Runtime.getRuntime()
                RamInfo(runtime.freeMemory(), runtime.totalMemory())
            }
        } catch (e: Exception) {
            RamInfo(0L, 0L)
        }
    }

    private fun readUptimeMs(): Long {
        return try {
            SystemClock.elapsedRealtime()
        } catch (e: Throwable) {
            System.currentTimeMillis()
        }
    }

    private fun discoverDeviceIp(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
            for (ni in interfaces.iterator()) {
                if (!ni.isUp || ni.isLoopback) continue
                for (addr in ni.inetAddresses.iterator()) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val hostAddress = addr.hostAddress
                        if (!hostAddress.isNullOrEmpty() && hostAddress != "127.0.0.1") {
                            return hostAddress
                        }
                    }
                }
            }
            "127.0.0.1"
        } catch (e: Exception) {
            "127.0.0.1"
        }
    }
}
