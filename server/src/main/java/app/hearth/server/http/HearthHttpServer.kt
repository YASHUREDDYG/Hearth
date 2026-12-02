package app.hearth.server.http

import android.content.Context
import app.hearth.ai.OnDeviceAiEngine
import app.hearth.core.root.RootShellManager
import app.hearth.core.telemetry.HardwareTelemetryManager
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
    private val rootShellManager: RootShellManager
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
            server.executor = Executors.newFixedThreadPool(6)

            // API Handlers
            server.createContext("/api/status", AuthHandler { exchange -> handleStatus(exchange) })
            server.createContext("/api/terminal/exec", AuthHandler { exchange -> handleTerminalExec(exchange) })
            server.createContext("/api/spaces", AuthHandler { exchange -> handleSpaces(exchange) })
            server.createContext("/api/ai/chat", AuthHandler { exchange -> handleAiChat(exchange) })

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
                // Port unavailable/blocked, fallback safely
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
            if (exchange.requestMethod != "GET") {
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
                exchange.responseHeaders.set("Content-Type", mimeType)
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } catch (e: Exception) {
                val fallbackHtml = "dashboard/index.html"
                try {
                    val bytes = context.assets.open(fallbackHtml).use { it.readBytes() }
                    exchange.responseHeaders.set("Content-Type", "text/html; charset=utf-8")
                    exchange.sendResponseHeaders(200, bytes.size.toLong())
                    exchange.responseBody.use { it.write(bytes) }
                } catch (e2: Exception) {
                    val notFoundMsg = "404 Not Found"
                    exchange.sendResponseHeaders(404, notFoundMsg.length.toLong())
                    exchange.responseBody.use { it.write(notFoundMsg.toByteArray()) }
                }
            }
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

    private fun readRequestBody(exchange: HttpExchange): String {
        return BufferedReader(InputStreamReader(exchange.requestBody, Charsets.UTF_8)).use { it.readText() }
    }

    private fun sendJsonResponse(exchange: HttpExchange, statusCode: Int, json: String) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        exchange.responseHeaders.set("Access-Control-Allow-Origin", "*")
        exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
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
