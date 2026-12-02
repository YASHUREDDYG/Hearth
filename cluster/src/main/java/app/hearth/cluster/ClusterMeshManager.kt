package app.hearth.cluster

import app.hearth.core.model.ClusterNode
import app.hearth.core.model.MigrationJob
import app.hearth.core.model.NodeRole
import app.hearth.core.model.OffloadTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClusterMeshManager @Inject constructor() {

    private val initialNodes = listOf(
        ClusterNode(id = "node-01", name = "Hearth Prime (This Phone)", ipAddress = "192.168.1.100", role = NodeRole.MASTER, batteryPercent = 92, cpuUsagePercent = 14.2f, isOnline = true),
        ClusterNode(id = "node-02", name = "Pixel 8 Cluster Worker", ipAddress = "192.168.1.105", role = NodeRole.WORKER, batteryPercent = 88, cpuUsagePercent = 28.5f, isOnline = true),
        ClusterNode(id = "node-03", name = "Galaxy S23 Offload Node", ipAddress = "192.168.1.112", role = NodeRole.WORKER, batteryPercent = 75, cpuUsagePercent = 8.0f, isOnline = true)
    )

    private val _clusterNodes = MutableStateFlow<List<ClusterNode>>(initialNodes)
    val clusterNodes: StateFlow<List<ClusterNode>> = _clusterNodes.asStateFlow()

    private val initialTasks = listOf(
        OffloadTask(id = "task-01", name = "Llama-3-8B Inference Offload", targetNodeId = "node-02", status = "Active (12 t/s)"),
        OffloadTask(id = "task-02", name = "Alpine Package Build Job", targetNodeId = "node-03", status = "Completed")
    )

    private val _activeTasks = MutableStateFlow<List<OffloadTask>>(initialTasks)
    val activeTasks: StateFlow<List<OffloadTask>> = _activeTasks.asStateFlow()

    private val _activeMigrations = MutableStateFlow<List<MigrationJob>>(emptyList())
    val activeMigrations: StateFlow<List<MigrationJob>> = _activeMigrations.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    fun discoverNodes(): List<ClusterNode> {
        _isDiscovering.value = true
        // mDNS P2P discovery simulation
        val discoveredNewNode = ClusterNode(
            id = "node-${UUID.randomUUID().toString().take(4)}",
            name = "Discovered Phone Node #${(10..99).random()}",
            ipAddress = "192.168.1.${(120..200).random()}",
            role = NodeRole.WORKER,
            batteryPercent = (60..100).random(),
            cpuUsagePercent = (5..30).random().toFloat(),
            isOnline = true
        )

        if (!_clusterNodes.value.any { it.ipAddress == discoveredNewNode.ipAddress }) {
            _clusterNodes.value = _clusterNodes.value + discoveredNewNode
        }
        _isDiscovering.value = false
        return _clusterNodes.value
    }

    fun pairDevice(deviceName: String, pairingCode: String): ClusterNode {
        val newNode = ClusterNode(
            id = "node-${UUID.randomUUID().toString().take(4)}",
            name = deviceName,
            ipAddress = "192.168.1.${(150..220).random()}",
            role = NodeRole.WORKER,
            batteryPercent = 90,
            cpuUsagePercent = 12.0f,
            isOnline = true
        )
        _clusterNodes.value = _clusterNodes.value + newNode
        return newNode
    }

    fun unpairDevice(nodeId: String) {
        _clusterNodes.value = _clusterNodes.value.filterNot { it.id == nodeId || it.role == NodeRole.MASTER }
    }

    fun offloadTask(taskName: String, targetNodeId: String): OffloadTask {
        val newTask = OffloadTask(
            name = taskName,
            targetNodeId = targetNodeId,
            status = "Offloaded & Running"
        )
        _activeTasks.value = listOf(newTask) + _activeTasks.value
        return newTask
    }

    fun migrateService(serviceName: String, targetNodeId: String): MigrationJob {
        val newJob = MigrationJob(
            serviceName = serviceName,
            sourceNodeId = "node-01",
            targetNodeId = targetNodeId,
            progressPercent = 100
        )
        _activeMigrations.value = listOf(newJob) + _activeMigrations.value
        return newJob
    }
}
