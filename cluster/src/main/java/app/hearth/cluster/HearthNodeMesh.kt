package app.hearth.cluster

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class P2PPeerNode(
    val peerId: String,
    val deviceName: String,
    val publicStunEndpoint: String,
    val connectionType: String = "",
    val isOnline: Boolean = false,
    val latencyMs: Long = 0L
)

/** State holder for a future authenticated peer transport; no peer is fabricated. */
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
        _isMeshActive.value = false
        return false
    }

    fun stopMeshServer(): Boolean {
        _isMeshActive.value = false
        _connectedPeers.value = emptyList()
        return true
    }

    fun generateNewMeshCode(): String = ""

    fun pairPeerWithCode(code: String): P2PPeerNode =
        throw UnsupportedOperationException("Peer pairing is not available in this build.")

    fun queryPeerDatabase(peerId: String, query: String): String =
        "{\"error\":\"Peer database transport is not available in this build\"}"

    fun syncPeerData(peerId: String): Boolean = false
}
