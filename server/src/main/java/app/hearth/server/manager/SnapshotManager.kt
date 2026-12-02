package app.hearth.server.manager

import app.hearth.core.model.BackupTarget
import app.hearth.core.model.Snapshot
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.model.SnapshotStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SnapshotManager @Inject constructor() {

    private val _snapshotConfig = MutableStateFlow(SnapshotConfig())
    val snapshotConfig: StateFlow<SnapshotConfig> = _snapshotConfig.asStateFlow()

    private val initialSnapshots = listOf(
        Snapshot(
            id = "snap-001",
            name = "Weekly Auto Vault",
            timestampMillis = System.currentTimeMillis() - 86400000L * 2,
            sizeBytes = 412 * 1024 * 1024L,
            target = BackupTarget.LOCAL,
            status = SnapshotStatus.COMPLETED
        ),
        Snapshot(
            id = "snap-002",
            name = "Pre-Template Migration",
            timestampMillis = System.currentTimeMillis() - 86400000L * 5,
            sizeBytes = 280 * 1024 * 1024L,
            target = BackupTarget.REMOTE_CLOUD,
            status = SnapshotStatus.COMPLETED
        )
    )

    private val _snapshots = MutableStateFlow<List<Snapshot>>(initialSnapshots)
    val snapshots: StateFlow<List<Snapshot>> = _snapshots.asStateFlow()

    fun updateConfig(config: SnapshotConfig) {
        _snapshotConfig.value = config
    }

    fun createSnapshot(
        name: String = "Manual Snapshot #${_snapshots.value.size + 1}",
        target: BackupTarget = _snapshotConfig.value.backupTarget
    ): Snapshot {
        val newSnapshot = Snapshot(
            id = "snap-${UUID.randomUUID().toString().take(6)}",
            name = name,
            timestampMillis = System.currentTimeMillis(),
            sizeBytes = (250..600).random() * 1024 * 1024L,
            target = target,
            status = SnapshotStatus.COMPLETED
        )

        var updatedList = listOf(newSnapshot) + _snapshots.value
        val maxRetention = _snapshotConfig.value.retentionCount
        if (updatedList.size > maxRetention) {
            updatedList = updatedList.take(maxRetention)
        }

        _snapshots.value = updatedList
        _snapshotConfig.value = _snapshotConfig.value.copy(
            lastBackupTimestamp = newSnapshot.timestampMillis
        )
        return newSnapshot
    }

    fun restoreSnapshot(snapshotId: String): Boolean {
        val snapshot = _snapshots.value.find { it.id == snapshotId }
        return snapshot != null && snapshot.status == SnapshotStatus.COMPLETED
    }

    fun deleteSnapshot(snapshotId: String) {
        _snapshots.value = _snapshots.value.filterNot { it.id == snapshotId }
    }
}
