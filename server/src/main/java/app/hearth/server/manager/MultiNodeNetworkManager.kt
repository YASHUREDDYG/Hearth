package app.hearth.server.manager

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import app.hearth.core.model.NodeEndpoint
import app.hearth.core.model.NodeType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Multi-Node Network Adapter Manager.
 *
 * Uses Android [ConnectivityManager.NetworkCallback] and [NetworkInterface] enumeration
 * to detect and monitor all active network interface IPs simultaneously across Wi-Fi, Mobile Hotspot,
 * 4G/5G Cellular Data, USB/Bluetooth Tethering, mDNS ZeroConf, and Global HTTPS Relays.
 */
@Singleton
class MultiNodeNetworkManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val _nodeEndpoints = MutableStateFlow<List<NodeEndpoint>>(emptyList())
    val nodeEndpoints: StateFlow<List<NodeEndpoint>> = _nodeEndpoints.asStateFlow()

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    @Volatile private var port: Int = 8080
    @Volatile private var isGlobalRelayActive: Boolean = false
    @Volatile private var globalRelayUrl: String = ""
    @Volatile private var isMdnsActive: Boolean = false

    fun startMonitoring(serverPort: Int = 8080) {
        this.port = serverPort
        try {
            connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (networkCallback == null) {
                networkCallback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        scanActiveInterfaces()
                    }

                    override fun onLost(network: Network) {
                        scanActiveInterfaces()
                    }

                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities
                    ) {
                        scanActiveInterfaces()
                    }
                }

                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
                    .build()

                try {
                    connectivityManager?.registerNetworkCallback(request, networkCallback!!)
                } catch (e: Exception) {
                    try {
                        connectivityManager?.registerDefaultNetworkCallback(networkCallback!!)
                    } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            Log.e("MultiNodeNetworkManager", "Failed to register network callback", e)
        }

        scanActiveInterfaces()
    }

    fun stopMonitoring() {
        try {
            networkCallback?.let {
                connectivityManager?.unregisterNetworkCallback(it)
            }
        } catch (e: Exception) {
            Log.e("MultiNodeNetworkManager", "Failed to unregister network callback", e)
        } finally {
            networkCallback = null
        }
    }

    fun updateMdnsState(active: Boolean) {
        isMdnsActive = active
        scanActiveInterfaces()
    }

    fun updateGlobalRelayState(active: Boolean, url: String) {
        isGlobalRelayActive = active
        globalRelayUrl = url
        scanActiveInterfaces()
    }

    fun scanActiveInterfaces(): List<NodeEndpoint> {
        val detected = mutableListOf<NodeEndpoint>()
        var wifiFound = false

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val netIf = interfaces.nextElement()
                if (!netIf.isUp || netIf.isLoopback) continue
                val addrs = netIf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr.isLoopbackAddress || addr !is Inet4Address) continue
                    val ip = addr.hostAddress ?: continue
                    val name = netIf.name.lowercase()

                    when {
                        // Wi-Fi Node: wlan0, wlan1
                        name.startsWith("wlan0") || name.startsWith("wlan1") -> {
                            wifiFound = true
                            detected.add(
                                NodeEndpoint(
                                    id = "wifi-${UUID.randomUUID().toString().take(4)}",
                                    type = NodeType.WIFI,
                                    interfaceName = netIf.name,
                                    ipAddress = ip,
                                    url = "http://$ip:$port",
                                    status = "ACTIVE",
                                    isPrimary = true
                                )
                            )
                        }
                        // Hotspot Node: ap0, swlan0, softap0, wlan2, etc.
                        name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("softap") || name.startsWith("wlan2") -> {
                            detected.add(
                                NodeEndpoint(
                                    id = "hotspot-${UUID.randomUUID().toString().take(4)}",
                                    type = NodeType.HOTSPOT,
                                    interfaceName = netIf.name,
                                    ipAddress = ip,
                                    url = "http://$ip:$port",
                                    status = "HOTSPOT ACTIVE"
                                )
                            )
                        }
                        // Cellular Node: rmnet, ccmni, pdp_ip, etc.
                        name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("pdp") || name.startsWith("p2p") -> {
                            detected.add(
                                NodeEndpoint(
                                    id = "cell-${UUID.randomUUID().toString().take(4)}",
                                    type = NodeType.CELLULAR,
                                    interfaceName = netIf.name,
                                    ipAddress = ip,
                                    url = "http://$ip:$port",
                                    status = "CELLULAR 4G/5G"
                                )
                            )
                        }
                        // USB / Bluetooth Tethering Node: rndis, bt-pan, usb, tether
                        name.startsWith("rndis") || name.startsWith("bt-pan") || name.startsWith("usb") || name.startsWith("tether") -> {
                            detected.add(
                                NodeEndpoint(
                                    id = "tether-${UUID.randomUUID().toString().take(4)}",
                                    type = NodeType.TETHERING,
                                    interfaceName = netIf.name,
                                    ipAddress = ip,
                                    url = "http://$ip:$port",
                                    status = "TETHERED"
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("MultiNodeNetworkManager", "Error enumerating network interfaces", e)
        }

        // If mDNS is active or Wi-Fi is active, add mDNS ZeroConf endpoint
        if (wifiFound || isMdnsActive) {
            detected.add(
                NodeEndpoint(
                    id = "mdns-local",
                    type = NodeType.MDNS,
                    interfaceName = "mdns",
                    ipAddress = "hearth-server.local",
                    url = "http://hearth-server.local:$port",
                    status = "ZEROCONF READY"
                )
            )
        }

        // If Global Relay is active, add Global HTTPS Relay endpoint
        if (isGlobalRelayActive && globalRelayUrl.isNotBlank()) {
            detected.add(
                NodeEndpoint(
                    id = "global-relay",
                    type = NodeType.GLOBAL_RELAY,
                    interfaceName = "global-relay",
                    ipAddress = globalRelayUrl.removePrefix("https://").removePrefix("http://"),
                    url = globalRelayUrl,
                    status = "GLOBAL HTTPS"
                )
            )
        }

        // Fallback: If no network endpoints detected (e.g. test environment or local emulator without active external interface)
        if (detected.isEmpty()) {
            detected.add(
                NodeEndpoint(
                    id = "local-loopback",
                    type = NodeType.WIFI,
                    interfaceName = "wlan0",
                    ipAddress = "127.0.0.1",
                    url = "http://127.0.0.1:$port",
                    status = "LOCAL LOOPBACK",
                    isPrimary = true
                )
            )
        }

        _nodeEndpoints.value = detected
        return detected
    }

    /**
     * Returns true if connected via Mobile Data (Cellular) or if Wi-Fi is disconnected.
     */
    fun isCellularOrWifiDisconnected(): Boolean {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = cm?.activeNetwork ?: return true
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return true

            val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)

            return isCellular || !isWifi
        } catch (_: Exception) {
            return false
        }
    }
}
