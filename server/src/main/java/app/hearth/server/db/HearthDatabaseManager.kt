package app.hearth.server.db

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HearthDatabaseManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dbDir: File
        get() = File(context.filesDir, "hearth_db").apply {
            if (!exists()) mkdirs()
        }

    init {
        try {
            if (getTotalDocumentCount() == 0) {
                seedInitialData()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun seedInitialData() {
        try {
            insertDocument(
                "devices",
                """{"id":"dev_01","name":"Pixel Infrastructure Node","ip":"192.168.1.100","status":"online","type":"phone_server"}"""
            )
            insertDocument(
                "devices",
                """{"id":"dev_02","name":"Gateway Router","ip":"192.168.1.1","status":"active","type":"network"}"""
            )
            insertDocument(
                "settings",
                """{"id":"sys_config","appName":"Hearth REST Database","version":"1.0.0","autoBackup":true,"maxStorageMb":512}"""
            )
            insertDocument(
                "telemetry",
                """{"id":"tele_latest","batteryLevel":95,"thermalState":"NORMAL","uptimeMs":86400000,"status":"healthy"}"""
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @Synchronized
    fun insertDocument(collection: String, documentJson: String): String {
        val colDir = File(dbDir, collection).apply {
            if (!exists()) mkdirs()
        }

        val id = parseIdFromJson(documentJson)
        val finalJson = ensureIdInJson(documentJson, id)

        val file = File(colDir, "$id.json")
        file.writeText(finalJson)

        return id
    }

    private fun parseIdFromJson(json: String): String {
        val pattern = """"(_id|id)"\s*:\s*"([^"]*)"""".toRegex()
        val match = pattern.find(json)
        if (match != null && match.groupValues.size >= 3) {
            val foundId = match.groupValues[2]
            if (foundId.isNotBlank()) return foundId
        }
        return UUID.randomUUID().toString().replace("-", "").take(12)
    }

    private fun ensureIdInJson(json: String, id: String): String {
        if (json.contains(""""id"\s*:""".toRegex())) return json
        val trimmed = json.trim()
        return if (trimmed.startsWith("{")) {
            """{"id":"$id",${trimmed.substring(1)}"""
        } else {
            """{"id":"$id"}"""
        }
    }

    @Synchronized
    fun getCollection(collection: String): List<JSONObject> {
        val colDir = File(dbDir, collection)
        if (!colDir.exists() || !colDir.isDirectory) return emptyList()

        val files = colDir.listFiles { _, name -> name.endsWith(".json") } ?: return emptyList()
        files.sortByDescending { it.lastModified() }

        return files.mapNotNull { file ->
            try {
                JSONObject(file.readText())
            } catch (_: Throwable) {
                null
            }
        }
    }

    @Synchronized
    fun getDocument(collection: String, id: String): JSONObject? {
        val file = File(File(dbDir, collection), "$id.json")
        if (!file.exists() || !file.isFile) return null

        return try {
            JSONObject(file.readText())
        } catch (_: Throwable) {
            null
        }
    }

    @Synchronized
    fun updateDocument(collection: String, id: String, documentJson: String): Boolean {
        val file = File(File(dbDir, collection), "$id.json")
        if (!file.exists() || !file.isFile) return false

        val finalJson = ensureIdInJson(documentJson, id)
        file.writeText(finalJson)
        return true
    }

    @Synchronized
    fun deleteDocument(collection: String, id: String): Boolean {
        val file = File(File(dbDir, collection), "$id.json")
        if (!file.exists() || !file.isFile) return false

        return file.delete()
    }

    @Synchronized
    fun getCollections(): List<String> {
        val root = dbDir
        if (!root.exists() || !root.isDirectory) return emptyList()

        val dirs = root.listFiles { file -> file.isDirectory } ?: return emptyList()
        return dirs.map { it.name }.sorted()
    }

    @Synchronized
    fun getTotalDocumentCount(): Int {
        val root = dbDir
        if (!root.exists() || !root.isDirectory) return 0

        var count = 0
        root.listFiles { file -> file.isDirectory }?.forEach { dir ->
            val jsonFiles = dir.listFiles { _, name -> name.endsWith(".json") }
            if (jsonFiles != null) {
                count += jsonFiles.size
            }
        }
        return count
    }
}
