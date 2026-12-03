package app.hearth.server.manager

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * mDNS / ZeroConf Local Network Service Discovery Engine.
 *
 * Advertises `_hearth._tcp` service as `hearth-server` on port 8080 via Android's [NsdManager].
 * Enables nearby laptops, PCs, and mobile devices on local network to discover and connect
 * seamlessly via `http://hearth-server.local:8080` without typing IP numbers!
 */
@Singleton
class HearthMdnsDiscovery @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null

    @Volatile
    var isRegistered: Boolean = false
        private set

    val serviceName = "hearth-server"
    val serviceType = "_hearth._tcp"

    fun registerService(port: Int = 8080) {
        if (isRegistered) return
        try {
            nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            val serviceInfo = NsdServiceInfo().apply {
                this.serviceName = "hearth-server"
                this.serviceType = "_hearth._tcp"
                this.port = port
            }

            registrationListener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(registeredServiceInfo: NsdServiceInfo) {
                    isRegistered = true
                    Log.d("HearthMdnsDiscovery", "mDNS service registered successfully: ${registeredServiceInfo.serviceName}")
                }

                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    isRegistered = false
                    Log.e("HearthMdnsDiscovery", "mDNS service registration failed with errorCode: $errorCode")
                }

                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                    isRegistered = false
                    Log.d("HearthMdnsDiscovery", "mDNS service unregistered")
                }

                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    Log.e("HearthMdnsDiscovery", "mDNS service unregistration failed with errorCode: $errorCode")
                }
            }

            nsdManager?.registerService(
                serviceInfo,
                NsdManager.PROTOCOL_DNS_SD,
                registrationListener
            )
        } catch (e: Exception) {
            Log.e("HearthMdnsDiscovery", "Failed to register mDNS service", e)
        }
    }

    fun unregisterService() {
        if (!isRegistered && registrationListener == null) return
        try {
            registrationListener?.let { listener ->
                nsdManager?.unregisterService(listener)
            }
        } catch (e: Exception) {
            Log.e("HearthMdnsDiscovery", "Failed to unregister mDNS service", e)
        } finally {
            registrationListener = null
            isRegistered = false
        }
    }
}
