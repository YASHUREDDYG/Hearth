package app.hearth.core.root

import app.hearth.core.model.ShellResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RootShellManager @Inject constructor() {

    private val suBinaryPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su"
    )

    private val _isRooted = MutableStateFlow(isDeviceRootedInternal())
    val isRooted: StateFlow<Boolean> = _isRooted.asStateFlow()

    private val _isRootAccessGranted = MutableStateFlow(false)
    val isRootAccessGranted: StateFlow<Boolean> = _isRootAccessGranted.asStateFlow()

    fun isDeviceRooted(): Boolean {
        val rooted = isDeviceRootedInternal() || _isRooted.value
        _isRooted.value = rooted
        return rooted
    }

    private fun isDeviceRootedInternal(): Boolean {
        return suBinaryPaths.any { path ->
            try {
                File(path).exists()
            } catch (e: Exception) {
                false
            }
        }
    }

    fun setRootOverrideForTesting(isRooted: Boolean, isGranted: Boolean = isRooted) {
        _isRooted.value = isRooted
        _isRootAccessGranted.value = isGranted
    }

    suspend fun requestRootPermission(): Boolean = withContext(Dispatchers.IO) {
        if (!isDeviceRooted()) {
            _isRootAccessGranted.value = false
            return@withContext false
        }
        val result = execRoot("id", timeoutSeconds = 5)
        val granted = result.exitCode == 0 && (result.stdout.contains("uid=0") || result.output.contains("root"))
        _isRootAccessGranted.value = granted
        return@withContext granted
    }

    suspend fun execRoot(command: String, timeoutSeconds: Long = 10): ShellResult = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            return@withContext ShellResult(command, 0, "", "", "")
        }

        try {
            val processBuilder = ProcessBuilder("su", "-c", trimmed)
                .redirectErrorStream(false)

            val process = processBuilder.start()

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

            val completed = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            val exitCode = if (completed) {
                try { process.exitValue() } catch (_: Exception) { -1 }
            } else {
                try { process.destroyForcibly() } catch (_: Exception) {}
                -1
            }

            val stdoutStr = stdoutBuilder.toString().trim()
            val stderrStr = stderrBuilder.toString().trim()
            val combinedOutput = when {
                !completed -> "Root command timed out after $timeoutSeconds seconds.\n$stdoutStr\n$stderrStr".trim()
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
            val errorMsg = "Exception executing root command '$trimmed': ${e.message}"
            ShellResult(trimmed, -1, "", errorMsg, errorMsg)
        }
    }
}
