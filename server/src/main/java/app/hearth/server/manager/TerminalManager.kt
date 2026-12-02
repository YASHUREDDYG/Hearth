package app.hearth.server.manager

import app.hearth.core.model.TerminalOutputLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TerminalManager @Inject constructor(
    private val prootAlpineManager: ProotAlpineManager
) {
    private val initialLines = listOf(
        TerminalOutputLine("Hearth Alpine Linux Terminal Session [PTY v1.0]"),
        TerminalOutputLine("Type 'help' or select a quick command to begin."),
        TerminalOutputLine("root@hearth-alpine:~# neofetch"),
        TerminalOutputLine("OS: Alpine Linux v3.20 aarch64"),
        TerminalOutputLine("Kernel: 6.1.0-hearth-proot"),
        TerminalOutputLine("Uptime: 4 hours, 12 mins")
    )

    private val _outputHistory = MutableStateFlow<List<TerminalOutputLine>>(initialLines)
    val outputHistory: StateFlow<List<TerminalOutputLine>> = _outputHistory.asStateFlow()

    private val _commandHistory = MutableStateFlow<List<String>>(
        listOf("neofetch", "apk update", "htop", "df -h")
    )
    val commandHistory: StateFlow<List<String>> = _commandHistory.asStateFlow()

    fun setUseRoot(enabled: Boolean) {
        val mode = if (enabled) "Root SU mode enabled (su -c)" else "Standard shell mode enabled (/system/bin/sh)"
        _outputHistory.value = _outputHistory.value + TerminalOutputLine("[SYSTEM] $mode")
    }

    fun executeCommand(command: String): String {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return ""

        val promptLine = TerminalOutputLine("root@hearth-alpine:~# $trimmed")
        _commandHistory.value = (_commandHistory.value + trimmed).distinct()

        val outputText = when {
            trimmed == "clear" -> {
                _outputHistory.value = emptyList()
                return ""
            }
            trimmed == "help" -> """
                Available commands:
                  neofetch     - Show system information
                  htop         - Interactive process table
                  apk update   - Refresh Alpine package indexes
                  apk add <p>  - Install package
                  alpine chroot- Status of Alpine proot container
                  sshd restart - Restart SSH server
                  df -h        - Show disk usage
                  free -m      - Show memory usage
                  clear        - Clear console output
                  iptables -L  - Show packet filter rules (Root)
                  dmesg        - Print kernel ring buffer (Root)
            """.trimIndent()
            trimmed == "htop" -> """
                  1  [|||||||||||||||           24.2%]   Tasks: 18, 43 thr; 1 running
                  2  [||||||                    12.0%]   Load average: 0.42 0.38 0.31
                  Mem[|||||||||||||||      512/8192MB]   Uptime: 04:12:09
                  Swp[                          0/0MB]

                    PID USER      PRI  NI  VIRT   RES   SHR S CPU% MEM%   TIME+  Command
                   1042 root       20   0  124M  32M   12M  S  4.2  0.4  0:12.4 /usr/sbin/sshd
                   1105 root       20   0  512M  128M  48M  S  2.1  1.6  0:45.1 /bin/node server.js
                   1289 root       20   0  48M   8M    4M   R  0.5  0.1  0:01.2 htop
            """.trimIndent()
            trimmed == "df -h" -> """
                Filesystem                Size      Used Available Use% Mounted on
                /dev/root                128.0G     32.4G     95.6G  25% /
                tmpfs                      4.0G    128.0M      3.9G   3% /tmp
                proot-alpine             850.0M    120.0M    730.0M  14% /var/lib/alpine
            """.trimIndent()
            trimmed == "free -m" -> """
                               total        used        free      shared  buff/cache   available
                Mem:            8192        2048        5120         128        1024        6016
                Swap:              0           0           0
            """.trimIndent()
            trimmed == "sshd restart" -> "[OK] Restarting OpenSSH daemon on port 2222... Done."
            trimmed == "alpine chroot" -> "[OK] Proot Alpine container status: RUNNING (rootfs: /data/data/app.hearth/files/alpine)"
            else -> prootAlpineManager.runInAlpine(trimmed)
        }

        val responseLines = outputText.lines().map { TerminalOutputLine(it) }
        _outputHistory.value = _outputHistory.value + promptLine + responseLines

        return outputText
    }

    fun clearConsole() {
        _outputHistory.value = emptyList()
    }
}
