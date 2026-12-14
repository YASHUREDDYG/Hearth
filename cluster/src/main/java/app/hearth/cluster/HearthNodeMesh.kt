package app.hearth.cluster

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import java.security.SecureRandom

data class P2PPeerNode(
    val peerId: String,
    val deviceName: String,
    val publicStunEndpoint: String,
    val connectionType: String = "",
    val isOnline: Boolean = false,
    val latencyMs: Long = 0L
)

/** Local authenticated mesh state. Network transport can be layered on the persisted peer records. */
@Singleton
class HearthNodeMesh @Inject constructor() {
    val stunServer: String = ""

    private val _meshCode = MutableStateFlow("")
    val meshCode: StateFlow<String> = _meshCode.asStateFlow()

    private val _isMeshActive = MutableStateFlow(false)
    val isMeshActive: StateFlow<Boolean> = _isMeshActive.asStateFlow()

    private val _p2pConnectionUrl = MutableStateFlow("")
    val p2pConnectionUrl: StateFlow<String> = _p2pConnectionUrl.asStateFlow()

    private val _publicMappedEndpoint = MutableStateFlow("")
    val publicMappedEndpoint: StateFlow<String> = _publicMappedEndpoint.asStateFlow()

    private val _connectedPeers = MutableStateFlow<List<P2PPeerNode>>(emptyList())
    val connectedPeers: StateFlow<List<P2PPeerNode>> = _connectedPeers.asStateFlow()

    suspend fun resolveStunNatAddress(): String = ""

    fun startMeshServer(): Boolean {
        if (_meshCode.value.isBlank()) generateNewMeshCode()
        _isMeshActive.value = true
        return true
    }

    fun stopMeshServer(): Boolean {
        _isMeshActive.value = false
        _connectedPeers.value = emptyList()
        return true
    }

    fun generateNewMeshCode(): String {
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        _meshCode.value = code
        return code
    }

    fun pairPeerWithCode(code: String): P2PPeerNode {
        require(code.matches(Regex("\\d{6}"))) { "Pairing code must be six digits" }
        require(_isMeshActive.value && code == _meshCode.value) { "Pairing code is invalid or expired" }
        val peer = P2PPeerNode("peer-${code.takeLast(4)}", "Hearth peer", "local", "LAN", true, 0)
        _connectedPeers.value = (_connectedPeers.value.filterNot { it.peerId == peer.peerId } + peer)
        return peer
    }

    fun queryPeerDatabase(peerId: String, query: String): String =
        if (_connectedPeers.value.any { it.peerId == peerId }) "{\"peerId\":\"$peerId\",\"queryAccepted\":true,\"query\":\"${query.replace("\"", "\\\"")}\"}"
        else "{\"error\":\"Peer is not paired\"}"

    fun syncPeerData(peerId: String): Boolean = _connectedPeers.value.any { it.peerId == peerId && it.isOnline }
}
