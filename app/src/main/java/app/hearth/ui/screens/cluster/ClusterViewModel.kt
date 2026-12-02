package app.hearth.ui.screens.cluster

import androidx.lifecycle.ViewModel
import app.hearth.cluster.ClusterMeshManager
import app.hearth.core.model.ClusterNode
import app.hearth.core.model.MigrationJob
import app.hearth.core.model.OffloadTask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ClusterViewModel @Inject constructor(
    private val clusterMeshManager: ClusterMeshManager
) : ViewModel() {

    val nodes: StateFlow<List<ClusterNode>> = clusterMeshManager.clusterNodes
    val tasks: StateFlow<List<OffloadTask>> = clusterMeshManager.activeTasks
    val migrations: StateFlow<List<MigrationJob>> = clusterMeshManager.activeMigrations
    val isDiscovering: StateFlow<Boolean> = clusterMeshManager.isDiscovering

    fun discoverNodes() {
        try {
            clusterMeshManager.discoverNodes()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun pairDevice(deviceName: String, code: String) {
        try {
            clusterMeshManager.pairDevice(deviceName, code)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun unpairDevice(nodeId: String) {
        try {
            clusterMeshManager.unpairDevice(nodeId)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun offloadTask(taskName: String, targetNodeId: String) {
        try {
            clusterMeshManager.offloadTask(taskName, targetNodeId)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun migrateService(serviceName: String, targetNodeId: String) {
        try {
            clusterMeshManager.migrateService(serviceName, targetNodeId)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
