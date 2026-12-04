package app.hearth.server.manager

import app.hearth.core.model.SshKeyPair
import app.hearth.core.model.SshServerStatus
import app.hearth.core.model.SshSession
import app.hearth.core.root.RootShellManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** SSH/SFTP is not reported as running until an SSH daemon is bundled and started. */
@Singleton
class SshSftpServerManager @Inject constructor(
    private val rootShellManager: RootShellManager
) {
    private val _sshStatus = MutableStateFlow(SshServerStatus())
    val sshStatus: StateFlow<SshServerStatus> = _sshStatus.asStateFlow()

    private val _activeSessions = MutableStateFlow<List<SshSession>>(emptyList())
    val activeSessions: StateFlow<List<SshSession>> = _activeSessions.asStateFlow()

    private val _authorizedKeys = MutableStateFlow<List<String>>(emptyList())
    val authorizedKeys: StateFlow<List<String>> = _authorizedKeys.asStateFlow()

    private val _keyPair = MutableStateFlow(SshKeyPair())
    val keyPair: StateFlow<SshKeyPair> = _keyPair.asStateFlow()

    fun startServer(port: Int = 2222): Boolean {
        _sshStatus.value = _sshStatus.value.copy(isRunning = false, activeSessionCount = 0)
        return false
    }

    fun stopServer() {
        _sshStatus.value = _sshStatus.value.copy(isRunning = false, activeSessionCount = 0)
        _activeSessions.value = emptyList()
    }

    fun toggleSftp(enabled: Boolean) {
        _sshStatus.value = _sshStatus.value.copy(sftpEnabled = false)
    }

    fun generateNewKeyPair(keyType: String = "Ed25519"): SshKeyPair {
        val unavailable = SshKeyPair(keyType = keyType)
        _keyPair.value = unavailable
        return unavailable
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
        _sshStatus.value = _sshStatus.value.copy(activeSessionCount = _activeSessions.value.size)
    }
}
