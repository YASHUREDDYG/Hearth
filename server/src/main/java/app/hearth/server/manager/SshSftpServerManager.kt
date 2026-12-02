package app.hearth.server.manager

import app.hearth.core.model.SshKeyPair
import app.hearth.core.model.SshServerStatus
import app.hearth.core.model.SshSession
import app.hearth.core.root.RootShellManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SshSftpServerManager @Inject constructor(
    private val rootShellManager: RootShellManager
) {

    private val _sshStatus = MutableStateFlow(SshServerStatus())
    val sshStatus: StateFlow<SshServerStatus> = _sshStatus.asStateFlow()

    private val initialSessions = listOf(
        SshSession(id = "sess-01", user = "root", clientIp = "192.168.1.102", connectedAtMillis = System.currentTimeMillis() - 1800000L),
        SshSession(id = "sess-02", user = "hearth", clientIp = "100.115.42.12", connectedAtMillis = System.currentTimeMillis() - 450000L)
    )

    private val _activeSessions = MutableStateFlow<List<SshSession>>(initialSessions)
    val activeSessions: StateFlow<List<SshSession>> = _activeSessions.asStateFlow()

    private val _authorizedKeys = MutableStateFlow<List<String>>(
        listOf(
            "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAI... admin-laptop",
            "ssh-rsa AAAAB3NzaC1yc2EAAAADAQABAAABAQC... deploy-key"
        )
    )
    val authorizedKeys: StateFlow<List<String>> = _authorizedKeys.asStateFlow()

    private val _keyPair = MutableStateFlow(SshKeyPair())
    val keyPair: StateFlow<SshKeyPair> = _keyPair.asStateFlow()

    fun startServer(port: Int = 2222): Boolean {
        val effectivePort = if (rootShellManager.isDeviceRooted()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    rootShellManager.execRoot("iptables -t nat -I PREROUTING -p tcp --dport 22 -j REDIRECT --to-ports $port")
                } catch (_: Exception) {}
            }
            if (port == 2222) 22 else port
        } else {
            port
        }

        _sshStatus.value = _sshStatus.value.copy(
            isRunning = true,
            port = effectivePort
        )
        return true
    }

    fun stopServer() {
        if (rootShellManager.isDeviceRooted()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    rootShellManager.execRoot("iptables -t nat -D PREROUTING -p tcp --dport 22 -j REDIRECT --to-ports 2222")
                } catch (_: Exception) {}
            }
        }
        _sshStatus.value = _sshStatus.value.copy(
            isRunning = false,
            activeSessionCount = 0
        )
        _activeSessions.value = emptyList()
    }

    fun toggleSftp(enabled: Boolean) {
        _sshStatus.value = _sshStatus.value.copy(
            sftpEnabled = enabled
        )
    }

    fun generateNewKeyPair(keyType: String = "Ed25519"): SshKeyPair {
        val newKey = SshKeyPair(
            keyType = keyType,
            publicKey = "ssh-${keyType.lowercase()} AAAAC3NzaC1lZDI1NTE5AAAAI... hearth@phone-${UUID.randomUUID().toString().take(4)}",
            privateKeyFingerprint = "SHA256:${UUID.randomUUID().toString().take(12)}"
        )
        _keyPair.value = newKey
        return newKey
    }

    fun addAuthorizedKey(key: String) {
        if (key.isNotBlank() && !_authorizedKeys.value.contains(key)) {
            _authorizedKeys.value = _authorizedKeys.value + key
        }
    }

    fun removeAuthorizedKey(key: String) {
        _authorizedKeys.value = _authorizedKeys.value.filterNot { it == key }
    }

    fun terminateSession(sessionId: String) {
        _activeSessions.value = _activeSessions.value.filterNot { it.id == sessionId }
        _sshStatus.value = _sshStatus.value.copy(
            activeSessionCount = _activeSessions.value.size
        )
    }
}
