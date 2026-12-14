package app.hearth.sdk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class HearthEndpoint(val type: String, val url: String, val priority: Int = 5, val enabled: Boolean = true)
data class HearthNode(val id: String, val role: String, val endpoints: List<HearthEndpoint>)
data class HearthConfig(val projectId: String, val namespace: String, val apiKey: String, val keyHeader: String,
    val tokenHeader: String, val nodes: List<HearthNode>, val basePath: String, val pollIntervalMs: Long = 2000) {
    fun endpoints() = nodes.sortedBy { if (it.role == "primary") 0 else 1 }.flatMap { n -> n.endpoints.filter { it.enabled }.sortedBy { it.priority }.map { it.url.trimEnd('/') } }.distinct()
    companion object { fun fromJson(text: String): HearthConfig { val root = JSONObject(text); val p = root.getJSONObject("project"); val a = root.optJSONObject("auth") ?: JSONObject(); val d = root.optJSONObject("database") ?: JSONObject(); val nodesJson = root.getJSONObject("cluster").getJSONArray("nodes"); val nodes = (0 until nodesJson.length()).map { i -> val n = nodesJson.getJSONObject(i); val e = n.getJSONArray("endpoints"); HearthNode(n.getString("id"), n.optString("role", "replica"), (0 until e.length()).map { j -> val x = e.getJSONObject(j); HearthEndpoint(x.getString("type"), x.optString("url"), x.optInt("priority", 5), x.optBoolean("enabled", true)) }) }; return HearthConfig(p.getString("id"), p.getString("namespace"), a.optString("apiKey"), a.optString("keyHeader", "X-Hearth-Key"), a.optString("tokenHeader", "X-Hearth-Auth"), nodes, d.optString("basePath", "/api/db"), d.optLong("pollIntervalMs", 2000)) } }
}

class HearthException(val status: Int, message: String) : IOException("Hearth $status: $message")

class HearthDB private constructor(private val config: HearthConfig, private val client: OkHttpClient, private var base: String) {
    private val json = "application/json".toMediaType()
    companion object {
        suspend fun open(config: HearthConfig): HearthDB = withContext(Dispatchers.IO) {
            val http = OkHttpClient.Builder().connectTimeout(1500, TimeUnit.MILLISECONDS).readTimeout(10, TimeUnit.SECONDS).build()
            var last: Exception? = null
            for (endpoint in config.endpoints()) try { http.newCall(Request.Builder().url(endpoint + "/api/project/me").header(config.keyHeader, config.apiKey).build()).execute().use { if (!it.isSuccessful) throw HearthException(it.code, it.body?.string().orEmpty()) }; return@withContext HearthDB(config, http, endpoint) } catch (e: Exception) { last = e }
            throw IOException("No Hearth node reachable", last)
        }
    }
    fun collection(name: String) = HearthCollection(this, "${config.namespace}__$name")
    internal suspend fun request(method: String, path: String, body: JSONObject? = null): String = withContext(Dispatchers.IO) {
        val requestBody = body?.toString()?.toRequestBody(json)
        client.newCall(Request.Builder().url(base + config.basePath + path).header(config.keyHeader, config.apiKey).method(method, requestBody).build()).execute().use { r -> val text = r.body?.string().orEmpty(); if (!r.isSuccessful) throw HearthException(r.code, text); text }
    }
}

class HearthCollection internal constructor(private val db: HearthDB, private val name: String) {
    suspend fun insert(document: JSONObject): String = JSONObject(db.request("POST", "/$name", document)).getString("id")
    suspend fun get(id: String): JSONObject? = try { JSONObject(db.request("GET", "/$name/$id")) } catch (e: HearthException) { if (e.status == 404) null else throw e }
    suspend fun list(where: String? = null, sort: String? = null, limit: Int? = null): List<JSONObject> { val q = listOfNotNull(where?.let { "where=$it" }, sort?.let { "sort=$it" }, limit?.let { "limit=$it" }).joinToString("&"); val array = JSONArray(db.request("GET", "/$name" + if (q.isBlank()) "" else "?$q")); return (0 until array.length()).map { array.getJSONObject(it) } }
    suspend fun update(id: String, document: JSONObject): Boolean = try { db.request("PUT", "/$name/$id", document); true } catch (e: HearthException) { if (e.status == 404) false else throw e }
    suspend fun delete(id: String): Boolean = try { db.request("DELETE", "/$name/$id"); true } catch (e: HearthException) { if (e.status == 404) false else throw e }
    fun observe(intervalMs: Long = 2000): Flow<List<JSONObject>> = flow { while (true) { emit(list()); delay(intervalMs) } }.distinctUntilChanged { a, b -> a.map(JSONObject::toString) == b.map(JSONObject::toString) }.flowOn(Dispatchers.IO)
}
