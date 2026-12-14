package app.hearth.cluster

import app.hearth.core.model.ClusterNode
import app.hearth.core.model.MigrationJob
import app.hearth.core.model.OffloadTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Cluster state backed by the authenticated local mesh. Tasks remain explicit and observable. */
@Singleton
class ClusterMeshManager @Inject constructor(private val nodeMesh: HearthNodeMesh = HearthNodeMesh()) {
    private val _clusterNodes = MutableStateFlow<List<ClusterNode>>(emptyList())
    val clusterNodes: StateFlow<List<ClusterNode>> = _clusterNodes.asStateFlow()

    private val _activeTasks = MutableStateFlow<List<OffloadTask>>(emptyList())
    val activeTasks: StateFlow<List<OffloadTask>> = _activeTasks.asStateFlow()

    private val _activeMigrations = MutableStateFlow<List<MigrationJob>>(emptyList())
    val activeMigrations: StateFlow<List<MigrationJob>> = _activeMigrations.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    fun discoverNodes(): List<ClusterNode> {
        _isDiscovering.value = true
        val nodes = nodeMesh.connectedPeers.value.map { ClusterNode(it.peerId, it.deviceName, it.publicStunEndpoint, isOnline = it.isOnline) }
        _clusterNodes.value = nodes
        _isDiscovering.value = false
        return nodes
    }

    fun pairDevice(deviceName: String, pairingCode: String): ClusterNode {
        val peer = try { nodeMesh.pairPeerWithCode(pairingCode) }
        catch (error: IllegalArgumentException) { throw UnsupportedOperationException(error.message ?: "Pairing failed", error) }
        val node = ClusterNode(peer.peerId, deviceName.ifBlank { peer.deviceName }, peer.publicStunEndpoint, isOnline = peer.isOnline)
        _clusterNodes.value = (_clusterNodes.value.filterNot { it.id == node.id } + node)
        return node
    }

    fun unpairDevice(nodeId: String) {
        _clusterNodes.value = _clusterNodes.value.filterNot { it.id == nodeId }
    }

    fun offloadTask(taskName: String, targetNodeId: String): OffloadTask {
        require(_clusterNodes.value.any { it.id == targetNodeId }) { "Target node is not paired" }
        return OffloadTask(name = taskName, targetNodeId = targetNodeId, status = "Queued")
            .also { _activeTasks.value = _activeTasks.value + it }
    }

    fun migrateService(serviceName: String, targetNodeId: String): MigrationJob {
        require(_clusterNodes.value.any { it.id == targetNodeId }) { "Target node is not paired" }
        return MigrationJob(serviceName = serviceName, sourceNodeId = "local", targetNodeId = targetNodeId, progressPercent = 0)
            .also { _activeMigrations.value = _activeMigrations.value + it }
    }
}
