package app.hearth.ui.screens.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.core.model.DeployLog
import app.hearth.core.model.Snapshot
import app.hearth.core.model.WebDeployConfig
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.db.HearthDatabaseManager
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.manager.WebDeployManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val snapshotManager: SnapshotManager,
    private val webDeployManager: WebDeployManager,
    private val databaseManager: HearthDatabaseManager,
    private val httpServer: HearthHttpServer,
    private val hardwareTelemetryManager: HardwareTelemetryManager
) : ViewModel() {

    val snapshots: StateFlow<List<Snapshot>> = snapshotManager.snapshots
    val webDeployConfig: StateFlow<WebDeployConfig> = webDeployManager.deployConfig
    val deployLogs: StateFlow<List<DeployLog>> = webDeployManager.deployLogs

    private val _dbCollections = MutableStateFlow<List<String>>(emptyList())
    val dbCollections: StateFlow<List<String>> = _dbCollections.asStateFlow()

    private val _totalDocCount = MutableStateFlow<Int>(0)
    val totalDocCount: StateFlow<Int> = _totalDocCount.asStateFlow()

    val deviceIp: String get() = try { hardwareTelemetryManager.getLatestTelemetry().deviceIp } catch (_: Exception) { "192.168.1.100" }
    val port: Int get() = try { httpServer.port } catch (_: Exception) { 8080 }
    val sessionPin: String get() = "Sign in on the dashboard to obtain a session token."

    init {
        viewModelScope.launch(Dispatchers.IO) { refreshDbState() }
    }

    fun refreshDbState() {
        try {
            _dbCollections.value = databaseManager.getCollections()
            _totalDocCount.value = databaseManager.getTotalDocumentCount()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun getCollectionDocs(collection: String): List<String> {
        return try {
            databaseManager.getCollection(collection).map { it.toString() }
        } catch (e: Throwable) {
            emptyList()
        }
    }

    fun insertDocument(collection: String, documentJson: String) {
        try {
            databaseManager.insertDocument(collection, documentJson)
            refreshDbState()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun deleteDocument(collection: String, id: String) {
        try {
            databaseManager.deleteDocument(collection, id)
            refreshDbState()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun createSnapshot() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                snapshotManager.createSnapshot()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun restoreSnapshot(snapshotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                snapshotManager.restoreSnapshot(snapshotId)
                refreshDbState()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun deleteSnapshot(snapshotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                snapshotManager.deleteSnapshot(snapshotId)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun triggerDeploy() {
        viewModelScope.launch {
            try {
                webDeployManager.triggerDeploy()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun generateSecret() {
        try {
            webDeployManager.generateNewWebhookSecret()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
