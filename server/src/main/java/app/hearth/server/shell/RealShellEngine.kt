package app.hearth.server.shell

import app.hearth.core.model.ShellResult
import app.hearth.core.root.RootShellManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RealShellEngine @Inject constructor(
    private val rootShellManager: RootShellManager
) {
    private val _useRoot = MutableStateFlow(false)
    val useRoot: StateFlow<Boolean> = _useRoot.asStateFlow()

    fun isRootAccessGranted(): Boolean = rootShellManager.isRootAccessGranted.value

    fun setUseRoot(enabled: Boolean) {
        _useRoot.value = enabled
    }

    fun toggleUseRoot() {
        _useRoot.value = !_useRoot.value
    }

    private val simpleArgument = Regex("[-A-Za-z0-9_./:=,]+")
    private val safeFiles = setOf(
        "/proc/cpuinfo",
        "/proc/loadavg",
        "/proc/meminfo",
        "/proc/uptime",
        "/proc/version",
        "/sys/class/power_supply/battery/capacity",
        "/sys/class/power_supply/battery/status",
        "/sys/class/power_supply/battery/temp"
    )

    /** Parses a deliberately small command grammar; commands never pass through a shell unprivileged. */
    private fun parseDiagnosticCommand(command: String): List<String>? {
        val trimmed = command.trim()
        if (trimmed.isEmpty() || trimmed.length > 256) return null
        val args = trimmed.split(Regex("\\s+"))
        if (args.size > 16 || args.any { !simpleArgument.matches(it) }) return null

        val name = args.first()
        val options = args.drop(1)
        val allowed = when (name) {
            "id", "uptime", "whoami", "pwd", "neofetch" -> options.isEmpty()
            "uname" -> options.isEmpty() || options.all { it in setOf("-a", "-m", "-r", "-s", "-n", "-v") }
            "df" -> options.all { it in setOf("-h", "-k", "-m", "-P") }
            "free" -> options.isEmpty() || options.all { it in setOf("-b", "-k", "-m", "-g", "-h") }
            "ps" -> options.isEmpty() || options.all { it in setOf("-A", "-e", "-ef") }
            "netstat" -> options.isEmpty() || options.all { it in setOf("-an", "-rn", "-tuln", "-s") }
            "ls" -> options.all { it in setOf("-a", "-l", "-la", "-al", "-h") }
            "cat" -> options.isNotEmpty() && options.all { it in safeFiles }
            "ip" -> isReadOnlyIpCommand(options)
            "echo" -> options.size <= 12
            else -> false
        }
        return args.takeIf { allowed }
    }

    private fun isReadOnlyIpCommand(args: List<String>): Boolean {
        if (args.isEmpty()) return false
        val allowedTail = setOf("show", "-brief", "-br", "-4", "-6")
        val verb = args.first()
        if (verb !in setOf("addr", "address", "link", "route")) return false
        return args.drop(1).all { it in allowedTail }
    }

    suspend fun executeCommand(command: String): ShellResult = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        val parsed = parseDiagnosticCommand(trimmed)
            ?: return@withContext failure(trimmed, "Security restriction: command or arguments are not allowed.")

        if (_useRoot.value) {
            if (!rootShellManager.isDeviceRooted() || !rootShellManager.isRootAccessGranted.value) {
                return@withContext failure(trimmed, "Root mode is unavailable. Grant root access in the app first.")
            }
            // The parser permits only simple tokens and read-only diagnostics before this shell call.
            return@withContext rootShellManager.execRoot(parsed.joinToString(" "))
        }

        try {
            val process = ProcessBuilder(parsed)
                .redirectErrorStream(true)
                .start()
            val captured = ByteArrayOutputStream()
            val outputReader = Thread {
                process.inputStream.use { stream ->
                    val buffer = ByteArray(4096)
                    var remaining = MAX_OUTPUT_BYTES
                    while (remaining > 0) {
                        val count = stream.read(buffer, 0, minOf(buffer.size, remaining))
                        if (count <= 0) break
                        captured.write(buffer, 0, count)
                        remaining -= count
                    }
                }
            }.apply {
                isDaemon = true
                name = "HearthDiagnosticOutput"
                start()
            }

            val completed = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!completed) process.destroyForcibly()
            outputReader.join(OUTPUT_READER_JOIN_MS)

            val output = captured.toString(Charsets.UTF_8.name()).trim()
            val exitCode = if (completed) process.exitValue() else -1
            val finalOutput = when {
                !completed -> "Command timed out after $COMMAND_TIMEOUT_SECONDS seconds.\n$output".trim()
                outputReader.isAlive -> "$output\nOutput truncated.".trim()
                else -> output.ifBlank { "(no output)" }
            }
            ShellResult(
                command = trimmed,
                exitCode = exitCode,
                stdout = output,
                stderr = "",
                output = finalOutput
            )
        } catch (error: Exception) {
            failure(trimmed, "Diagnostic command failed: ${error.message ?: error.javaClass.simpleName}")
        }
    }

    fun validateCommand(command: String): Boolean = parseDiagnosticCommand(command) != null

    private fun failure(command: String, message: String) =
        ShellResult(command, 1, "", message, message)

    private companion object {
        const val MAX_OUTPUT_BYTES = 64 * 1024
        const val COMMAND_TIMEOUT_SECONDS = 5L
        const val OUTPUT_READER_JOIN_MS = 250L
    }
}
