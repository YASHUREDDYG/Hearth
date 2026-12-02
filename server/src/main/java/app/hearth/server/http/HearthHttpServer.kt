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
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpHandler
import com.sun.net.httpserver.HttpServer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.security.SecureRandom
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
    private var httpServer: HttpServer? = null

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

        val portsToTry = if (isRooted) listOf(80, 8080, 8081, 8888) else listOf(8080, 8081, 8888)
        val boundServer = bindServerPort(portsToTry) ?: run {
            isRunning = false
            return false
        }

        try {
            this.port = if (isRooted) 80 else boundServer.second
            val server = boundServer.first
            server.executor = Executors.newFixedThreadPool(16)

            // API Handlers
            server.createContext("/api/login", HttpHandler { exchange: HttpExchange -> handleLogin(exchange) })
            server.createContext("/api/status", AuthHandler { exchange -> handleStatus(exchange) })
            server.createContext("/api/terminal/exec", AuthHandler { exchange -> handleTerminalExec(exchange) })
            server.createContext("/api/spaces", AuthHandler { exchange -> handleSpaces(exchange) })
            server.createContext("/api/ai/chat", AuthHandler { exchange -> handleAiChat(exchange) })
            server.createContext("/api/db", AuthHandler { exchange -> handleDb(exchange) })

            // Static Dashboard Asset Handler
            server.createContext("/", StaticAssetHandler())

            server.start()
            httpServer = server
            isRunning = true
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                boundServer.first.stop(0)
            } catch (_: Exception) {}
            isRunning = false
            return false
        }
    }

    private fun bindServerPort(ports: List<Int>): Pair<HttpServer, Int>? {
        for (p in ports) {
            try {
                val server = HttpServer.create(InetSocketAddress("0.0.0.0", p), 0)
                return Pair(server, p)
            } catch (e: java.net.BindException) {
                continue
            } catch (e: java.io.IOException) {
                continue
            } catch (e: Exception) {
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
            httpServer?.stop(0)
            httpServer = null
            isRunning = false
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private inner class AuthHandler(private val delegate: (HttpExchange) -> Unit) : HttpHandler {
        override fun handle(exchange: HttpExchange) {
            if (exchange.requestMethod.equals("OPTIONS", ignoreCase = true)) {
                sendCorsOptionsResponse(exchange)
                return
            }

            val authHeader = exchange.requestHeaders.getFirst("X-Hearth-Auth")
            val authParam = getQueryParam(exchange.requestURI.query, "token")

            val isValidToken = (authHeader == sessionToken || authHeader == sessionPin ||
                    authParam == sessionToken || authParam == sessionPin)

            if (!isValidToken) {
                val errorJson = """{"error": "Unauthorized", "message": "Missing or invalid X-Hearth-Auth session token"}"""
                sendJsonResponse(exchange, 401, errorJson)
                return
            }

            delegate(exchange)
        }
    }

    private inner class StaticAssetHandler : HttpHandler {
        override fun handle(exchange: HttpExchange) {
            if (exchange.requestMethod.equals("OPTIONS", ignoreCase = true)) {
                sendCorsOptionsResponse(exchange)
                return
            }

            if (exchange.requestMethod != "GET" && exchange.requestMethod != "HEAD") {
                sendJsonResponse(exchange, 405, """{"error":"Method Not Allowed"}""")
                return
            }

            val path = exchange.requestURI.path.removePrefix("/dashboard").removePrefix("/")
            val assetPath = when {
                path.isEmpty() || path == "index.html" -> "dashboard/index.html"
                path == "styles.css" -> "dashboard/styles.css"
                path == "app.js" -> "dashboard/app.js"
                else -> "dashboard/$path"
            }

            val mimeType = when {
                assetPath.endsWith(".html") -> "text/html; charset=utf-8"
                assetPath.endsWith(".css") -> "text/css; charset=utf-8"
                assetPath.endsWith(".js") -> "application/javascript; charset=utf-8"
                assetPath.endsWith(".json") -> "application/json"
                assetPath.endsWith(".png") -> "image/png"
                assetPath.endsWith(".jpg") || assetPath.endsWith(".jpeg") -> "image/jpeg"
                assetPath.endsWith(".svg") -> "image/svg+xml"
                else -> "text/plain"
            }

            try {
                val bytes = context.assets.open(assetPath).use { it.readBytes() }
                applyCorsAndKeepAliveHeaders(exchange)
                exchange.responseHeaders.set("Content-Type", mimeType)
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } catch (e: Exception) {
                val fallbackHtml = "dashboard/index.html"
                try {
                    val bytes = context.assets.open(fallbackHtml).use { it.readBytes() }
                    applyCorsAndKeepAliveHeaders(exchange)
                    exchange.responseHeaders.set("Content-Type", "text/html; charset=utf-8")
                    exchange.sendResponseHeaders(200, bytes.size.toLong())
                    exchange.responseBody.use { it.write(bytes) }
                } catch (e2: Exception) {
                    val notFoundMsg = "404 Not Found"
                    applyCorsAndKeepAliveHeaders(exchange)
                    exchange.sendResponseHeaders(404, notFoundMsg.length.toLong())
                    exchange.responseBody.use { it.write(notFoundMsg.toByteArray()) }
                }
            }
        }
    }

    private fun handleLogin(exchange: HttpExchange) {
        if (exchange.requestMethod.equals("OPTIONS", ignoreCase = true)) {
            sendCorsOptionsResponse(exchange)
            return
        }

        if (exchange.requestMethod != "POST" && exchange.requestMethod != "GET") {
            sendJsonResponse(exchange, 405, """{"error":"Method Not Allowed"}""")
            return
        }

        val requestBody = readRequestBody(exchange)
        val pinInput = parseJsonStringField(requestBody, "pin")
            ?: getQueryParam(exchange.requestURI.query, "pin")
            ?: requestBody.trim()

        val isValid = (pinInput == sessionPin || pinInput == sessionToken)

        if (isValid) {
            val json = """
                {
                    "success": true,
                    "token": "$sessionToken",
                    "pin": "$sessionPin",
                    "message": "Authenticated successfully"
                }
            """.trimIndent()
            sendJsonResponse(exchange, 200, json)
        } else {
            val errorJson = """
                {
                    "success": false,
                    "error": "Invalid 6-digit session PIN"
                }
            """.trimIndent()
            sendJsonResponse(exchange, 401, errorJson)
        }
    }

    private fun handleStatus(exchange: HttpExchange) {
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
        sendJsonResponse(exchange, 200, json)
    }

    private fun handleTerminalExec(exchange: HttpExchange) {
        if (exchange.requestMethod != "POST") {
            sendJsonResponse(exchange, 405, """{"error":"Method Not Allowed"}""")
            return
        }

        val requestBody = readRequestBody(exchange)
        val command = parseJsonStringField(requestBody, "command") ?: requestBody.trim()

        if (command.isEmpty()) {
            sendJsonResponse(exchange, 400, """{"error":"Command cannot be empty"}""")
            return
        }

        val result = runBlocking(Dispatchers.IO) {
            shellEngine.executeCommand(command)
        }

        val escapedOutput = escapeJson(result.output)
        val json = """
            {
                "command": "${escapeJson(result.command)}",
                "exitCode": ${result.exitCode},
                "stdout": "${escapeJson(result.stdout)}",
                "stderr": "${escapeJson(result.stderr)}",
                "output": "$escapedOutput"
            }
        """.trimIndent()
        sendJsonResponse(exchange, 200, json)
    }

    private fun handleSpaces(exchange: HttpExchange) {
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
        sendJsonResponse(exchange, 200, json)
    }

    private fun handleAiChat(exchange: HttpExchange) {
        if (exchange.requestMethod != "POST") {
            sendJsonResponse(exchange, 405, """{"error":"Method Not Allowed"}""")
            return
        }

        val requestBody = readRequestBody(exchange)
        val prompt = parseJsonStringField(requestBody, "prompt")
            ?: parseJsonStringField(requestBody, "message")
            ?: requestBody.trim()

        if (prompt.isEmpty()) {
            sendJsonResponse(exchange, 400, """{"error":"Prompt cannot be empty"}""")
            return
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
        sendJsonResponse(exchange, 200, json)
    }

    private fun handleDb(exchange: HttpExchange) {
        val rawPath = exchange.requestURI.path.removePrefix("/api/db").removePrefix("/")
        val segments = if (rawPath.isEmpty()) emptyList() else rawPath.split("/")
        val method = exchange.requestMethod.uppercase()

        when {
            segments.isEmpty() -> {
                if (method == "GET") {
                    val collections = databaseManager.getCollections()
                    val totalDocs = databaseManager.getTotalDocumentCount()
                    val json = JSONObject().apply {
                        put("collections", JSONArray(collections))
                        put("totalDocuments", totalDocs)
                    }.toString()
                    sendJsonResponse(exchange, 200, json)
                } else {
                    sendJsonResponse(exchange, 405, """{"error":"Method Not Allowed"}""")
                }
            }
            segments.size == 1 -> {
                val collection = segments[0]
                when (method) {
                    "GET" -> {
                        val docs = databaseManager.getCollection(collection)
                        val jsonArray = JSONArray()
                        docs.forEach { jsonArray.put(it) }
                        sendJsonResponse(exchange, 200, jsonArray.toString())
                    }
                    "POST" -> {
                        val body = readRequestBody(exchange)
                        if (body.isBlank()) {
                            sendJsonResponse(exchange, 400, """{"error":"Request body cannot be empty"}""")
                            return
                        }
                        val docId = databaseManager.insertDocument(collection, body)
                        val res = JSONObject().apply {
                            put("success", true)
                            put("id", docId)
                            put("message", "Document inserted")
                        }
                        sendJsonResponse(exchange, 201, res.toString())
                    }
                    else -> sendJsonResponse(exchange, 405, """{"error":"Method Not Allowed"}""")
                }
            }
            segments.size == 2 -> {
                val collection = segments[0]
                val id = segments[1]
                when (method) {
                    "GET" -> {
                        val doc = databaseManager.getDocument(collection, id)
                        if (doc != null) {
                            sendJsonResponse(exchange, 200, doc.toString())
                        } else {
                            sendJsonResponse(exchange, 404, """{"error":"Document not found"}""")
                        }
                    }
                    "PUT" -> {
                        val body = readRequestBody(exchange)
                        if (body.isBlank()) {
                            sendJsonResponse(exchange, 400, """{"error":"Request body cannot be empty"}""")
                            return
                        }
                        val updated = databaseManager.updateDocument(collection, id, body)
                        if (updated) {
                            sendJsonResponse(exchange, 200, """{"success":true,"message":"Document updated"}""")
                        } else {
                            sendJsonResponse(exchange, 404, """{"error":"Document not found or update failed"}""")
                        }
                    }
                    "DELETE" -> {
                        val deleted = databaseManager.deleteDocument(collection, id)
                        if (deleted) {
                            sendJsonResponse(exchange, 200, """{"success":true,"message":"Document deleted"}""")
                        } else {
                            sendJsonResponse(exchange, 404, """{"error":"Document not found"}""")
                        }
                    }
                    else -> sendJsonResponse(exchange, 405, """{"error":"Method Not Allowed"}""")
                }
            }
            else -> sendJsonResponse(exchange, 404, """{"error":"Endpoint not found"}""")
        }
    }

    private fun readRequestBody(exchange: HttpExchange): String {
        return BufferedReader(InputStreamReader(exchange.requestBody, Charsets.UTF_8)).use { it.readText() }
    }

    private fun applyCorsAndKeepAliveHeaders(exchange: HttpExchange) {
        exchange.responseHeaders.set("Access-Control-Allow-Origin", "*")
        exchange.responseHeaders.set("Access-Control-Allow-Headers", "*")
        exchange.responseHeaders.set("Access-Control-Allow-Methods", "*")
        exchange.responseHeaders.set("Connection", "keep-alive")
    }

    private fun sendJsonResponse(exchange: HttpExchange, statusCode: Int, json: String) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        applyCorsAndKeepAliveHeaders(exchange)
        exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun sendCorsOptionsResponse(exchange: HttpExchange) {
        applyCorsAndKeepAliveHeaders(exchange)
        exchange.responseHeaders.set("Access-Control-Max-Age", "86400")
        exchange.sendResponseHeaders(204, -1)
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
