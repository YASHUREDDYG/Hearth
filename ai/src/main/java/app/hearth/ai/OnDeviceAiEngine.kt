package app.hearth.ai

import android.content.Context
import app.hearth.core.model.*
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject

class OnDeviceAiEngine(private val context: Context) {
    data class ModelSpec(val id: String, val name: String, val parameters: String, val bytes: Long, val sha: String, val url: String)
    val specs = listOf(
        ModelSpec("smollm2-135m", "SmolLM2 135M", "135M", MODEL_SIZE, SHA, MODEL_URL),
        ModelSpec("smollm2-360m", "SmolLM2 360M", "360M", 373719040L, "8e2834da211b439751af968ed650febdde5a8cb8d88bc6c1a3059f049caa5c2e", "https://huggingface.co/litert-community/SmolLM2-360M-Instruct/resolve/327625a06971d1333da38549f7680e30ced80a6e/SmolLM2_360M_instruct.litertlm"),
        ModelSpec("qwen2-0-5b", "Qwen2 0.5B Instruct", "0.5B", 647377840L, "0f01cc004b8eb62b92ba6be85ed05a248ba0d2f78af94c4949b313eccfb4c157", "https://huggingface.co/litert-community/Qwen2-0.5B-Instruct/resolve/6412f2b6afabca3cc299dcac80740dc856ef298d/Qwen2_0.5B_Instruct.litertlm"),
    )
    val modelDirectory = File(context.filesDir, "HEARTH/AI").apply { check(isDirectory || mkdirs()) }
    private fun file(id: String) = File(modelDirectory, "$id.litertlm")
    init {
        val old = File(context.filesDir, "SmolLM2-135M.litertlm")
        if (old.isFile && !file("smollm2-135m").exists()) check(old.renameTo(file("smollm2-135m")))
    }
    private fun info(spec: ModelSpec) = AiModelInfo(spec.id, spec.name, spec.parameters, file(spec.id).isFile)
    private val selectionFile = File(modelDirectory, "selected.txt")
    private val selected = MutableStateFlow(run {
        val storedId = runCatching { selectionFile.readText().trim() }.getOrNull()
        val stored = specs.find { it.id == storedId && file(it.id).isFile }
        val installed = specs.firstOrNull { file(it.id).isFile }
        info(stored ?: installed ?: specs.first { it.id == "smollm2-135m" })
    })
    val activeModel = selected.asStateFlow()
    private val catalog = MutableStateFlow(specs.map(::info))
    val availableModels = catalog.asStateFlow()
    val downloadingId = MutableStateFlow<String?>(null)
    val downloadError = MutableStateFlow<String?>(null)
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    fun requestDownload(id: String) {
        require(specs.any { it.id == id }) { "Unknown model" }
        scope.launch { try { downloadModel(id).collect {} } catch (e: Exception) { downloadError.value = e.message } }
    }
    @Volatile var serviceAction: ((String) -> String)? = null

    private val history = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatHistory = history.asStateFlow()
    private val downloading = AtomicBoolean(false)
    private val generating = AtomicBoolean(false)
    private val memory = MemoryEngine(context)
    private val networkPreferences = context.getSharedPreferences("hearth_ai_network", Context.MODE_PRIVATE)
    private val _networkEnabled = MutableStateFlow(networkPreferences?.getBoolean("enabled", false) ?: false)
    val networkEnabled: StateFlow<Boolean> = _networkEnabled.asStateFlow()
    private val _internetKnowledgeEnabled = MutableStateFlow(networkPreferences?.getBoolean("internet_knowledge", true) ?: true)
    val downloadProgress = MutableStateFlow<Float?>(null)

    @Synchronized
    fun selectModel(id: String) {
        val spec = specs.find { it.id == id } ?: return
        check(!generating.get()) { "Wait for the current answer before switching models" }
        selectionFile.writeText(id)
        selected.value = info(spec)
        clearChat()
    }

    fun downloadModel(id: String) = flow {
        val spec = specs.first { it.id == id }
        val modelFile = file(id)
        if (modelFile.exists() || !downloading.compareAndSet(false, true)) return@flow
        val tmp = File(modelDirectory, "$id.download")
        try {
            downloadingId.value = id
            downloadError.value = null
            check(modelDirectory.usableSpace > spec.bytes + 64 * 1024 * 1024) { "Insufficient phone storage for this model" }
            downloadProgress.value = 0f
            val connection = (URL(spec.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 60000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Hearth/1.0 model-downloader")
            }
            val hash = MessageDigest.getInstance("SHA-256")
            var count = if (tmp.isFile) tmp.length() else 0L
            if (count > spec.bytes) { tmp.delete(); count = 0L }
            if (count > 0L) {
                tmp.inputStream().use { input ->
                    val buffer = ByteArray(65536)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        hash.update(buffer, 0, n)
                    }
                }
                connection.setRequestProperty("Range", "bytes=$count-")
            }
            val responseCode = connection.responseCode
            if (count > 0L && responseCode != HttpURLConnection.HTTP_PARTIAL) {
                tmp.delete()
                count = 0L
                hash.reset()
            }
            connection.inputStream.use { input ->
                FileOutputStream(tmp, count > 0L).use { output ->
                    val bytes = ByteArray(65536)
                    while (true) {
                        val n = input.read(bytes)
                        if (n < 0) break
                        count += n
                        check(count <= spec.bytes)
                        hash.update(bytes, 0, n)
                        output.write(bytes, 0, n)
                        downloadProgress.value = count.toFloat() / spec.bytes
                    }
                }
            }
            connection.disconnect()
            check(count == spec.bytes && hash.digest().joinToString("") { "%02x".format(it) } == spec.sha) { "Model download failed verification" }
            check(tmp.renameTo(modelFile)) { "Could not save model" }
            catalog.value = specs.map(::info)
            if (selected.value.id == id) selected.value = info(spec)
            emit(1f)
        } finally {
            tmp.delete()
            downloadProgress.value = null
            downloadingId.value = null
            downloading.set(false)
        }
    }.flowOn(Dispatchers.IO)

    fun generate(prompt: String, prior: List<AiChatMessage> = emptyList()): String {
        val normalizedPrompt = prompt.trim().lowercase()
        val multiplication = Regex("(?:what is )?(\\d{1,9})\\s*(?:x|×|multiplied by)\\s*(\\d{1,9})").find(normalizedPrompt)
        if (multiplication != null) {
            val left = multiplication.groupValues[1].toLong()
            val right = multiplication.groupValues[2].toLong()
            return "${left * right}."
        }
        val command = when (prompt.trim().lowercase()) {
            "/status", "check hearth status", "what is the server status" -> "/status"
            "/services", "list hearth services", "what services are available" -> "/services"
            "/service-status", "show all server status", "show app servers" -> "/service-status"
            "/telemetry", "show telemetry", "show device health", "battery status" -> "/telemetry"
            "/diagnostics", "run diagnostics", "diagnose hearth" -> "/diagnostics"
            "/database", "show database status", "list database collections" -> "/database"
            "/projects", "list hearthdb projects", "show database projects" -> "/projects"
            "/db-changes", "show database changes", "show recent database changes" -> "/db-changes"
            "/website", "show website status", "is the website running" -> "/website"
            "/privileges", "show permissions", "show privilege status", "is root available" -> "/privileges"
            "/start-server", "start hearth server" -> "/start-server"
            "/stop-server", "stop hearth server" -> "/stop-server"
            "/backup", "create a backup", "back up hearth" -> "/backup"
            "/stop-site", "stop website sharing" -> "/stop-site"
            "/start-ssh", "start ssh server" -> "/start-ssh"
            "/stop-ssh", "stop ssh server" -> "/stop-ssh"
            "/start-alpine", "start alpine" -> "/start-alpine"
            "/stop-alpine", "stop alpine" -> "/stop-alpine"
            "/start-tunnel", "start tunnel" -> "/start-tunnel"
            "/stop-tunnel", "stop tunnel" -> "/stop-tunnel"
            else -> null
        }
        if (command != null) return serviceAction?.invoke(command) ?: error("Start the Hearth server to use service actions.")
        val enrichedPrompt = enrichWithInternetKnowledge(prompt)
        if (_networkEnabled.value) return generateRemote(enrichedPrompt, prior)
        val modelFile = file(selected.value.id)
        check(modelFile.isFile) { "Download the selected model in the AI screen first." }
        require(prompt.isNotBlank() && prompt.length <= 2000) { "Enter up to 2,000 characters." }
        check(generating.compareAndSet(false, true)) { "The model is answering another request." }
        try {
                Engine(EngineConfig(modelPath = modelFile.absolutePath, backend = Backend.CPU(), maxNumTokens = 256, cacheDir = context.cacheDir.absolutePath)).use { engine ->
                engine.initialize()
                val messages = prior.map {
                    when (it.role) {
                        AiRole.USER -> com.google.ai.edge.litertlm.Message.user(it.text)
                        AiRole.ASSISTANT -> com.google.ai.edge.litertlm.Message.model(it.text)
                        else -> throw IllegalArgumentException("Unsupported message role")
                    }
                }
                val conversationConfig = com.google.ai.edge.litertlm.ConversationConfig(
                    systemInstruction = com.google.ai.edge.litertlm.Contents.of(
                        "You are Hearth Assistant. Answer the user's question directly and accurately. " +
                            "You may explain Hearth status and local server administration. " +
                            "Never claim that an action ran unless the command result confirms it."
                    ),
                    initialMessages = messages,
                    samplerConfig = com.google.ai.edge.litertlm.SamplerConfig(
                        topK = 40,
                        topP = 0.9,
                        temperature = 0.2,
                        seed = 7
                    )
                )
                engine.createConversation(conversationConfig).use { return it.sendMessage(enrichedPrompt).toString() }
            }
        } finally { generating.set(false) }
    }

    fun configureNetwork(enabled: Boolean, endpoint: String, apiKey: String, model: String, internetKnowledge: Boolean = _internetKnowledgeEnabled.value) {
        val normalizedEndpoint = endpoint.trim().removeSuffix("/")
        require(normalizedEndpoint.startsWith("https://") || normalizedEndpoint.startsWith("http://")) { "Network endpoint must use http or https." }
        require(model.isNotBlank() && model.length <= 128) { "Enter a valid remote model name." }
        networkPreferences?.edit()?.putBoolean("enabled", enabled)?.putString("endpoint", normalizedEndpoint)
            ?.putString("api_key", apiKey)?.putString("model", model)?.putBoolean("internet_knowledge", internetKnowledge)?.apply()
        _networkEnabled.value = enabled
        _internetKnowledgeEnabled.value = internetKnowledge
    }

    fun networkConfig(): JSONObject = JSONObject().apply {
        put("enabled", _networkEnabled.value)
        put("endpoint", networkPreferences?.getString("endpoint", "") ?: "")
        put("model", networkPreferences?.getString("model", "") ?: "")
        put("internetKnowledge", _internetKnowledgeEnabled.value)
        put("configured", !networkPreferences?.getString("endpoint", "").isNullOrBlank())
    }

    private fun enrichWithInternetKnowledge(prompt: String): String {
        if (!_internetKnowledgeEnabled.value || prompt.length < 3 || prompt.startsWith("/")) return prompt
        val knowledge = runCatching {
            val query = URLEncoder.encode(prompt.take(240), Charsets.UTF_8.name())
            val connection = (URL("https://api.duckduckgo.com/?q=$query&format=json&no_html=1&skip_disambig=1").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 8000
                setRequestProperty("User-Agent", "Hearth/1.0 knowledge")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            val json = JSONObject(body)
            val snippets = mutableListOf<String>()
            json.optString("AbstractText").takeIf { it.isNotBlank() }?.let { snippets += it }
            fun collect(items: JSONArray?) {
                if (items == null || snippets.size >= 4) return
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    item.optString("Text").takeIf { it.isNotBlank() }?.let { snippets += it }
                    collect(item.optJSONArray("Topics"))
                    if (snippets.size >= 4) break
                }
            }
            collect(json.optJSONArray("RelatedTopics"))
            snippets.joinToString("\n- ") { it.take(700) }.takeIf { it.isNotBlank() }
        }.getOrNull()
        return if (knowledge.isNullOrBlank()) prompt else "Use this current web context when it is relevant:\n- $knowledge\n\nUser question: $prompt"
    }

    private fun generateRemote(prompt: String, prior: List<AiChatMessage>): String {
        val endpoint = networkPreferences?.getString("endpoint", "")?.trim().orEmpty()
        val apiKey = networkPreferences?.getString("api_key", "")?.trim().orEmpty()
        val model = networkPreferences?.getString("model", "")?.trim().orEmpty()
        require(endpoint.isNotBlank() && model.isNotBlank()) { "Configure a remote AI endpoint and model first." }
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", "You are Hearth Assistant. Use supplied context, distinguish facts from assumptions, and never claim an action ran without confirmation."))
            prior.takeLast(6).forEach { put(JSONObject().put("role", if (it.role == AiRole.USER) "user" else "assistant").put("content", it.text)) }
            put(JSONObject().put("role", "user").put("content", prompt))
        }
        val body = JSONObject().put("model", model).put("messages", messages).put("temperature", 0.2).put("stream", false).toString()
        val connection = (URL(if (endpoint.endsWith("/chat/completions")) endpoint else "$endpoint/v1/chat/completions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (apiKey.isNotBlank()) setRequestProperty("Authorization", "Bearer $apiKey")
        }
        return try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val response = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(connection.responseCode in 200..299) { "Remote AI request failed (${connection.responseCode})" }
            JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
        } finally { connection.disconnect() }
    }

    init { history.value = memory.load() }

    fun sendChatMessage(prompt: String) = flow {
        val answer = generate(prompt, history.value.takeLast(4))
        history.value += AiChatMessage(role = AiRole.USER, text = prompt)
        history.value += AiChatMessage(role = AiRole.ASSISTANT, text = answer)
        memory.save(history.value)
        emit(answer)
    }.flowOn(Dispatchers.IO)

    fun clearChat() { history.value = emptyList(); memory.clear() }

    companion object {
        private const val MODEL_SIZE = 142819328L
        private const val SHA = "ccdc5c85735743f081b7d44ca309cab569f76c0f2f0e8e163449a63721969c37"
        private const val MODEL_URL = "https://huggingface.co/litert-community/SmolLM2-135M-Instruct/resolve/f7e76881373410af03873a1d92e939495ba98f7b/SmolLM2_135M_Instruct.litertlm"
    }
}
