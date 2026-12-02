package app.hearth.core.model

enum class BackupTarget {
    LOCAL,
    REMOTE_CLOUD
}

enum class BackupFrequency {
    HOURLY,
    DAILY,
    WEEKLY
}

enum class SnapshotStatus {
    COMPLETED,
    IN_PROGRESS,
    FAILED
}

data class Snapshot(
    val id: String,
    val name: String,
    val timestampMillis: Long,
    val sizeBytes: Long,
    val target: BackupTarget = BackupTarget.LOCAL,
    val status: SnapshotStatus = SnapshotStatus.COMPLETED,
    val includedServices: List<String> = listOf("Home Assistant", "Media Server", "System Config")
)

data class SnapshotConfig(
    val autoBackupEnabled: Boolean = true,
    val frequency: BackupFrequency = BackupFrequency.DAILY,
    val backupTarget: BackupTarget = BackupTarget.LOCAL,
    val retentionCount: Int = 7,
    val lastBackupTimestamp: Long = System.currentTimeMillis() - 86400000L
)
