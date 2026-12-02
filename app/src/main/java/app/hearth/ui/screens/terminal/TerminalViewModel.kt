package app.hearth.ui.screens.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hearth.core.model.TerminalOutputLine
import app.hearth.core.root.RootShellManager
import app.hearth.server.manager.TerminalManager
import app.hearth.server.shell.RealShellEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TerminalViewModel @Inject constructor(
    private val terminalManager: TerminalManager,
    private val realShellEngine: RealShellEngine,
    private val rootShellManager: RootShellManager
) : ViewModel() {

    val outputLines: StateFlow<List<TerminalOutputLine>> = terminalManager.outputHistory
    val useRoot: StateFlow<Boolean> = realShellEngine.useRoot
    val isRooted: StateFlow<Boolean> = rootShellManager.isRooted

    fun toggleUseRoot(enabled: Boolean) {
        try {
            realShellEngine.setUseRoot(enabled)
            terminalManager.setUseRoot(enabled)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun executeCommand(command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return

        if (trimmed == "clear") {
            try {
                terminalManager.clearConsole()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return
        }

        viewModelScope.launch {
            try {
                if (realShellEngine.validateCommand(trimmed)) {
                    realShellEngine.executeCommand(trimmed)
                    terminalManager.executeCommand(trimmed)
                } else {
                    terminalManager.executeCommand(trimmed)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearConsole() {
        try {
            terminalManager.clearConsole()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
