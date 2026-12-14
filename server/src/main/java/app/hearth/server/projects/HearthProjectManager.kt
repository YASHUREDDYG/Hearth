package app.hearth.server.projects

import android.content.Context
import app.hearth.server.db.HearthDatabaseManager
import app.hearth.server.manager.MultiNodeNetworkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

data class HearthProject(val id: String, val name: String, val namespace: String, val createdAt: Long)
data class CreatedProject(val project: HearthProject, val configJson: String)

@Singleton
class HearthProjectManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val network: MultiNodeNetworkManager,
    private val database: HearthDatabaseManager
) {
    private val segment = Regex("[A-Za-z0-9_-]{1,40}")
    private val directory: File get() = File(context.filesDir, "hearth_projects").apply { if (!exists()) mkdirs() }

    @Synchronized
    fun create(name: String, namespace: String, collections: List<String>): CreatedProject {
        require(name.matches(segment)) { "Invalid project name" }
        require(namespace.matches(segment) && !namespace.contains("__")) { "Invalid namespace" }
        require(list().none { it.name == name }) { "Project name already exists" }
        val project = HearthProject(randomHex(4), name, namespace, System.currentTimeMillis())
        val key = "hk_" + randomUrlSafe(32)
        save(project, sha256(key))
        collections.ifEmpty { listOf("data") }.forEach {
            require(it.matches(segment)) { "Invalid collection name" }
            database.ensureCollection("${namespace}__${it}")
        }
        return CreatedProject(project, buildConfig(project, key))
    }

    @Synchronized fun rotateKey(id: String): CreatedProject {
        val project = get(id) ?: throw IllegalArgumentException("Project not found")
        val key = "hk_" + randomUrlSafe(32)
        save(project, sha256(key))
        return CreatedProject(project, buildConfig(project, key))
    }

    @Synchronized fun delete(id: String): Boolean = File(directory, "$id.json").delete()

    @Synchronized fun list(): List<HearthProject> = (directory.listFiles { f -> f.extension == "json" } ?: emptyArray())
        .mapNotNull { runCatching { read(it).first }.getOrNull() }

    @Synchronized fun get(id: String): HearthProject? = File(directory, "$id.json").takeIf { it.isFile }
        ?.let { runCatching { read(it).first }.getOrNull() }

    @Synchronized fun authenticate(key: String): HearthProject? {
        if (!key.startsWith("hk_")) return null
        val hash = sha256(key)
        return (directory.listFiles { f -> f.extension == "json" } ?: emptyArray()).firstNotNullOfOrNull { file ->
            runCatching { read(file) }.getOrNull()?.takeIf { (_, stored) ->
                MessageDigest.isEqual(stored.toByteArray(Charsets.UTF_8), hash.toByteArray(Charsets.UTF_8))
            }?.first
        }
    }

    fun isCollectionAllowed(project: HearthProject, collection: String): Boolean =
        collection.startsWith("${project.namespace}__")

    private fun buildConfig(project: HearthProject, key: String): String {
        val endpoints = JSONArray().put(endpoint("MDNS", "http://hearth-server.local:8080", 1))
        network.nodeEndpoints.value.forEach { endpoint ->
            if (endpoint.url.isNotBlank()) endpoints.put(endpoint(endpoint.type.name, endpoint.url, 2))
        }
        return JSONObject().put("schemaVersion", 1)
            .put("project", JSONObject().put("id", project.id).put("name", project.name)
                .put("namespace", project.namespace).put("createdAt", project.createdAt))
            .put("auth", JSONObject().put("mode", "project-key").put("apiKey", key)
                .put("keyHeader", "X-Hearth-Key").put("loginPath", "/api/login")
                .put("tokenHeader", "X-Hearth-Auth").put("pinFallback", true))
            .put("cluster", JSONObject().put("meshName", "hearth-home").put("mode", "local-first")
                .put("nodes", JSONArray().put(JSONObject().put("id", "node-a").put("role", "primary").put("endpoints", endpoints))))
            .put("discovery", JSONObject().put("mdnsServiceType", "_hearth._tcp").put("probePath", "/api/project/me").put("probeTimeoutMs", 1500))
            .put("database", JSONObject().put("basePath", "/api/db").put("collectionPrefixRule", "{namespace}__{collection}")
                .put("observeMode", "poll").put("pollIntervalMs", 2000))
            .put("security", JSONObject().put("transport", "http-lan-only")).toString(2)
    }

    private fun endpoint(type: String, url: String, priority: Int) = JSONObject().put("type", type).put("url", url).put("priority", priority).put("enabled", true)
    private fun save(project: HearthProject, hash: String) {
        val value = JSONObject().put("id", project.id).put("name", project.name).put("namespace", project.namespace)
            .put("createdAt", project.createdAt).put("keyHash", hash).toString()
        val temporary = File(directory, ".${project.id}.tmp")
        temporary.writeText(value)
        if (!temporary.renameTo(File(directory, "${project.id}.json"))) { File(directory, "${project.id}.json").writeText(value); temporary.delete() }
    }
    private fun read(file: File): Pair<HearthProject, String> { val o = JSONObject(file.readText()); return HearthProject(o.getString("id"), o.getString("name"), o.getString("namespace"), o.getLong("createdAt")) to o.getString("keyHash") }
    private fun sha256(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun randomHex(bytes: Int) = ByteArray(bytes).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    private fun randomUrlSafe(bytes: Int) = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(bytes).also { SecureRandom().nextBytes(it) })
}
