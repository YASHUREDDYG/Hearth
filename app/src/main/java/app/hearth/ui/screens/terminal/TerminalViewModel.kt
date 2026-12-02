package app.hearth.ui.screens.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.core.model.TerminalOutputLine
import app.hearth.server.manager.TerminalManager
import app.hearth.server.shell.RealShellEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TerminalViewModel @Inject constructor(
    private val terminalManager: TerminalManager,
    private val realShellEngine: RealShellEngine
) : ViewModel() {

    val outputLines: StateFlow<List<TerminalOutputLine>> = terminalManager.outputHistory

    fun executeCommand(command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return

        if (trimmed == "clear") {
            terminalManager.clearConsole()
            return
        }

        viewModelScope.launch {
            if (realShellEngine.validateCommand(trimmed)) {
                realShellEngine.executeCommand(trimmed)
                terminalManager.executeCommand(trimmed)
            } else {
                terminalManager.executeCommand(trimmed)
            }
        }
    }

    fun clearConsole() {
        terminalManager.clearConsole()
    }
}
