package app.hearth.server.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.HearthMdnsDiscovery
import app.hearth.server.manager.MultiNodeNetworkManager
import app.hearth.server.manager.TunnelManager
import app.hearth.server.state.HearthServerState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HearthServerService : Service() {

    @Inject
    lateinit var httpServer: HearthHttpServer

    @Inject
    lateinit var telemetryManager: HardwareTelemetryManager

    @Inject
    lateinit var multiNodeNetworkManager: MultiNodeNetworkManager

    @Inject
    lateinit var mdnsDiscovery: HearthMdnsDiscovery

    @Inject
    lateinit var tunnelManager: TunnelManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    companion object {
        const val CHANNEL_ID = "hearth_server_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "app.hearth.server.ACTION_START"
        const val ACTION_STOP = "app.hearth.server.ACTION_STOP"

        fun startService(context: Context) {
            try {
                val intent = Intent(context, HearthServerService::class.java).apply {
                    action = ACTION_START
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }

        fun stopService(context: Context) {
            try {
                val intent = Intent(context, HearthServerService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START

        if (action == ACTION_STOP) {
            serviceScope.launch(Dispatchers.IO) {
                stopServerStateAndBroadcast()
            }
            releaseLocks()
            try {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
            stopSelf()
            return START_NOT_STICKY
        }

        acquireLocks()
        startServerAndForeground()
        return START_STICKY
    }

    private fun acquireLocks() {
        try {
            if (wakeLock == null || wakeLock?.isHeld == false) {
                val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "Hearth::ServerWakeLock"
                )?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
                android.util.Log.d("HearthServerService", "Acquired PowerManager PARTIAL_WAKE_LOCK")
            }
        } catch (e: Throwable) {
            android.util.Log.e("HearthServerService", "Failed to acquire PARTIAL_WAKE_LOCK", e)
        }

        try {
            if (wifiLock == null || wifiLock?.isHeld == false) {
                val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                wifiLock = wifiManager?.createWifiLock(
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF,
                    "Hearth::ServerWifiLock"
                )?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
                android.util.Log.d("HearthServerService", "Acquired WifiManager WIFI_MODE_FULL_HIGH_PERF wifiLock")
            }
        } catch (e: Throwable) {
            android.util.Log.e("HearthServerService", "Failed to acquire WifiLock", e)
        }
    }

    private fun releaseLocks() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
                android.util.Log.d("HearthServerService", "Released PowerManager PARTIAL_WAKE_LOCK")
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        } finally {
            wakeLock = null
        }

        try {
            if (wifiLock?.isHeld == true) {
                wifiLock?.release()
                android.util.Log.d("HearthServerService", "Released WifiManager WifiLock")
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        } finally {
            wifiLock = null
        }
    }

    private fun startServerAndForeground() {
        // Build and display notification foreground safely
        val notification = createNotification()
        safeStartForeground(notification)

        // Initialize and start HTTP server strictly on Dispatchers.IO background scope
        serviceScope.launch(Dispatchers.IO) {
            val success = try {
                httpServer.start()
            } catch (e: Throwable) {
                e.printStackTrace()
                false
            }

            val boundPort = httpServer.port
            val ip = try { telemetryManager.getLatestTelemetry().deviceIp } catch (_: Throwable) { "127.0.0.1" }
            val pin = httpServer.sessionPin
            val activeUrl = if (success && !ip.contains("Disconnected") && ip.isNotBlank()) "http://$ip:$boundPort" else if (success) "http://127.0.0.1:$boundPort" else ""

            HearthServerState.updateState(
                isRunning = success,
                port = boundPort,
                deviceIp = ip,
                activePin = pin,
                activeUrl = activeUrl
            )

            try {
                val broadcastIntent = Intent(HearthServerState.ACTION_STATE_CHANGED).apply {
                    putExtra("isRunning", success)
                    putExtra("activeUrl", activeUrl)
                    putExtra("activePin", pin)
                    putExtra("port", boundPort)
                    putExtra("deviceIp", ip)
                }
                sendBroadcast(broadcastIntent)
            } catch (e: Throwable) {
                e.printStackTrace()
            }

            // Register mDNS ZeroConf Service & MultiNode Monitoring with actual bound port
            try {
                mdnsDiscovery.registerService(boundPort)
                multiNodeNetworkManager.updateMdnsState(true)
                multiNodeNetworkManager.startMonitoring(boundPort)
            } catch (e: Throwable) {
                e.printStackTrace()
            }

            // Automatic Mobile Data / Global Relay Activation when Wi-Fi is disconnected or on Mobile Data (4G/5G)
            try {
                if (multiNodeNetworkManager.isCellularOrWifiDisconnected() && !tunnelManager.tunnelStatus.value.isActive) {
                    val url = tunnelManager.startGlobalTunnel()
                    multiNodeNetworkManager.updateGlobalRelayState(true, url)
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }

        // Observe global tunnel status and update multiNodeNetworkManager state
        serviceScope.launch {
            try {
                tunnelManager.tunnelStatus.collectLatest { status ->
                    multiNodeNetworkManager.updateGlobalRelayState(status.isActive, status.publicUrl)
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }

        // Collect telemetry and update notification safely
        serviceScope.launch {
            try {
                telemetryManager.telemetry.collectLatest { _ ->
                    try {
                        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                        notificationManager?.notify(NOTIFICATION_ID, createNotification())
                    } catch (e: Throwable) {
                        e.printStackTrace()
                    }
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    private fun safeStartForeground(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } catch (e: Throwable) {
                    try {
                        startForeground(NOTIFICATION_ID, notification)
                    } catch (e2: Throwable) {
                        e2.printStackTrace()
                    }
                }
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    private fun createNotification(): Notification {
        return try {
            val telemetry = telemetryManager.getLatestTelemetry()
            val tempStr = "%.1f°C".format(telemetry.temperatureCelsius)
            val pinStr = httpServer.sessionPin

            val contentText = if (telemetry.deviceIp.contains("Disconnected")) {
                "${telemetry.deviceIp} | PIN: $pinStr"
            } else {
                "IP: http://${telemetry.deviceIp}:${httpServer.port} | Temp: $tempStr | PIN: $pinStr"
            }

            val stopIntent = Intent(this, HearthServerService::class.java).apply {
                action = ACTION_STOP
            }
            val stopPendingIntent = PendingIntent.getService(
                this,
                0,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            val launchPendingIntent = if (launchIntent != null) {
                PendingIntent.getActivity(
                    this,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else null

            val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Hearth Server Active")
                .setContentText(contentText)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Server", stopPendingIntent)

            if (launchPendingIntent != null) {
                builder.setContentIntent(launchPendingIntent)
            }

            builder.build()
        } catch (e: Throwable) {
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Hearth Server Active")
                .setContentText("Server running")
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setOngoing(true)
                .build()
        }
    }

    private fun createNotificationChannel() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Hearth Server Service",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing foreground service for Hearth HTTP Embedded Server"
                }
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                notificationManager?.createNotificationChannel(channel)
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    private fun stopServerStateAndBroadcast() {
        try {
            mdnsDiscovery.unregisterService()
            multiNodeNetworkManager.updateMdnsState(false)
            multiNodeNetworkManager.stopMonitoring()
            tunnelManager.stopGlobalTunnel()
            httpServer.stop()
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        val ip = try { telemetryManager.getLatestTelemetry().deviceIp } catch (_: Throwable) { "127.0.0.1" }
        HearthServerState.updateState(
            isRunning = false,
            port = httpServer.port,
            deviceIp = ip,
            activePin = httpServer.sessionPin,
            activeUrl = ""
        )

        try {
            val broadcastIntent = Intent(HearthServerState.ACTION_STATE_CHANGED).apply {
                putExtra("isRunning", false)
                putExtra("activeUrl", "")
                putExtra("activePin", httpServer.sessionPin)
                putExtra("port", httpServer.port)
                putExtra("deviceIp", ip)
            }
            sendBroadcast(broadcastIntent)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        stopServerStateAndBroadcast()
        releaseLocks()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
