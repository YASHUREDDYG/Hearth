package app.hearth.server.http

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.db.HearthDatabaseManager
import app.hearth.server.shell.RealShellEngine
import app.hearth.server.projects.HearthProject
import app.hearth.server.projects.HearthProjectManager
import app.hearth.server.ai.AiEngineeringReview
import app.hearth.core.privilege.PrivilegeManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HearthHttpServer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val telemetryManager: HardwareTelemetryManager,
    private val shellEngine: RealShellEngine,
    val databaseManager: HearthDatabaseManager,
    private val ai: app.hearth.ai.OnDeviceAiEngine = app.hearth.ai.OnDeviceAiEngine(context),
    siteHost: app.hearth.server.manager.FolderSite? = null,
    snapshots: app.hearth.server.manager.SnapshotManager? = null,
    private val privilegeManager: PrivilegeManager = PrivilegeManager(context, app.hearth.core.root.RootShellManager()),
    private val sshServer: app.hearth.server.manager.SshSftpServerManager? = null,
    private val alpine: app.hearth.server.manager.ProotAlpineManager? = null,
    private val tunnels: app.hearth.server.manager.TunnelManager? = null,
    private val projects: HearthProjectManager? = null
) {
    private val engineeringReview = AiEngineeringReview()
    private val site by lazy { siteHost ?: app.hearth.server.manager.FolderSite(context) }

    private val actionSnapshots by lazy { snapshots ?: app.hearth.server.manager.SnapshotManager(context) }

    init {
        ai.serviceAction = { action ->
            when (action) {
                "/status" -> "Hearth server " + (if (isRunning) "running" else "stopped") +
                    " on port " + port + ". Website: " + site.status.value +
                    ". Selected AI: " + ai.activeModel.value.name
                "/services", "/service-status" -> "Services: dashboard=${if (isRunning) "running" else "stopped"}, website=${site.status.value}, " +
                    "ssh=${if (sshServer?.sshStatus?.value?.isRunning == true) "running" else "unavailable"}, " +
                    "alpine=${if (alpine?.alpineStatus?.value?.isRunning == true) "running" else "unavailable"}, " +
                    "tunnel=${if (tunnels?.tunnelStatus?.value?.isActive == true) "running" else "unavailable"}. " +
                    "Only services with an installed runtime can be started; no action is reported as successful otherwise."
                "/privileges" -> privilegeManager.summary()
                "/telemetry" -> {
                    val t = telemetryManager.getLatestTelemetry()
                    "Battery ${if (t.batteryLevel in 0..100) "${t.batteryLevel}%" else "unavailable"}, " +
                        "temperature ${if (t.temperatureCelsius >= 0) "${t.temperatureCelsius}°C" else "unavailable"}, " +
                        "uptime ${t.uptimeMs / 60000} min, " +
                        "RAM ${t.ramAvailableBytes / (1024 * 1024)} MB available, " +
                        "storage ${t.usableStorageBytes / (1024 * 1024)} MB available, IP ${t.deviceIp}."
                }
                "/diagnostics" -> "Diagnostics available: server=${if (isRunning) "running" else "stopped"}, " +
                    "root=${if (shellEngine.isRootAccessGranted()) "granted" else "not granted"}, " +
                    "website=${site.status.value}. Use the Terminal screen for an allow-listed command check."
                "/address" -> {
                    val ip = telemetryManager.getLatestTelemetry().deviceIp
                    when {
                        !isRunning -> "The server is stopped. Start it on Home to get the dashboard address."
                        ip.startsWith("127.") || !android.util.Patterns.IP_ADDRESS.matcher(ip).matches() ->
                            "No local network address available. Connect to Wi-Fi and check Home."
                        else -> "Open http://$ip:$port on the same Wi-Fi. Reveal the session PIN on Home."
                    }
                }
                "/snapshots" -> {
                    val copies = actionSnapshots.snapshots.value
                    "Snapshots: ${copies.size}. " + (copies.maxByOrNull { it.timestampMillis }?.let {
                        "Latest: ${it.name} · ${it.status} · ${it.sizeBytes} bytes."
                    } ?: "Create one in Tools → Vault → Snapshots.")
                }
                "/database" -> {
                    val counts = databaseManager.documentCounts()
                    val total = counts.values.sum()
                    val readable = counts.keys.take(20).associateWith { databaseManager.getCollection(it).size }
                    val details = readable.entries.joinToString { (name, loaded) ->
                        val stored = counts.getValue(name)
                        if (loaded == stored) "$name ($stored)" else "$name ($stored stored, $loaded readable)"
                    }
                    "Hearth DB: ${counts.size} collection${if (counts.size == 1) "" else "s"}, " +
                        "$total stored document${if (total == 1) "" else "s"}. " +
                        details.ifEmpty { "Open Hearth DB → Add document to get started." } +
                        if (counts.size > 20) " … Open Vault for the full list." else ""
                }
                "/projects" -> "HearthDB projects: ${(projects?.list()?.joinToString(", ") { "${it.name} (${it.namespace})" } ?: "").ifBlank { "none" }}."
                "/db-changes" -> "Database change feed currently contains ${databaseManager.changesSince(0).size} recent local changes."
                "/website" -> "Website sharing is ${site.status.value}."
                "/start-server", "/stop-server" -> {
                    val enable = action == "/start-server"
                    if (isRunning == enable) {
                        if (enable) "Hearth is already running on port $port." else "Hearth is already stopped."
                    } else {
                        if (enable) app.hearth.server.service.HearthServerService.startService(context)
                        else app.hearth.server.service.HearthServerService.stopService(context)
                        val confirmed = runBlocking {
                            kotlinx.coroutines.withTimeoutOrNull(8000) {
                                app.hearth.server.state.HearthServerState.serverState.first { it.isRunning == enable }
                            }
                        }
                        when {
                            confirmed == null || isRunning != enable -> "No confirmation received. Check Home → Network diagnostics."
                            enable -> "Hearth server started on port $port."
                            else -> "Hearth server stopped."
                        }
                    }
                }
                "/backup" -> {
                    val snapshot = actionSnapshots.createSnapshot()
                    "Snapshot ${snapshot.name}: ${snapshot.status} (${snapshot.sizeBytes} bytes)."
                }
                "/stop-site" -> { site.unshare(); "Website sharing stopped." }
                "/start-ssh" -> requestTermuxRuntime("ssh", true)
                "/stop-ssh" -> requestTermuxRuntime("ssh", false)
                "/start-alpine" -> requestTermuxRuntime("alpine", true)
                "/stop-alpine" -> requestTermuxRuntime("alpine", false)
                "/start-tunnel" -> requestTermuxRuntime("cloudflare", true)
                "/stop-tunnel" -> requestTermuxRuntime("cloudflare", false)
                else -> throw IllegalArgumentException("Unknown action")
            }
        }
    }

    @SuppressLint("SdCardPath") // Termux requires this fixed executable path in RUN_COMMAND intents.
    private fun requestTermuxRuntime(service: String, start: Boolean): String {
        val permission = "com.termux.permission.RUN_COMMAND"
        if (context.packageManager.getLaunchIntentForPackage("com.termux") == null) {
            return "${service.capitalize(Locale.US)} runtime unavailable. Install Termux first."
        }
        if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            return "${service.capitalize(Locale.US)} runtime is blocked. Grant Hearth the Termux Run Command permission in App info."
        }
        val command = if (start) when (service) {
            "ssh" -> "pkg install -y openssh; ssh-keygen -A; exec sshd -D -e -p 8022 -o PasswordAuthentication=no -o AllowTcpForwarding=no"
            "alpine" -> "pkg install -y proot-distro; proot-distro install alpine || true; exec proot-distro login alpine -- /bin/sh"
            "cloudflare" -> "pkg install -y cloudflared; exec cloudflared tunnel --url http://127.0.0.1:8088"
            else -> return "Unknown runtime."
        } else when (service) {
            "ssh" -> "pkill -f -- 'sshd -D -e -p 8022' || true"
            "alpine" -> "pkill -f -- 'proot-distro login alpine' || true"
            "cloudflare" -> "pkill -f -- 'cloudflared tunnel' || true"
            else -> return "Unknown runtime."
        }
        val intent = Intent("com.termux.RUN_COMMAND")
            .setClassName("com.termux", "com.termux.app.RunCommandService")
            .putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            .putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-ec", command))
            .putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            .putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
        return try {
            context.startService(intent)
            if (start) "${service.capitalize(Locale.US)} runtime start requested in Termux." else "${service.capitalize(Locale.US)} runtime stop requested in Termux."
        } catch (e: Exception) {
            "${service.capitalize(Locale.US)} runtime could not be started: ${e.message ?: "Termux rejected the request"}."
        }
    }

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var executor: ExecutorService? = null

    @Volatile
    private var acceptorThread: Thread? = null

    @Volatile
    var sessionToken: String = generateSecureToken()
        private set

    @Volatile
    var sessionPin: String = generatePin()
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    var port: Int = 8080
        private set

    private data class LoginAttemptWindow(
        val startedAtMillis: Long,
        val failedAttempts: Int
    )

    private val loginAttemptLock = Any()
    private val loginAttemptsByAddress = mutableMapOf<String, LoginAttemptWindow>()

    private fun generateSecureToken(): String {
        val random = SecureRandom()
        val bytes = ByteArray(32) // 256 bits
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun generatePin(): String {
        val random = SecureRandom()
        val pinInt = 100000 + random.nextInt(900000)
        return pinInt.toString()
    }

    fun start(): Boolean {
        if (isRunning) return true

        sessionToken = generateSecureToken()
        sessionPin = generatePin()

        val portsToTry = listOf(8080, 8081, 8888, 9090)
        val bound = bindServerSocket(portsToTry)
        if (bound == null) {
            isRunning = false
            return false
        }

        val (boundSocket, boundPort) = bound
        this.serverSocket = boundSocket
        this.port = boundPort
        val threadPool = Executors.newFixedThreadPool(16)
        this.executor = threadPool
        this.isRunning = true

        val thread = Thread {
            while (isRunning && !boundSocket.isClosed) {
                try {
                    val clientSocket = boundSocket.accept()
                    threadPool.execute {
                        handleClientSocket(clientSocket)
                    }
                } catch (_: Exception) {
                    if (!isRunning || boundSocket.isClosed) break
                }
            }
        }.apply {
            isDaemon = true
            name = "HearthServerSocketAcceptor"
            start()
        }
        this.acceptorThread = thread

        return true
    }

    private fun bindServerSocket(ports: List<Int>): Pair<ServerSocket, Int>? {
        for (p in ports) {
            try {
                val ss = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(null as java.net.InetAddress?, p), 50)
                }
                return Pair(ss, p)
            } catch (_: Exception) {
                continue
            }
        }
        return null
    }

    fun stop() {
        try {
            isRunning = false

            try {
                serverSocket?.close()
            } catch (_: Exception) {}
            serverSocket = null

            try {
                executor?.shutdownNow()
            } catch (_: Exception) {}
            executor = null

            acceptorThread = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun handleClientSocket(socket: Socket) {
        try {
            socket.soTimeout = 70000
            val input = socket.getInputStream()
            val output = socket.getOutputStream()

            val remoteAddress = socket.inetAddress?.hostAddress ?: "unknown"
            val request = parseHttpRequest(input, remoteAddress)
            if (request != null) {
                val response = routeRequest(request)
                sendHttpResponse(output, response)
            }
        } catch (_: Exception) {
        } finally {
            try {
                socket.close()
            } catch (_: Exception) {}
        }
    }

    private data class HttpRequest(
        val method: String,
        val path: String,
        val query: String?,
        val headers: Map<String, String>,
        val body: String,
        val remoteAddress: String
    )

    private data class HttpResponse(
        val statusCode: Int,
        val statusText: String,
        val contentType: String,
        val bodyBytes: ByteArray,
        val streamWriter: ((OutputStream) -> Unit)? = null
    )

    private fun HttpRequest.hasJsonContentType(): Boolean =
        headers["content-type"]?.substringBefore(';')?.trim()?.equals("application/json", ignoreCase = true) == true

    private fun parseHttpRequest(input: InputStream, remoteAddress: String): HttpRequest? {
        val headerBaos = ByteArrayOutputStream()
        var b: Int
        while (true) {
            b = input.read()
            if (b == -1) break
            headerBaos.write(b)
            val arr = headerBaos.toByteArray()
            val len = arr.size
            if (len >= 4 && arr[len - 4] == 13.toByte() && arr[len - 3] == 10.toByte() &&
                arr[len - 2] == 13.toByte() && arr[len - 1] == 10.toByte()) {
                break
            }
            if (len >= 2 && arr[len - 2] == 10.toByte() && arr[len - 1] == 10.toByte()) {
                break
            }
            if (len > 16384) return null
        }

        val headerText = headerBaos.toString("UTF-8")
        val lines = headerText.split("\r\n").flatMap { it.split("\n") }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return null

        val requestLine = lines[0]
        val parts = requestLine.split(" ")
        if (parts.size < 2) return null

        val method = parts[0].uppercase(Locale.US)
        val fullUri = parts[1]

        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val line = lines[i]
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().lowercase(Locale.US)
                val valStr = line.substring(idx + 1).trim()
                headers[key] = valStr
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
        if (contentLength !in 0..1_048_576) return null
        val bodyBytes = if (contentLength > 0) {
            val buf = ByteArray(contentLength)
            var totalRead = 0
            while (totalRead < contentLength) {
                val read = input.read(buf, totalRead, contentLength - totalRead)
                if (read == -1) break
                totalRead += read
            }
            buf.copyOf(totalRead)
        } else {
            ByteArray(0)
        }

        val uriParts = fullUri.split("?", limit = 2)
        val path = uriParts[0]
        val query = if (uriParts.size > 1) uriParts[1] else null

        return HttpRequest(
            method = method,
            path = path,
            query = query,
            headers = headers,
            body = String(bodyBytes, Charsets.UTF_8),
            remoteAddress = remoteAddress
        )
    }

    private fun routeRequest(request: HttpRequest): HttpResponse {
        if (request.method == "OPTIONS") {
            return HttpResponse(
                statusCode = 204,
                statusText = "No Content",
                contentType = "text/plain",
                bodyBytes = ByteArray(0)
            )
        }

        val path = request.path
        if (path.startsWith("/api/") || path.startsWith("/v1/")) {
            return handleApiRequest(request)
        }

        return handleStaticAssetRequest(request)
    }

    private fun handleApiRequest(request: HttpRequest): HttpResponse {
        val path = request.path

        if (path == "/api/login" || path == "/api/login/") {
            return handleLogin(request)
        }

        val suppliedKey = request.headers["x-hearth-key"]?.trim().orEmpty()
        val project = if (suppliedKey.isNotBlank()) projects?.authenticate(suppliedKey) else null
        if (project != null) return handleProjectRequest(request, project)
        if (suppliedKey.isNotBlank()) recordFailedLogin(request.remoteAddress)

        val authHeader = request.headers["x-hearth-auth"] ?: request.headers["authorization"]
        val authHeaderClean = authHeader?.removePrefix("Bearer ")?.trim()
        // The PIN is only accepted by /api/login. Keep it out of URLs and API headers.
        val isValidToken = authHeaderClean?.let {
            MessageDigest.isEqual(it.toByteArray(Charsets.UTF_8), sessionToken.toByteArray(Charsets.UTF_8))
        } ?: false

        if (!isValidToken) {
            val json = """{"error": "Unauthorized", "message": "Missing or invalid X-Hearth-Auth session token"}"""
            return jsonResponse(401, "Unauthorized", json)
        }

        if (path == "/api/projects" || path == "/api/projects/") return handleProjects(request)
        if (path.startsWith("/api/projects/") && path.endsWith("/rotate")) return handleProjectRotate(request)
        if (path.startsWith("/api/projects/")) return handleProjectDelete(request)

        return when {
            path == "/api/status" || path == "/api/status/" -> handleStatus(request)
            path == "/api/terminal/exec" || path == "/api/terminal/exec/" -> handleTerminalExec(request)
            path == "/api/spaces" || path == "/api/spaces/" -> handleSpaces(request)
            path == "/api/ai/models" -> handleModels(request)
            path == "/api/ai/network" -> handleAiNetwork(request)
            path == "/api/ai/chat" || path == "/api/ai/chat/" -> handleAiChat(request)
            path == "/api/ai/engineering/review" && request.method == "POST" -> handleEngineeringReview(request)
            path == "/api/website" -> handleWebsite(request)
            path == "/v1/chat/completions" -> handleCompletion(request)
            path == "/v1/models" && request.method == "GET" -> jsonResponse(200, "OK", JSONObject()
                .put("object", "list").put("data", JSONArray().apply {
                    if (ai.activeModel.value.isDownloaded) put(JSONObject().put("id", ai.activeModel.value.id).put("object", "model").put("owned_by", "local"))
                }).toString())
            path == "/api/db/_replicate" && request.method == "POST" -> handleReplication(request)
            path.startsWith("/api/db") -> handleDb(request)
            else -> jsonResponse(404, "Not Found", """{"error":"Endpoint not found"}""")
        }
    }

    private fun handleProjectRequest(request: HttpRequest, project: HearthProject): HttpResponse {
        val manager = projects ?: return jsonResponse(503, "Unavailable", """{"error":"Project database unavailable"}""")
        val path = request.path
        if (path == "/api/project/me" || path == "/api/project/me/") {
            return if (request.method == "GET") jsonResponse(200, "OK", JSONObject()
                .put("id", project.id).put("name", project.name).put("namespace", project.namespace).toString())
            else jsonResponse(405, "Method Not Allowed", "{}")
        }
        if (!path.startsWith("/api/db")) return jsonResponse(403, "Forbidden", """{"error":"Project key is limited to its database"}""")
        val raw = path.removePrefix("/api/db").removePrefix("/")
        val segments = if (raw.isBlank()) emptyList() else raw.split("/")
        if (segments.size == 1 && segments[0] == "_changes" && request.method == "GET") return sseResponse(request, project.namespace)
        if (segments.size == 2 && segments[0] == "_changes" && segments[1] == "stream" && request.method == "GET") return sseResponse(request, project.namespace)
        if (segments.any { !it.matches(Regex("[A-Za-z0-9_-]{1,64}")) }) return jsonResponse(400, "Bad Request", """{"error":"Invalid collection or document id"}""")
        if (segments.isNotEmpty() && !manager.isCollectionAllowed(project, segments.first())) return jsonResponse(403, "Forbidden", """{"error":"Collection is outside this project namespace"}""")
        if (segments.isEmpty() && request.method == "GET") {
            val allowed = databaseManager.getCollections().filter { manager.isCollectionAllowed(project, it) }
            return jsonResponse(200, "OK", JSONObject().put("collections", JSONArray(allowed))
                .put("totalDocuments", allowed.sumOf { databaseManager.getCollection(it).size }).toString())
        }
        return handleDb(request)
    }

    private fun handleProjects(request: HttpRequest): HttpResponse {
        val manager = projects ?: return jsonResponse(503, "Unavailable", """{"error":"Project database unavailable"}""")
        return try {
            when (request.method) {
                "GET" -> jsonResponse(200, "OK", JSONArray(manager.list().map { JSONObject()
                    .put("id", it.id).put("name", it.name).put("namespace", it.namespace).put("createdAt", it.createdAt) }).toString())
                "POST" -> {
                    if (!request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
                    val body = JSONObject(request.body)
                    val created = manager.create(body.getString("name").trim(), body.getString("namespace").trim(),
                        body.optJSONArray("collections")?.let { a -> (0 until a.length()).map { i -> a.getString(i).trim() } } ?: emptyList())
                    jsonResponse(201, "Created", created.configJson)
                }
                else -> jsonResponse(405, "Method Not Allowed", "{}")
            }
        } catch (e: Exception) { jsonResponse(400, "Bad Request", JSONObject().put("error", e.message ?: "Invalid project").toString()) }
    }

    private fun handleProjectRotate(request: HttpRequest): HttpResponse {
        if (request.method != "POST") return jsonResponse(405, "Method Not Allowed", "{}")
        val manager = projects ?: return jsonResponse(503, "Unavailable", "{}")
        val id = request.path.removePrefix("/api/projects/").removeSuffix("/rotate").trimEnd('/')
        return runCatching { jsonResponse(200, "OK", manager.rotateKey(id).configJson) }
            .getOrElse { jsonResponse(404, "Not Found", JSONObject().put("error", it.message ?: "Project not found").toString()) }
    }

    private fun handleProjectDelete(request: HttpRequest): HttpResponse {
        if (request.method != "DELETE") return jsonResponse(405, "Method Not Allowed", "{}")
        val manager = projects ?: return jsonResponse(503, "Unavailable", "{}")
        val id = request.path.removePrefix("/api/projects/").trimEnd('/')
        return if (manager.delete(id)) jsonResponse(200, "OK", """{"success":true}""")
        else jsonResponse(404, "Not Found", """{"error":"Project not found"}""")
    }

    private fun handleReplication(request: HttpRequest): HttpResponse {
        if (!request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
        return runCatching {
            val body = JSONObject(request.body)
            val events = body.optJSONArray("changes") ?: JSONArray()
            jsonResponse(200, "OK", JSONObject().put("applied", databaseManager.applyReplicatedChanges(events)).toString())
        }.getOrElse { jsonResponse(400, "Bad Request", JSONObject().put("error", it.message ?: "Invalid change batch").toString()) }
    }

    private fun handleLogin(request: HttpRequest): HttpResponse {
        if (request.method != "POST") {
            return jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
        }
        if (!request.hasJsonContentType()) {
            return jsonResponse(415, "Unsupported Media Type", """{"error":"Content-Type must be application/json"}""")
        }

        if (isLoginRateLimited(request.remoteAddress)) {
            return jsonResponse(429, "Too Many Requests", """{"error":"Too many login attempts. Wait one minute and try again."}""")
        }

        val pinInput = try {
            JSONObject(request.body).optString("pin")
        } catch (_: Exception) {
            ""
        }

        val isValid = pinInput.matches(Regex("\\d{6}")) && pinInput == sessionPin

        return if (isValid) {
            synchronized(loginAttemptLock) { loginAttemptsByAddress.remove(request.remoteAddress) }
            val json = """
                {
                    "success": true,
                    "token": "$sessionToken",
                    "message": "Authenticated successfully"
                }
            """.trimIndent()
            jsonResponse(200, "OK", json)
        } else {
            recordFailedLogin(request.remoteAddress)
            val json = """
                {
                    "success": false,
                    "error": "Invalid 6-digit session PIN"
                }
            """.trimIndent()
            jsonResponse(401, "Unauthorized", json)
        }
    }

    private fun isLoginRateLimited(remoteAddress: String): Boolean = synchronized(loginAttemptLock) {
        val now = System.currentTimeMillis()
        val attempt = loginAttemptsByAddress[remoteAddress] ?: return@synchronized false
        if (now - attempt.startedAtMillis >= LOGIN_WINDOW_MILLIS) {
            loginAttemptsByAddress.remove(remoteAddress)
            false
        } else {
            attempt.failedAttempts >= MAX_LOGIN_FAILURES
        }
    }

    private fun recordFailedLogin(remoteAddress: String) = synchronized(loginAttemptLock) {
        val now = System.currentTimeMillis()
        val current = loginAttemptsByAddress[remoteAddress]
        if (current == null || now - current.startedAtMillis >= LOGIN_WINDOW_MILLIS) {
            loginAttemptsByAddress[remoteAddress] = LoginAttemptWindow(now, 1)
        } else {
            loginAttemptsByAddress[remoteAddress] = current.copy(failedAttempts = current.failedAttempts + 1)
        }
        if (loginAttemptsByAddress.size > MAX_TRACKED_LOGIN_ADDRESSES) {
            loginAttemptsByAddress.entries.removeAll { now - it.value.startedAtMillis >= LOGIN_WINDOW_MILLIS }
        }
    }

    private fun handleStatus(request: HttpRequest): HttpResponse {
        val telemetry = telemetryManager.getLatestTelemetry()
        val json = JSONObject().apply {
            put("batteryLevel", telemetry.batteryLevel)
            put("temperatureCelsius", telemetry.temperatureCelsius)
            put("usableStorageBytes", telemetry.usableStorageBytes)
            put("totalStorageBytes", telemetry.totalStorageBytes)
            put("ramAvailableBytes", telemetry.ramAvailableBytes)
            put("ramTotalBytes", telemetry.ramTotalBytes)
            put("uptimeMs", telemetry.uptimeMs)
            put("deviceIp", telemetry.deviceIp)
            put("isCharging", telemetry.isCharging)
            put("serverStatus", if (isRunning) "RUNNING" else "STOPPED")
        }.toString()
        return jsonResponse(200, "OK", json)
    }

    private fun handleTerminalExec(request: HttpRequest): HttpResponse {
        if (request.method != "POST") {
            return jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
        }
        if (!request.hasJsonContentType()) {
            return jsonResponse(415, "Unsupported Media Type", """{"error":"Content-Type must be application/json"}""")
        }

        val command = try {
            JSONObject(request.body).optString("command").trim()
        } catch (_: Exception) {
            ""
        }

        if (command.isEmpty()) {
            return jsonResponse(400, "Bad Request", """{"error":"Command cannot be empty"}""")
        }

        val result = runBlocking(Dispatchers.IO) {
            shellEngine.executeCommand(command)
        }

        val json = JSONObject().apply {
            put("command", result.command)
            put("exitCode", result.exitCode)
            put("stdout", result.stdout)
            put("stderr", result.stderr)
            put("output", result.output)
        }.toString()
        return jsonResponse(200, "OK", json)
    }

    private fun handleSpaces(request: HttpRequest): HttpResponse {
        // Only expose the HTTP service that actually owns this API. Other service
        // managers are not backed by runtimes in this build.
        val json = JSONObject().put("services", JSONArray().put(JSONObject().apply {
            put("id", "hearth-dashboard")
            put("name", "Hearth Dashboard & API")
            put("isRunning", isRunning)
            put("port", port)
            put("version", "Local")
        })).toString()
        return jsonResponse(200, "OK", json)
    }

    private fun handleModels(request: HttpRequest): HttpResponse {
        try {
            if (request.method == "POST") {
                if (!request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
                val body = JSONObject(request.body)
                val id = body.getString("id")
                require(ai.specs.any { it.id == id }) { "Unknown model" }
                when (body.getString("action")) {
                    "download" -> ai.requestDownload(id)
                    "select" -> ai.selectModel(id)
                    else -> throw IllegalArgumentException("Unknown action")
                }
            } else if (request.method != "GET") return jsonResponse(405, "Method Not Allowed", "{}")
            val models = JSONArray()
            ai.specs.forEach { spec ->
                models.put(JSONObject().put("id", spec.id).put("name", spec.name).put("bytes", spec.bytes)
                    .put("installed", ai.availableModels.value.first { it.id == spec.id }.isDownloaded))
            }
            return jsonResponse(200, "OK", JSONObject().put("models", models)
                .put("selected", ai.activeModel.value.id).put("downloading", ai.downloadingId.value ?: JSONObject.NULL)
                .put("progress", ai.downloadProgress.value ?: JSONObject.NULL)
                .put("error", ai.downloadError.value ?: JSONObject.NULL)
                .put("folder", ai.modelDirectory.absolutePath).toString())
        } catch (e: Exception) {
            return jsonResponse(400, "Bad Request", JSONObject().put("error", e.message).toString())
        }
    }

    private fun handleAiChat(request: HttpRequest): HttpResponse {
        if (request.method != "POST") return jsonResponse(405, "Method Not Allowed", "{}")
        if (!request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
        val prompt = runCatching { JSONObject(request.body).getString("prompt") }.getOrNull()
        if (prompt.isNullOrBlank() || prompt.length > 2000) return jsonResponse(400, "Bad Request", "{}")
        return try {
            val action = app.hearth.ai.HearthQuestions.action(prompt)
            val confirmation = JSONObject(request.body).optString("confirmed")
            if (action != null && confirmation != action.command) {
                return jsonResponse(200, "OK", JSONObject().put("confirm", action.command).put("label", action.label).toString())
            }
            val answer = ai.generate(prompt, confirmed = confirmation)
            jsonResponse(200, "OK", JSONObject().put("answer", answer).toString())
        } catch (e: Exception) {
            jsonResponse(503, "Unavailable", JSONObject().put("error", e.message).toString())
        }
    }

    private fun handleEngineeringReview(request: HttpRequest): HttpResponse {
        if (!request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
        return try {
            val patch = JSONObject(request.body).optString("patch")
            val result = engineeringReview.review(patch)
            val reviewerInstalled = ai.availableModels.value.any { it.id == "qwen25-coder-3b" && it.isDownloaded }
            val reviewerOutput = if (result.accepted && reviewerInstalled) {
                runCatching { ai.reviewPatch(patch) }.getOrElse { "{\"accepted\":false,\"findings\":[\"Independent reviewer failed: ${it.message}\"],\"risk\":\"high\"}" }
            } else null
            val reviewerAccepted = reviewerOutput?.let { runCatching { JSONObject(it).optBoolean("accepted", false) }.getOrDefault(false) } ?: false
            jsonResponse(200, "OK", JSONObject().apply {
                put("accepted", result.accepted && (!reviewerInstalled || reviewerAccepted))
                put("fingerprint", result.fingerprint)
                put("files", JSONArray(result.changedFiles))
                put("findings", JSONArray(result.findings))
                put("reviewerModel", if (reviewerInstalled) "qwen25-coder-3b" else JSONObject.NULL)
                put("review", reviewerOutput ?: "Reviewer model is not installed; static policy only.")
                put("next", if (result.accepted && (!reviewerInstalled || reviewerAccepted)) "Run the isolated build and tests, then request user approval." else "Repair findings and review the patch again.")
            }.toString())
        } catch (e: Exception) {
            jsonResponse(400, "Bad Request", JSONObject().put("error", e.message ?: "Invalid patch").toString())
        }
    }

    private fun handleAiNetwork(request: HttpRequest): HttpResponse {
        return try {
            if (request.method == "GET") return jsonResponse(200, "OK", ai.networkConfig().toString())
            if (request.method != "POST" || !request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
            val body = JSONObject(request.body)
            ai.configureNetwork(
                enabled = body.optBoolean("enabled", false),
                endpoint = body.getString("endpoint"),
                apiKey = body.optString("apiKey"),
                model = body.getString("model"),
                internetKnowledge = body.optBoolean("internetKnowledge", true)
            )
            jsonResponse(200, "OK", ai.networkConfig().toString())
        } catch (e: Exception) {
            jsonResponse(400, "Bad Request", JSONObject().put("error", e.message ?: "Invalid network AI configuration").toString())
        }
    }

    private fun handleWebsite(request: HttpRequest): HttpResponse {
        return try {
            when (request.method) {
                "GET" -> Unit
                "PUT" -> {
                    if (!request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
                    site.publish(JSONObject(request.body).getString("html"))
                }
                "DELETE" -> site.unshare()
                else -> return jsonResponse(405, "Method Not Allowed", "{}")
            }
            jsonResponse(200, "OK", JSONObject().put("status", site.status.value).put("running", site.running).toString())
        } catch (e: Exception) {
            jsonResponse(400, "Publish failed", JSONObject().put("error", e.localizedMessage).toString())
        }
    }

    private fun handleCompletion(request: HttpRequest): HttpResponse {
        if (request.method != "POST") return jsonResponse(405, "Method Not Allowed", "{}")
        if (!request.hasJsonContentType()) return jsonResponse(415, "Unsupported Media Type", "{}")
        return try {
            val body = JSONObject(request.body)
            require(!body.optBoolean("stream")) { "Only non-streaming responses are supported" }
            require(body.getString("model") == ai.activeModel.value.id) { "Unknown model" }
            val messages = body.getJSONArray("messages")
            require(messages.length() in 1..16)
            val turns = (0 until messages.length()).map {
                val msg = messages.getJSONObject(it)
                val role = when (msg.getString("role")) {
                    "user" -> app.hearth.core.model.AiRole.USER
                    "assistant" -> app.hearth.core.model.AiRole.ASSISTANT
                    else -> throw IllegalArgumentException("Use user and assistant messages")
                }
                app.hearth.core.model.AiChatMessage(role = role, text = msg.getString("content"))
            }
            require(turns.last().role == app.hearth.core.model.AiRole.USER && turns.sumOf { it.text.length } <= 3000)
            val answer = ai.generate(turns.last().text, turns.dropLast(1))
            val choice = JSONObject().put("index", 0).put("finish_reason", "stop")
                .put("message", JSONObject().put("role", "assistant").put("content", answer))
            jsonResponse(200, "OK", JSONObject().put("id", "chatcmpl-" + java.util.UUID.randomUUID())
                .put("object", "chat.completion").put("created", System.currentTimeMillis() / 1000)
                .put("model", ai.activeModel.value.id).put("choices", JSONArray().put(choice)).toString())
        } catch (e: Exception) {
            val code = if (e is IllegalStateException) 503 else 400
            jsonResponse(code, "Request failed", JSONObject().put("error", JSONObject().put("message", e.message)).toString())
        }
    }

    private fun handleDb(request: HttpRequest): HttpResponse {
        val rawPath = request.path.removePrefix("/api/db").removePrefix("/")
        val segments = if (rawPath.isEmpty()) emptyList() else rawPath.split("/")
        val method = request.method

        if (segments.size == 1 && segments[0] == "_changes") {
            if (method != "GET") return jsonResponse(405, "Method Not Allowed", "{}")
            val since = getQueryParam(request.query, "since")?.toLongOrNull() ?: 0L
            val events = JSONArray(); databaseManager.changesSince(since).forEach { events.put(it) }
            return jsonResponse(200, "OK", JSONObject().put("since", since).put("changes", events).toString())
        }
        if (segments.size == 2 && segments[0] == "_changes" && segments[1] == "stream") {
            if (method != "GET") return jsonResponse(405, "Method Not Allowed", "{}")
            return sseResponse(request, null)
        }

        if (segments.any { !it.matches(Regex("[A-Za-z0-9_-]{1,64}")) }) {
            return jsonResponse(400, "Bad Request", """{"error":"Invalid collection or document id"}""")
        }

        return when {
            segments.isEmpty() -> {
                if (method == "GET") {
                    val collections = databaseManager.getCollections()
                    val totalDocs = databaseManager.getTotalDocumentCount()
                    val json = JSONObject().apply {
                        put("collections", JSONArray(collections))
                        put("totalDocuments", totalDocs)
                    }.toString()
                    jsonResponse(200, "OK", json)
                } else {
                    jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
                }
            }
            segments.size == 1 -> {
                val collection = segments[0]
                when (method) {
                    "GET" -> {
                        var docs = databaseManager.getCollection(collection)
                        val where = getQueryParam(request.query, "where")
                        if (!where.isNullOrBlank() && where.contains(':')) {
                            val field = where.substringBefore(':'); val expected = where.substringAfter(':')
                            docs = docs.filter { it.optString(field) == expected }
                        }
                        val sort = getQueryParam(request.query, "sort")
                        if (!sort.isNullOrBlank()) {
                            val descending = sort.startsWith("-"); val field = sort.removePrefix("-")
                            docs = docs.sortedWith(compareBy<JSONObject> { it.optString(field) }.let { if (descending) it.reversed() else it })
                        }
                        getQueryParam(request.query, "limit")?.toIntOrNull()?.takeIf { it in 1..1000 }?.let { docs = docs.take(it) }
                        val jsonArray = JSONArray()
                        docs.forEach { jsonArray.put(it) }
                        jsonResponse(200, "OK", jsonArray.toString())
                    }
                    "POST" -> {
                        if (!request.hasJsonContentType()) {
                            jsonResponse(415, "Unsupported Media Type", """{"error":"Content-Type must be application/json"}""")
                        } else if (request.body.isBlank()) {
                            jsonResponse(400, "Bad Request", """{"error":"Request body cannot be empty"}""")
                        } else {
                            try {
                                val docId = databaseManager.insertDocument(collection, request.body)
                                val res = JSONObject().apply {
                                    put("success", true)
                                    put("id", docId)
                                    put("message", "Document inserted")
                                }
                                jsonResponse(201, "Created", res.toString())
                            } catch (error: IllegalArgumentException) {
                                val conflict = error.message?.contains("already exists") == true
                                val code = if (conflict) 409 else 400
                                jsonResponse(code, if (conflict) "Conflict" else "Bad Request", JSONObject().put("error", error.message ?: "Invalid document").toString())
                            } catch (_: Exception) {
                                jsonResponse(400, "Bad Request", """{"error":"Request body must be a valid JSON object"}""")
                            }
                        }
                    }
                    else -> jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
                }
            }
            segments.size == 2 -> {
                val collection = segments[0]
                val id = segments[1]
                when (method) {
                    "GET" -> {
                        val doc = databaseManager.getDocument(collection, id)
                        if (doc != null) {
                            jsonResponse(200, "OK", doc.toString())
                        } else {
                            jsonResponse(404, "Not Found", """{"error":"Document not found"}""")
                        }
                    }
                    "PUT" -> {
                        if (!request.hasJsonContentType()) {
                            jsonResponse(415, "Unsupported Media Type", """{"error":"Content-Type must be application/json"}""")
                        } else if (request.body.isBlank()) {
                            jsonResponse(400, "Bad Request", """{"error":"Request body cannot be empty"}""")
                        } else {
                            try {
                                val updated = databaseManager.updateDocument(collection, id, request.body)
                                if (updated) {
                                    jsonResponse(200, "OK", """{"success":true,"message":"Document updated"}""")
                                } else {
                                    jsonResponse(404, "Not Found", """{"error":"Document not found"}""")
                                }
                            } catch (_: Exception) {
                                jsonResponse(400, "Bad Request", """{"error":"Request body must be a valid JSON object"}""")
                            }
                        }
                    }
                    "DELETE" -> {
                        val deleted = databaseManager.deleteDocument(collection, id)
                        if (deleted) {
                            jsonResponse(200, "OK", """{"success":true,"message":"Document deleted"}""")
                        } else {
                            jsonResponse(404, "Not Found", """{"error":"Document not found"}""")
                        }
                    }
                    else -> jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
                }
            }
            else -> jsonResponse(404, "Not Found", """{"error":"Endpoint not found"}""")
        }
    }

    private fun sseResponse(request: HttpRequest, namespace: String?): HttpResponse {
        val since = getQueryParam(request.query, "since")?.toLongOrNull() ?: 0L
        return HttpResponse(200, "OK", "text/event-stream; charset=utf-8", ByteArray(0)) { output ->
            var cursor = since
            val deadline = System.currentTimeMillis() + 60_000L
            try {
                output.write(": hearth-change-stream\n\n".toByteArray(Charsets.UTF_8)); output.flush()
                while (System.currentTimeMillis() < deadline) {
                    val events = databaseManager.changesSince(cursor).filter { namespace == null || it.optString("collection").startsWith("${namespace}__") }
                    events.forEach { event ->
                        cursor = maxOf(cursor, event.optLong("_rev", cursor))
                        output.write("data: ${event}\n\n".toByteArray(Charsets.UTF_8))
                    }
                    if (events.isEmpty()) output.write(": heartbeat\n\n".toByteArray(Charsets.UTF_8))
                    output.flush()
                    Thread.sleep(1000L)
                }
            } catch (_: Exception) { /* client disconnected */ }
        }
    }

    private fun handleStaticAssetRequest(request: HttpRequest): HttpResponse {
        if (request.method != "GET" && request.method != "HEAD") {
            return jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
        }

        val requestedPath = request.path.removePrefix("/")
        if (requestedPath.contains('\\') || requestedPath.split('/').any { it == "." || it == ".." } ||
            requestedPath.any { it.isISOControl() }) {
            return jsonResponse(404, "Not Found", """{"error":"Asset not found"}""")
        }

        val candidates = when {
            requestedPath.isEmpty() || requestedPath == "index.html" -> {
                listOf("dashboard/index.html", "index.html")
            }
            requestedPath.startsWith("dashboard/") -> {
                listOf(
                    requestedPath,
                    requestedPath.removePrefix("dashboard/"),
                    "dashboard/index.html",
                    "index.html"
                )
            }
            else -> {
                listOf(
                    "dashboard/$requestedPath",
                    requestedPath,
                    "dashboard/index.html",
                    "index.html"
                )
            }
        }

        var bytes: ByteArray? = null
        var loadedPath: String? = null

        for (candidate in candidates) {
            try {
                bytes = context.assets.open(candidate).use { it.readBytes() }
                loadedPath = candidate
                break
            } catch (_: java.io.FileNotFoundException) {
                // Try fallback candidate
            } catch (_: Exception) {
                // Try fallback candidate
            }
        }

        return if (bytes != null && loadedPath != null) {
            val mimeType = when {
                loadedPath.endsWith(".html") -> "text/html; charset=utf-8"
                loadedPath.endsWith(".css") -> "text/css; charset=utf-8"
                loadedPath.endsWith(".js") -> "application/javascript; charset=utf-8"
                loadedPath.endsWith(".json") -> "application/json"
                loadedPath.endsWith(".png") -> "image/png"
                loadedPath.endsWith(".jpg") || loadedPath.endsWith(".jpeg") -> "image/jpeg"
                loadedPath.endsWith(".svg") -> "image/svg+xml"
                loadedPath.endsWith(".ico") -> "image/x-icon"
                else -> "text/plain"
            }
            HttpResponse(200, "OK", mimeType, bytes)
        } else {
            val msg = "404 Not Found"
            HttpResponse(404, "Not Found", "text/plain", msg.toByteArray(Charsets.UTF_8))
        }
    }

    private fun jsonResponse(statusCode: Int, statusText: String, json: String): HttpResponse {
        return HttpResponse(
            statusCode = statusCode,
            statusText = statusText,
            contentType = "application/json; charset=utf-8",
            bodyBytes = json.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sendHttpResponse(output: OutputStream, response: HttpResponse) {
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(response.statusCode).append(" ").append(response.statusText).append("\r\n")
        sb.append("X-Content-Type-Options: nosniff\r\n")
        sb.append("X-Frame-Options: DENY\r\n")
        sb.append("Referrer-Policy: no-referrer\r\n")
        sb.append("Content-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com data:; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'self'; form-action 'self'\r\n")
        sb.append(if (response.streamWriter == null) "Connection: close\r\n" else "Connection: keep-alive\r\n")
        if (response.contentType.isNotEmpty()) {
            sb.append("Content-Type: ").append(response.contentType).append("\r\n")
        }
        if (response.streamWriter == null) sb.append("Content-Length: ").append(response.bodyBytes.size).append("\r\n")
        else sb.append("Cache-Control: no-cache\r\n")
        sb.append("\r\n")

        output.write(sb.toString().toByteArray(Charsets.UTF_8))
        if (response.streamWriter != null) {
            response.streamWriter.invoke(output)
        } else if (response.bodyBytes.isNotEmpty()) {
            output.write(response.bodyBytes)
        }
        output.flush()
    }

    private fun getQueryParam(query: String?, paramName: String): String? {
        if (query.isNullOrEmpty()) return null
        return query.split("&")
            .map { it.split("=") }
            .firstOrNull { it.size == 2 && it[0] == paramName }
            ?.get(1)
    }

    private fun parseJsonStringField(json: String, fieldName: String): String? {
        val pattern = """"$fieldName"\s*:\s*"([^"]*)"""".toRegex()
        val match = pattern.find(json)
        return match?.groupValues?.get(1)
    }

    private fun escapeJson(input: String): String {
        return input
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }

    private companion object {
        const val LOGIN_WINDOW_MILLIS = 60_000L
        const val MAX_LOGIN_FAILURES = 5
        const val MAX_TRACKED_LOGIN_ADDRESSES = 256
    }
}
