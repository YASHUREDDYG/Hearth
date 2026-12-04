package app.hearth.server.manager

import app.hearth.core.model.TerminalOutputLine
import app.hearth.server.shell.RealShellEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TerminalManager @Inject constructor(
    private val shellEngine: RealShellEngine
) {
    private val _outputHistory = MutableStateFlow(
        listOf(TerminalOutputLine("Hearth safe diagnostic shell. Commands are restricted."))
    )
    val outputHistory: StateFlow<List<TerminalOutputLine>> = _outputHistory.asStateFlow()

    private val _commandHistory = MutableStateFlow<List<String>>(emptyList())
    val commandHistory: StateFlow<List<String>> = _commandHistory.asStateFlow()

    fun report(message: String) { _outputHistory.value = (_outputHistory.value + TerminalOutputLine(message, isError = true)).takeLast(500) }

    fun setUseRoot(enabled: Boolean) {
        shellEngine.setUseRoot(enabled)
        val mode = if (enabled) "Root mode requested. Root access is used only when granted by the device." else "Standard read-only diagnostics enabled."
        _outputHistory.value = _outputHistory.value + TerminalOutputLine("[SYSTEM] $mode")
    }

    suspend fun executeCommand(command: String): String {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed == "clear") {
            clearConsole()
            return ""
        }

        _commandHistory.value = (_commandHistory.value + trimmed).distinct().takeLast(100)
        val result = shellEngine.executeCommand(trimmed)
        val prompt = TerminalOutputLine("hearth$ $trimmed")
        val outputLines = result.output.lineSequence()
            .filter { it.isNotBlank() }
            .map { TerminalOutputLine(it, isError = result.exitCode != 0) }
            .toList()
        _outputHistory.value = (_outputHistory.value + prompt + outputLines).takeLast(500)
        return result.output
    }

    fun clearConsole() {
        _outputHistory.value = emptyList()
    }
}
