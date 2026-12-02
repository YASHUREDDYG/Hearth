package app.hearth.server.manager

import app.hearth.core.model.SshKeyPair
import app.hearth.core.model.SshServerStatus
import app.hearth.core.model.SshSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SshSftpServerManager @Inject constructor() {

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
        _sshStatus.value = _sshStatus.value.copy(
            isRunning = true,
            port = port
        )
        return true
    }

    fun stopServer() {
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
