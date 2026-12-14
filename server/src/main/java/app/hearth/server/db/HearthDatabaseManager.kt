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
            if (!exists() && !mkdirs()) throw IllegalStateException("Could not create database directory")
        }

    @Synchronized
    fun insertDocument(collection: String, documentJson: String): String {
        val colDir = collectionDirectory(collection).apply {
            if (!exists() && !mkdirs()) throw IllegalStateException("Could not create collection")
        }
        val document = JSONObject(documentJson)
        val requestedId = document.optString("id").ifBlank { document.optString("_id") }
        val id = requestedId.takeIf(::isSafeSegment)
            ?: UUID.randomUUID().toString().replace("-", "").take(16)
        require(!File(colDir, "$id.json").exists()) { "Document id already exists" }
        document.remove("_id")
        document.put("id", id)
        writeAtomically(File(colDir, "$id.json"), document.toString())
        return id
    }

    @Synchronized
    fun getCollection(collection: String): List<JSONObject> {
        val colDir = collectionDirectory(collection)
        if (!colDir.exists() || !colDir.isDirectory) return emptyList()
        return (colDir.listFiles { file -> file.isFile && file.extension == "json" } ?: return emptyList())
            .sortedByDescending(File::lastModified)
            .mapNotNull { file -> runCatching { JSONObject(file.readText()) }.getOrNull() }
    }

    @Synchronized
    fun getDocument(collection: String, id: String): JSONObject? {
        val file = documentFile(collection, id)
        if (!file.exists() || !file.isFile) return null
        return runCatching { JSONObject(file.readText()) }.getOrNull()
    }

    @Synchronized
    fun updateDocument(collection: String, id: String, documentJson: String): Boolean {
        val file = documentFile(collection, id)
        if (!file.exists() || !file.isFile) return false
        val document = JSONObject(documentJson)
        document.remove("_id")
        document.put("id", id)
        writeAtomically(file, document.toString())
        return true
    }

    @Synchronized
    fun deleteDocument(collection: String, id: String): Boolean {
        val file = documentFile(collection, id)
        return file.exists() && file.isFile && file.delete()
    }

    @Synchronized
    fun getCollections(): List<String> {
        val root = dbDir
        return (root.listFiles { file -> file.isDirectory } ?: return emptyList())
            .map { it.name }
            .sorted()
    }

    @Synchronized
    fun ensureCollection(collection: String) {
        val directory = collectionDirectory(collection)
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("Could not create collection")
        }
    }

    @Synchronized
    fun getTotalDocumentCount(): Int = getCollections().sumOf { collection ->
        val dir = collectionDirectory(collection)
        dir.listFiles { file -> file.isFile && file.extension == "json" }?.size ?: 0
    }

    private fun collectionDirectory(collection: String): File {
        require(isSafeSegment(collection)) { "Invalid collection name" }
        return File(dbDir, collection)
    }

    private fun documentFile(collection: String, id: String): File {
        require(isSafeSegment(id)) { "Invalid document id" }
        return File(collectionDirectory(collection), "$id.json")
    }

    private fun isSafeSegment(value: String): Boolean = value.matches(Regex("[A-Za-z0-9_-]{1,64}"))

    private fun writeAtomically(destination: File, content: String) {
        val temporary = File(destination.parentFile, ".${destination.name}.${UUID.randomUUID()}.tmp")
        try {
            temporary.writeText(content)
            if (!temporary.renameTo(destination)) {
                destination.writeText(content)
                if (!temporary.delete()) temporary.deleteOnExit()
            }
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        }
    }
}
