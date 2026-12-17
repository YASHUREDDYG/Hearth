package app.hearth.core.root

import app.hearth.core.model.ShellResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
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

    private val _rootMessage = MutableStateFlow("Root access has not been requested")
    val rootMessage = _rootMessage.asStateFlow()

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
                File(path).canExecute()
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
        _rootMessage.value = "Waiting for your root manager…"
        val result = execRoot("id", timeoutSeconds = 30)
        val granted = result.exitCode == 0 && Regex("(^|\\s)uid=0(?:\\D|$)").containsMatchIn(result.stdout)
        _isRootAccessGranted.value = granted
        if (granted) _isRooted.value = true
        _rootMessage.value = if (granted) "Root access granted" else
            "Root access unavailable. A working su installation and a grant from your root manager are required. " + result.output.take(160)
        return@withContext granted
    }

    suspend fun execRoot(command: String, timeoutSeconds: Long = 10): ShellResult = withContext(Dispatchers.IO) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) {
            return@withContext ShellResult(command, 0, "", "", "")
        }

        try {
            val processBuilder = ProcessBuilder(suBinaryPaths.firstOrNull { File(it).canExecute() } ?: "su", "-c", trimmed)
                .redirectErrorStream(true)

            val process = processBuilder.start()
            val captured = ByteArrayOutputStream()
            val outputTruncated = AtomicBoolean(false)
            val outputReader = Thread {
                process.inputStream.use { stream ->
                    val buffer = ByteArray(4096)
                    var stored = 0
                    while (true) {
                        val count = stream.read(buffer)
                        if (count <= 0) break
                        val writable = minOf(count, MAX_ROOT_OUTPUT_BYTES - stored)
                        if (writable > 0) {
                            captured.write(buffer, 0, writable)
                            stored += writable
                        }
                        if (writable < count) outputTruncated.set(true)
                    }
                }
            }.apply {
                isDaemon = true
                name = "HearthRootCommandOutput"
                start()
            }

            val completed = process.waitFor(timeoutSeconds.coerceIn(1L, MAX_ROOT_TIMEOUT_SECONDS), TimeUnit.SECONDS)
            val exitCode = if (completed) {
                try { process.exitValue() } catch (_: Exception) { -1 }
            } else {
                try { process.destroyForcibly() } catch (_: Exception) {}
                -1
            }
            outputReader.join(ROOT_OUTPUT_READER_JOIN_MS)

            val stdoutStr = captured.toString(Charsets.UTF_8.name()).trim()
            val combinedOutput = when {
                !completed -> "Root command timed out after ${timeoutSeconds.coerceIn(1L, MAX_ROOT_TIMEOUT_SECONDS)} seconds.\n$stdoutStr".trim()
                outputTruncated.get() -> "$stdoutStr\nOutput truncated.".trim()
                stdoutStr.isNotEmpty() -> stdoutStr
                else -> "(no output)"
            }

            ShellResult(
                command = trimmed,
                exitCode = exitCode,
                stdout = stdoutStr,
                stderr = if (exitCode == 0) "" else stdoutStr,
                output = combinedOutput
            )
        } catch (e: Exception) {
            val errorMsg = "Exception executing root command '$trimmed': ${e.message}"
            ShellResult(trimmed, -1, "", errorMsg, errorMsg)
        }
    }

    private companion object {
        const val MAX_ROOT_OUTPUT_BYTES = 64 * 1024
        const val MAX_ROOT_TIMEOUT_SECONDS = 60L
        const val ROOT_OUTPUT_READER_JOIN_MS = 250L
    }
}
