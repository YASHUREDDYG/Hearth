package app.hearth.server.manager

import android.content.Context
import app.hearth.core.model.BackupTarget
import app.hearth.core.model.Snapshot
import app.hearth.core.model.SnapshotConfig
import app.hearth.core.model.SnapshotStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/** Stores actual local backups of Hearth's JSON database. */
@Singleton
class SnapshotManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val snapshotDirectory: File
        get() = File(context.filesDir, "hearth_snapshots").apply {
            if (!exists() && !mkdirs()) throw IllegalStateException("Could not create snapshot directory")
        }

    private val _snapshotConfig = MutableStateFlow(readConfig())
    val snapshotConfig: StateFlow<SnapshotConfig> = _snapshotConfig.asStateFlow()

    private val _snapshots = MutableStateFlow(loadSnapshots())
    val snapshots: StateFlow<List<Snapshot>> = _snapshots.asStateFlow()

    private val scheduleFile get() = File(context.filesDir, "snapshot-schedule.json")

    private fun readConfig(): SnapshotConfig {
        if (!scheduleFile.isFile) return SnapshotConfig()
        val json = JSONObject(scheduleFile.readText())
        return SnapshotConfig(
            autoBackupEnabled = json.getBoolean("enabled"),
            frequency = app.hearth.core.model.BackupFrequency.valueOf(json.getString("frequency")),
            backupTarget = BackupTarget.valueOf(json.optString("target", "LOCAL")),
            retentionCount = json.getInt("retention")
        )
    }

    @Synchronized
    fun updateConfig(config: SnapshotConfig) {
        val current = _snapshotConfig.value
        if (config.autoBackupEnabled != current.autoBackupEnabled ||
            (config.autoBackupEnabled && config.frequency != current.frequency)) {
            app.hearth.server.service.SnapshotJob.configure(context, config)
        }
        val json = JSONObject().put("enabled", config.autoBackupEnabled)
            .put("target", config.backupTarget.name).put("frequency", config.frequency.name).put("retention", config.retentionCount.coerceIn(1, 100))
        val pending = File(context.filesDir, "snapshot-schedule.tmp")
        pending.writeText(json.toString())
        check(pending.renameTo(scheduleFile)) { "Could not save schedule" }
        _snapshotConfig.value = config.copy(
            lastBackupTimestamp = current.lastBackupTimestamp,
            retentionCount = config.retentionCount.coerceIn(1, 100)
        )
    }

    @Synchronized
    fun createSnapshot(
        name: String = "Hearth data ${System.currentTimeMillis()}",
        target: BackupTarget = _snapshotConfig.value.backupTarget
    ): Snapshot {
        val folder = if (target == BackupTarget.REMOTE_CLOUD) {
            val saved = context.getSharedPreferences("backup-destination", Context.MODE_PRIVATE)
                .getString("tree", null) ?: error("Choose a backup folder in Settings")
            android.net.Uri.parse(saved)
        } else null
        require(name.isNotBlank()) { "Snapshot name cannot be empty" }

        val id = UUID.randomUUID().toString()
        val timestamp = System.currentTimeMillis()
        val archive = archiveFile(id)
        val database = File(context.filesDir, "hearth_db")
        try {
            ZipOutputStream(FileOutputStream(archive)).use { zip ->
                if (database.exists() && database.isDirectory) {
                    database.walkTopDown().filter { it.isFile }.forEach { file ->
                        val relative = file.relativeTo(context.filesDir).invariantSeparatorsPath
                        zip.putNextEntry(ZipEntry(relative))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            val snapshot = Snapshot(
                id = id,
                name = name.trim().take(120),
                timestampMillis = timestamp,
                sizeBytes = archive.length(),
                target = BackupTarget.LOCAL,
                status = SnapshotStatus.COMPLETED,
                includedServices = listOf("Hearth JSON database")
            )
            if (folder != null) copyToFolder(archive, folder)
            writeMetadata(snapshot)
            val maxRetention = _snapshotConfig.value.retentionCount.coerceIn(1, 100)
            val updated = (listOf(snapshot) + loadSnapshots()).distinctBy { it.id }
                .sortedByDescending { it.timestampMillis }
            updated.drop(maxRetention).forEach { removeFiles(it.id) }
            _snapshots.value = updated.take(maxRetention)
            _snapshotConfig.value = _snapshotConfig.value.copy(lastBackupTimestamp = timestamp)
            return snapshot
        } catch (error: Throwable) {
            archive.delete()
            metadataFile(id).delete()
            throw error
        }
    }

    @Synchronized
    fun restoreSnapshot(snapshotId: String): Boolean {
        if (!snapshotId.matches(Regex("[A-Fa-f0-9-]{36}"))) return false
        val snapshot = _snapshots.value.firstOrNull { it.id == snapshotId } ?: return false
        if (snapshot.status != SnapshotStatus.COMPLETED) return false
        val archive = archiveFile(snapshotId)
        if (!archive.isFile) return false

        val restoreRoot = File(snapshotDirectory, ".restore-$snapshotId").apply {
            deleteRecursively()
            if (!mkdirs()) return false
        }
        val expectedRoot = File(restoreRoot, "hearth_db")
        try {
            ZipInputStream(FileInputStream(archive)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val entryName = entry.name.replace('\\', '/')
                    val segments = entryName.split('/')
                    if (segments.firstOrNull() != "hearth_db" || segments.any { it == ".." || it.isEmpty() }) {
                        throw IllegalArgumentException("Snapshot contains an invalid path")
                    }
                    val destination = File(restoreRoot, entryName).canonicalFile
                    val rootPath = restoreRoot.canonicalPath + File.separator
                    require(destination.path.startsWith(rootPath)) { "Snapshot path escapes restore directory" }
                    if (entry.isDirectory) {
                        if (!destination.exists() && !destination.mkdirs()) throw IllegalStateException("Could not restore directory")
                    } else {
                        destination.parentFile?.let { if (!it.exists() && !it.mkdirs()) throw IllegalStateException("Could not restore database") }
                        FileOutputStream(destination).use { output -> zip.copyTo(output) }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            if (!expectedRoot.exists() && !expectedRoot.mkdirs()) return false
            val database = File(context.filesDir, "hearth_db")
            val previous = File(context.filesDir, ".hearth_db_previous")
            previous.deleteRecursively()
            if (database.exists() && !database.renameTo(previous)) return false
            if (!expectedRoot.renameTo(database)) {
                previous.renameTo(database)
                return false
            }
            previous.deleteRecursively()
            return true
        } catch (_: Exception) {
            return false
        } finally {
            restoreRoot.deleteRecursively()
        }
    }

    @Synchronized
    fun deleteSnapshot(snapshotId: String) {
        if (!snapshotId.matches(Regex("[A-Fa-f0-9-]{36}"))) return
        removeFiles(snapshotId)
        _snapshots.value = _snapshots.value.filterNot { it.id == snapshotId }
    }

    private fun loadSnapshots(): List<Snapshot> {
        val directory = snapshotDirectory
        return (directory.listFiles { file -> file.extension == "json" } ?: return emptyList())
            .mapNotNull { file ->
                runCatching {
                    val json = JSONObject(file.readText())
                    val id = json.getString("id")
                    val archive = archiveFile(id)
                    if (!archive.isFile) return@runCatching null
                    Snapshot(
                        id = id,
                        name = json.getString("name"),
                        timestampMillis = json.getLong("timestampMillis"),
                        sizeBytes = archive.length(),
                        target = BackupTarget.valueOf(json.optString("target", "LOCAL")),
                        status = SnapshotStatus.COMPLETED,
                        includedServices = listOf("Hearth JSON database")
                    )
                }.getOrNull()
            }
            .sortedByDescending { it.timestampMillis }
    }

    private fun writeMetadata(snapshot: Snapshot) {
        val json = JSONObject().apply {
            put("id", snapshot.id)
            put("target", snapshot.target.name)
            put("name", snapshot.name)
            put("timestampMillis", snapshot.timestampMillis)
        }
        val target = metadataFile(snapshot.id)
        val temporary = File(snapshotDirectory, ".${snapshot.id}.tmp")
        temporary.writeText(json.toString())
        if (!temporary.renameTo(target)) {
            temporary.delete()
            throw IllegalStateException("Could not save snapshot metadata")
        }
    }

    private fun copyToFolder(archive: File, tree: android.net.Uri) {
        val resolver = context.contentResolver
        val parent = android.provider.DocumentsContract.buildDocumentUriUsingTree(
            tree, android.provider.DocumentsContract.getTreeDocumentId(tree)
        )
        val document = android.provider.DocumentsContract.createDocument(
            resolver, parent, "application/zip", "hearth-" + archive.name
        ) ?: error("Backup provider could not create a file")
        try {
            val output = resolver.openOutputStream(document) ?: error("Backup provider refused the write")
            output.use { target -> archive.inputStream().use { it.copyTo(target) } }
        } catch (error: Exception) {
            runCatching { android.provider.DocumentsContract.deleteDocument(resolver, document) }
            throw error
        }
    }

    private fun archiveFile(id: String) = File(snapshotDirectory, "$id.zip")
    private fun metadataFile(id: String) = File(snapshotDirectory, "$id.json")

    private fun removeFiles(id: String) {
        archiveFile(id).delete()
        metadataFile(id).delete()
    }
}
