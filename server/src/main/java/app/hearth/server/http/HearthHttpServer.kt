package app.hearth.server.http

import android.content.Context
import app.hearth.ai.OnDeviceAiEngine
import app.hearth.core.root.RootShellManager
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.db.HearthDatabaseManager
import app.hearth.server.manager.ProotAlpineManager
import app.hearth.server.manager.SshSftpServerManager
import app.hearth.server.manager.TunnelManager
import app.hearth.server.manager.WebDeployManager
import app.hearth.server.shell.RealShellEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HearthHttpServer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val telemetryManager: HardwareTelemetryManager,
    private val shellEngine: RealShellEngine,
    private val alpineManager: ProotAlpineManager,
    private val sshManager: SshSftpServerManager,
    private val tunnelManager: TunnelManager,
    private val webDeployManager: WebDeployManager,
    private val aiEngine: OnDeviceAiEngine,
    private val rootShellManager: RootShellManager,
    val databaseManager: HearthDatabaseManager
) {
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

        val isRooted = rootShellManager.isDeviceRooted()
        if (isRooted) {
            runBlocking(Dispatchers.IO) {
                try {
                    rootShellManager.execRoot("iptables -t nat -I PREROUTING -p tcp --dport 80 -j REDIRECT --to-ports 8080")
                } catch (_: Exception) {}
            }
        }

        val portsToTry = if (isRooted) listOf(80, 8080, 8081, 8888, 9090) else listOf(8080, 8081, 8888, 9090)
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
            if (rootShellManager.isDeviceRooted()) {
                runBlocking(Dispatchers.IO) {
                    try {
                        rootShellManager.execRoot("iptables -t nat -D PREROUTING -p tcp --dport 80 -j REDIRECT --to-ports 8080")
                    } catch (_: Exception) {}
                }
            }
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
            socket.soTimeout = 10000
            val input = socket.getInputStream()
            val output = socket.getOutputStream()

            val request = parseHttpRequest(input)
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
        val body: String
    )

    private data class HttpResponse(
        val statusCode: Int,
        val statusText: String,
        val contentType: String,
        val bodyBytes: ByteArray
    )

    private fun parseHttpRequest(input: InputStream): HttpRequest? {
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
            body = String(bodyBytes, Charsets.UTF_8)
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
        if (path.startsWith("/api/")) {
            return handleApiRequest(request)
        }

        return handleStaticAssetRequest(request)
    }

    private fun handleApiRequest(request: HttpRequest): HttpResponse {
        val path = request.path

        if (path == "/api/login" || path == "/api/login/") {
            return handleLogin(request)
        }

        val authHeader = request.headers["x-hearth-auth"] ?: request.headers["authorization"]
        val authHeaderClean = authHeader?.removePrefix("Bearer ")?.trim()
        val authParam = getQueryParam(request.query, "token") ?: getQueryParam(request.query, "pin")
        val isValidToken = (authHeaderClean == sessionToken || authHeaderClean == sessionPin ||
                authHeader == sessionToken || authHeader == sessionPin ||
                authParam == sessionToken || authParam == sessionPin)

        if (!isValidToken) {
            val json = """{"error": "Unauthorized", "message": "Missing or invalid X-Hearth-Auth session token"}"""
            return jsonResponse(401, "Unauthorized", json)
        }

        return when {
            path == "/api/status" || path == "/api/status/" -> handleStatus(request)
            path == "/api/terminal/exec" || path == "/api/terminal/exec/" -> handleTerminalExec(request)
            path == "/api/spaces" || path == "/api/spaces/" -> handleSpaces(request)
            path == "/api/ai/chat" || path == "/api/ai/chat/" -> handleAiChat(request)
            path.startsWith("/api/db") -> handleDb(request)
            else -> jsonResponse(404, "Not Found", """{"error":"Endpoint not found"}""")
        }
    }

    private fun handleLogin(request: HttpRequest): HttpResponse {
        if (request.method != "POST" && request.method != "GET") {
            return jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
        }

        val pinInput = parseJsonStringField(request.body, "pin")
            ?: getQueryParam(request.query, "pin")
            ?: request.body.trim()

        val isValid = (pinInput == sessionPin || pinInput == sessionToken)

        return if (isValid) {
            val json = """
                {
                    "success": true,
                    "token": "$sessionToken",
                    "pin": "$sessionPin",
                    "message": "Authenticated successfully"
                }
            """.trimIndent()
            jsonResponse(200, "OK", json)
        } else {
            val json = """
                {
                    "success": false,
                    "error": "Invalid 6-digit session PIN"
                }
            """.trimIndent()
            jsonResponse(401, "Unauthorized", json)
        }
    }

    private fun handleStatus(request: HttpRequest): HttpResponse {
        val telemetry = telemetryManager.getLatestTelemetry()
        val json = """
            {
                "batteryLevel": ${telemetry.batteryLevel},
                "temperatureCelsius": ${telemetry.temperatureCelsius},
                "usableStorageBytes": ${telemetry.usableStorageBytes},
                "totalStorageBytes": ${telemetry.totalStorageBytes},
                "ramAvailableBytes": ${telemetry.ramAvailableBytes},
                "ramTotalBytes": ${telemetry.ramTotalBytes},
                "uptimeMs": ${telemetry.uptimeMs},
                "deviceIp": "${telemetry.deviceIp}",
                "isCharging": ${telemetry.isCharging},
                "serverStatus": "${if (isRunning) "RUNNING" else "STOPPED"}",
                "sessionPin": "$sessionPin"
            }
        """.trimIndent()
        return jsonResponse(200, "OK", json)
    }

    private fun handleTerminalExec(request: HttpRequest): HttpResponse {
        if (request.method != "POST") {
            return jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
        }

        val command = parseJsonStringField(request.body, "command") ?: request.body.trim()

        if (command.isEmpty()) {
            return jsonResponse(400, "Bad Request", """{"error":"Command cannot be empty"}""")
        }

        val result = runBlocking(Dispatchers.IO) {
            shellEngine.executeCommand(command)
        }

        val json = """
            {
                "command": "${escapeJson(result.command)}",
                "exitCode": ${result.exitCode},
                "stdout": "${escapeJson(result.stdout)}",
                "stderr": "${escapeJson(result.stderr)}",
                "output": "${escapeJson(result.output)}"
            }
        """.trimIndent()
        return jsonResponse(200, "OK", json)
    }

    private fun handleSpaces(request: HttpRequest): HttpResponse {
        val alpineStatus = alpineManager.alpineStatus.value
        val sshStatus = sshManager.sshStatus.value
        val tunnelStatus = tunnelManager.tunnelStatus.value
        val webHostingStatus = webDeployManager.hostingStatus.value

        val json = """
            {
                "services": [
                    {
                        "id": "alpine",
                        "name": "Alpine Linux Proot",
                        "isRunning": ${alpineStatus.isRunning},
                        "version": "${alpineStatus.version}",
                        "installedPackages": ${alpineStatus.installedPackageCount}
                    },
                    {
                        "id": "ssh",
                        "name": "SSH / SFTP Server",
                        "isRunning": ${sshStatus.isRunning},
                        "port": ${sshStatus.port},
                        "activeSessions": ${sshStatus.activeSessionCount}
                    },
                    {
                        "id": "tunnel",
                        "name": "Cloudflare Tunnel",
                        "isRunning": ${tunnelStatus.cloudflareActive},
                        "url": "${tunnelStatus.cloudflareUrl}"
                    },
                    {
                        "id": "web",
                        "name": "Web Deploy Server",
                        "isRunning": ${webHostingStatus.isRunning},
                        "port": ${webHostingStatus.port},
                        "totalRequests": ${webHostingStatus.totalRequestsServed}
                    }
                ]
            }
        """.trimIndent()
        return jsonResponse(200, "OK", json)
    }

    private fun handleAiChat(request: HttpRequest): HttpResponse {
        if (request.method != "POST") {
            return jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
        }

        val prompt = parseJsonStringField(request.body, "prompt")
            ?: parseJsonStringField(request.body, "message")
            ?: request.body.trim()

        if (prompt.isEmpty()) {
            return jsonResponse(400, "Bad Request", """{"error":"Prompt cannot be empty"}""")
        }

        val responseText = runBlocking(Dispatchers.IO) {
            val responseFlow = aiEngine.sendChatMessage(prompt)
            var lastChunk = ""
            responseFlow.collect { chunk ->
                lastChunk = chunk
            }
            lastChunk
        }

        val json = """
            {
                "prompt": "${escapeJson(prompt)}",
                "response": "${escapeJson(responseText)}"
            }
        """.trimIndent()
        return jsonResponse(200, "OK", json)
    }

    private fun handleDb(request: HttpRequest): HttpResponse {
        val rawPath = request.path.removePrefix("/api/db").removePrefix("/")
        val segments = if (rawPath.isEmpty()) emptyList() else rawPath.split("/")
        val method = request.method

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
                        val docs = databaseManager.getCollection(collection)
                        val jsonArray = JSONArray()
                        docs.forEach { jsonArray.put(it) }
                        jsonResponse(200, "OK", jsonArray.toString())
                    }
                    "POST" -> {
                        if (request.body.isBlank()) {
                            jsonResponse(400, "Bad Request", """{"error":"Request body cannot be empty"}""")
                        } else {
                            val docId = databaseManager.insertDocument(collection, request.body)
                            val res = JSONObject().apply {
                                put("success", true)
                                put("id", docId)
                                put("message", "Document inserted")
                            }
                            jsonResponse(201, "Created", res.toString())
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
                        if (request.body.isBlank()) {
                            jsonResponse(400, "Bad Request", """{"error":"Request body cannot be empty"}""")
                        } else {
                            val updated = databaseManager.updateDocument(collection, id, request.body)
                            if (updated) {
                                jsonResponse(200, "OK", """{"success":true,"message":"Document updated"}""")
                            } else {
                                jsonResponse(404, "Not Found", """{"error":"Document not found or update failed"}""")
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

    private fun handleStaticAssetRequest(request: HttpRequest): HttpResponse {
        if (request.method != "GET" && request.method != "HEAD") {
            return jsonResponse(405, "Method Not Allowed", """{"error":"Method Not Allowed"}""")
        }

        val requestedPath = request.path.removePrefix("/")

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
        sb.append("Access-Control-Allow-Origin: *\r\n")
        sb.append("Access-Control-Allow-Headers: *\r\n")
        sb.append("Access-Control-Allow-Methods: *\r\n")
        sb.append("Access-Control-Allow-Private-Network: true\r\n")
        sb.append("Access-Control-Max-Age: 86400\r\n")
        sb.append("Connection: close\r\n")
        if (response.contentType.isNotEmpty()) {
            sb.append("Content-Type: ").append(response.contentType).append("\r\n")
        }
        sb.append("Content-Length: ").append(response.bodyBytes.size).append("\r\n")
        sb.append("\r\n")

        output.write(sb.toString().toByteArray(Charsets.UTF_8))
        if (response.bodyBytes.isNotEmpty()) {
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
}
