package app.hearth.cluster

import app.hearth.core.model.ClusterNode
import app.hearth.core.model.MigrationJob
import app.hearth.core.model.OffloadTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps cluster state empty until authenticated peer discovery is implemented. */
@Singleton
class ClusterMeshManager @Inject constructor() {
    private val _clusterNodes = MutableStateFlow<List<ClusterNode>>(emptyList())
    val clusterNodes: StateFlow<List<ClusterNode>> = _clusterNodes.asStateFlow()

    private val _activeTasks = MutableStateFlow<List<OffloadTask>>(emptyList())
    val activeTasks: StateFlow<List<OffloadTask>> = _activeTasks.asStateFlow()

    private val _activeMigrations = MutableStateFlow<List<MigrationJob>>(emptyList())
    val activeMigrations: StateFlow<List<MigrationJob>> = _activeMigrations.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    fun discoverNodes(): List<ClusterNode> = emptyList()

    fun pairDevice(deviceName: String, pairingCode: String): ClusterNode =
        throw UnsupportedOperationException("Cluster pairing is not available in this build.")

    fun unpairDevice(nodeId: String) {
        _clusterNodes.value = _clusterNodes.value.filterNot { it.id == nodeId }
    }

    fun offloadTask(taskName: String, targetNodeId: String): OffloadTask =
        throw UnsupportedOperationException("Cluster task offload is not available in this build.")

    fun migrateService(serviceName: String, targetNodeId: String): MigrationJob =
        throw UnsupportedOperationException("Cluster migration is not available in this build.")
}
