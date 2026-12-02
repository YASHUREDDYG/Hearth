package app.hearth.ui.screens.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.core.model.DeployLog
import app.hearth.core.model.Snapshot
import app.hearth.core.model.WebDeployConfig
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.manager.WebDeployManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val snapshotManager: SnapshotManager,
    private val webDeployManager: WebDeployManager
) : ViewModel() {

    val snapshots: StateFlow<List<Snapshot>> = snapshotManager.snapshots
    val webDeployConfig: StateFlow<WebDeployConfig> = webDeployManager.deployConfig
    val deployLogs: StateFlow<List<DeployLog>> = webDeployManager.deployLogs

    fun createSnapshot() {
        try {
            snapshotManager.createSnapshot()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun restoreSnapshot(snapshotId: String) {
        try {
            snapshotManager.restoreSnapshot(snapshotId)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun deleteSnapshot(snapshotId: String) {
        try {
            snapshotManager.deleteSnapshot(snapshotId)
        } catch (e: Throwable) {
            e.printStackTrace()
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
