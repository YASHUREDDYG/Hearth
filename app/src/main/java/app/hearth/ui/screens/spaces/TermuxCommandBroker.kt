package app.hearth.ui.screens.spaces

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Fixed, auditable runtime bridge. No user text is ever interpolated into a command. */
class TermuxCommandBroker(private val context: Context) {
    private val _requested = MutableStateFlow<Set<String>>(emptySet())
    val requested: StateFlow<Set<String>> = _requested.asStateFlow()

    fun available(): Boolean = context.packageManager.getLaunchIntentForPackage("com.termux") != null &&
        context.checkSelfPermission("com.termux.permission.RUN_COMMAND") == PackageManager.PERMISSION_GRANTED

    fun start(service: String): Result<Unit> = runCatching {
        require(available()) { "Install Termux and grant Hearth the Run Command permission first." }
        val command = when (service) {
            "ssh" -> "pkg install -y openssh; ssh-keygen -A; exec sshd -D -e -p 8022 -o PasswordAuthentication=no -o AllowTcpForwarding=no"
            "alpine" -> "pkg install -y proot-distro; proot-distro install alpine || true; exec proot-distro login alpine -- /bin/sh"
            "cloudflare" -> "pkg install -y cloudflared; exec cloudflared tunnel --url http://127.0.0.1:8088"
            else -> error("Unknown runtime")
        }
        send(command)
        _requested.value += service
    }

    fun stop(service: String): Result<Unit> = runCatching {
        require(available()) { "Install Termux and grant Hearth the Run Command permission first." }
        val pattern = when (service) {
            "ssh" -> "sshd -D -e -p 8022"
            "alpine" -> "proot-distro login alpine"
            "cloudflare" -> "cloudflared tunnel"
            else -> error("Unknown runtime")
        }
        send("pkill -f -- '$pattern' || true")
        _requested.value -= service
    }

    private fun send(command: String) {
        val intent = Intent("com.termux.RUN_COMMAND")
            .setClassName("com.termux", "com.termux.app.RunCommandService")
            .putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            .putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-ec", command))
            .putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            .putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
        context.startService(intent)
    }
}
