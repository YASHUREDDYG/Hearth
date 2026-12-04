package app.hearth.ui.screens.settings

import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun RuntimeToolsCard() {
    val context = LocalContext.current
    val permission = "com.termux.permission.RUN_COMMAND"
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var message by rememberSaveable { mutableStateOf("") }
    val actions = mapOf(
        "Open Alpine Linux" to "alpine",
        "Start SSH and SFTP" to "ssh",
        "Open a static site tunnel" to "tunnel",
        "Run a peer diagnostic" to "peer",
        "Chat with a local GGUF model" to "chat",
        "Start a deployment webhook" to "deploy"
    )

    fun launch(action: String) {
        try {
            val script = context.assets.open("runtime/$action.sh").bufferedReader().use { it.readText() }
            val intent = Intent("com.termux.RUN_COMMAND")
                .setClassName("com.termux", "com.termux.app.RunCommandService")
                .putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                .putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-ec", script))
                .putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                .putExtra("com.termux.RUN_COMMAND_SESSION_ACTION", "0")
            check(context.startService(intent) != null) { "Install and open Termux first." }
            message = "Request sent. Open Termux to view the session."
        } catch (error: Exception) {
            message = error.localizedMessage ?: "Could not open Termux."
        }
    }
    val permissionRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pending
        pending = null
        if (granted && action != null) launch(action)
        else message = "Install Termux and grant Hearth permission to run commands."
    }
    Card {
        Column(Modifier.padding(16.dp)) {
            Text("Termux tools", style = MaterialTheme.typography.titleMedium)
            Text("Open Termux once and enable allow-external-apps in ~/.termux/termux.properties. Each tool opens a terminal session.")
            actions.forEach { (label, action) ->
                TextButton(onClick = {
                    if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) launch(action)
                    else {
                        pending = action
                        permissionRequest.launch(permission)
                    }
                }) { Text(label) }
            }
            if (message.isNotEmpty()) Text(message)
        }
    }
}
