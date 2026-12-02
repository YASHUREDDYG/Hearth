package app.hearth.server.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class ShellResult(
    val command: String,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val output: String
)

@Singleton
class RealShellEngine @Inject constructor() {

    private val allowedDiagnosticCommands = setOf(
        "id", "ls", "df", "free", "uptime", "netstat", "ps", "cat", "ip", "uname", "whoami", "pwd", "echo", "neofetch", "top"
    )

    suspend fun executeCommand(command: String): ShellResult = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            return@withContext ShellResult(command, 0, "", "", "")
        }

        val firstWord = trimmed.split("\\s+".toRegex()).firstOrNull() ?: ""
        val isAllowed = allowedDiagnosticCommands.any { firstWord == it || firstWord.startsWith("./") || firstWord.startsWith("/") }

        if (!isAllowed) {
            val errorMsg = "Security restriction: Command '$firstWord' is not in the allowed safe diagnostic command set."
            return@withContext ShellResult(trimmed, 1, "", errorMsg, errorMsg)
        }

        try {
            val process = ProcessBuilder("/system/bin/sh", "-c", trimmed)
                .redirectErrorStream(false)
                .start()

            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            val stdoutReader = BufferedReader(InputStreamReader(process.inputStream))
            val stderrReader = BufferedReader(InputStreamReader(process.errorStream))

            var line: String?
            while (stdoutReader.readLine().also { line = it } != null) {
                stdoutBuilder.append(line).append("\n")
            }
            while (stderrReader.readLine().also { line = it } != null) {
                stderrBuilder.append(line).append("\n")
            }

            val completed = process.waitFor(10, TimeUnit.SECONDS)
            val exitCode = if (completed) process.exitValue() else -1
            if (!completed) {
                process.destroyForcibly()
            }

            val stdoutStr = stdoutBuilder.toString().trim()
            val stderrStr = stderrBuilder.toString().trim()
            val combinedOutput = when {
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
        } catch (e: Exception) {
            val errorMsg = "Error executing command '$trimmed': ${e.message}"
            ShellResult(trimmed, -1, "", errorMsg, errorMsg)
        }
    }

    fun validateCommand(command: String): Boolean {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return false
        val firstWord = trimmed.split("\\s+".toRegex()).firstOrNull() ?: ""
        return allowedDiagnosticCommands.contains(firstWord) || firstWord.startsWith("/") || firstWord.startsWith("./")
    }
}
