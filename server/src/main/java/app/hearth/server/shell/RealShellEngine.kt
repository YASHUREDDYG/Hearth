package app.hearth.server.shell

import app.hearth.core.model.ShellResult
import app.hearth.core.root.RootShellManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RealShellEngine @Inject constructor(
    private val rootShellManager: RootShellManager
) {
    private val _useRoot = MutableStateFlow(false)
    val useRoot: StateFlow<Boolean> = _useRoot.asStateFlow()

    fun setUseRoot(enabled: Boolean) {
        _useRoot.value = enabled
    }

    fun toggleUseRoot() {
        _useRoot.value = !_useRoot.value
    }

    private val allowedDiagnosticCommands = setOf(
        "id", "ls", "df", "free", "uptime", "netstat", "ps", "cat", "ip", "uname", "whoami", "pwd", "echo", "neofetch", "top",
        "su", "mount", "iptables", "dmesg", "service"
    )

    suspend fun executeCommand(command: String): ShellResult = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            return@withContext ShellResult(command, 0, "", "", "")
        }

        if (_useRoot.value && rootShellManager.isDeviceRooted()) {
            return@withContext rootShellManager.execRoot(trimmed)
        }

        val firstWord = trimmed.split("\\s+".toRegex()).firstOrNull() ?: ""
        val isAllowed = allowedDiagnosticCommands.any { firstWord == it || firstWord.startsWith("./") || firstWord.startsWith("/") }

        if (!isAllowed) {
            val errorMsg = "Security restriction: Command '$firstWord' is not in the allowed safe diagnostic command set."
            return@withContext ShellResult(trimmed, 1, "", errorMsg, errorMsg)
        }

        try {
            val processBuilder = try {
                ProcessBuilder("/system/bin/sh", "-c", trimmed)
                    .redirectErrorStream(false)
            } catch (e: SecurityException) {
                val errorMsg = "SecurityException creating process for '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, "", errorMsg, errorMsg)
            } catch (e: IOException) {
                val errorMsg = "IOException creating process for '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, "", errorMsg, errorMsg)
            } catch (e: Exception) {
                val errorMsg = "Exception creating process for '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, "", errorMsg, errorMsg)
            }

            val process = try {
                processBuilder.start()
            } catch (e: SecurityException) {
                val errorMsg = "SecurityException starting process for '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, "", errorMsg, errorMsg)
            } catch (e: IOException) {
                val errorMsg = "IOException starting process for '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, "", errorMsg, errorMsg)
            } catch (e: Exception) {
                val errorMsg = "Exception starting process for '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, "", errorMsg, errorMsg)
            }

            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            try {
                val stdoutReader = BufferedReader(InputStreamReader(process.inputStream))
                val stderrReader = BufferedReader(InputStreamReader(process.errorStream))

                var line: String?
                while (stdoutReader.readLine().also { line = it } != null) {
                    stdoutBuilder.append(line).append("\n")
                }
                while (stderrReader.readLine().also { line = it } != null) {
                    stderrBuilder.append(line).append("\n")
                }
            } catch (e: IOException) {
                stderrBuilder.append("IOException reading streams: ").append(e.message).append("\n")
            } catch (e: Exception) {
                stderrBuilder.append("Exception reading streams: ").append(e.message).append("\n")
            }

            val completed = try {
                process.waitFor(5, TimeUnit.SECONDS)
            } catch (e: InterruptedException) {
                try { process.destroyForcibly() } catch (_: Exception) {}
                val errorMsg = "InterruptedException waiting for process '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, stdoutBuilder.toString().trim(), errorMsg, errorMsg)
            } catch (e: Exception) {
                try { process.destroyForcibly() } catch (_: Exception) {}
                val errorMsg = "Exception waiting for process '$trimmed': ${e.message}"
                return@withContext ShellResult(trimmed, -1, stdoutBuilder.toString().trim(), errorMsg, errorMsg)
            }

            val exitCode = if (completed) {
                try { process.exitValue() } catch (_: Exception) { -1 }
            } else {
                try { process.destroyForcibly() } catch (_: Exception) {}
                -1
            }

            val stdoutStr = stdoutBuilder.toString().trim()
            val stderrStr = stderrBuilder.toString().trim()
            val combinedOutput = when {
                !completed -> "Command timed out after 5 seconds.\n$stdoutStr\n$stderrStr".trim()
                stdoutStr.isNotEmpty() && stderrStr.isNotEmpty() -> "$stdoutStr\n$stderrStr"
                stdoutStr.isNotEmpty() -> stdoutStr
                stderrStr.isNotEmpty() -> stderrStr
                else -> "(no output)"
            }

            ShellResult(
                command = trimmed,
                exitCode = exitCode,
                stdout = stdoutStr,
                stderr = stderrStr,
                output = combinedOutput
            )
        } catch (e: IOException) {
            val errorMsg = "IOException executing command '$trimmed': ${e.message}"
            ShellResult(trimmed, -1, "", errorMsg, errorMsg)
        } catch (e: SecurityException) {
            val errorMsg = "SecurityException executing command '$trimmed': ${e.message}"
            ShellResult(trimmed, -1, "", errorMsg, errorMsg)
        } catch (e: InterruptedException) {
            val errorMsg = "InterruptedException executing command '$trimmed': ${e.message}"
            ShellResult(trimmed, -1, "", errorMsg, errorMsg)
        } catch (e: Exception) {
            val errorMsg = "Error executing command '$trimmed': ${e.message}"
            ShellResult(trimmed, -1, "", errorMsg, errorMsg)
        }
    }

    fun validateCommand(command: String): Boolean {
        if (_useRoot.value && rootShellManager.isDeviceRooted()) {
            return true
        }
        return try {
            val trimmed = command.trim()
            if (trimmed.isEmpty()) return false
            val firstWord = trimmed.split("\\s+".toRegex()).firstOrNull() ?: ""
            allowedDiagnosticCommands.contains(firstWord) || firstWord.startsWith("/") || firstWord.startsWith("./")
        } catch (e: Exception) {
            false
        }
    }
}
