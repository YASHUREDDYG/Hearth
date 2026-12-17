package app.hearth.ui.components

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.core.model.NodeEndpoint
import app.hearth.core.model.NodeType
import app.hearth.ui.rememberHearthHaptics

@Composable
fun HearthServerEngineCard(
    isServerRunning: Boolean,
    deviceIp: String,
    port: Int,
    sessionPin: String,
    onToggleServer: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    activeUrl: String = "",
    isGlobalTunnelActive: Boolean = false,
    globalTunnelUrl: String = "",
    isConnecting: Boolean = false,
    nodeEndpoints: List<NodeEndpoint> = emptyList(),
    onToggleGlobalTunnel: ((Boolean) -> Unit)? = null,
    showDiagnosticsDialog: Boolean = false,
    onOpenDiagnostics: (() -> Unit)? = null,
    onDismissDiagnostics: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var reveal by remember(sessionPin, isServerRunning) { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Boolean?>(null) }
    var timeout by remember { mutableStateOf(false) }
    val ip = deviceIp.takeIf { android.util.Patterns.IP_ADDRESS.matcher(it).matches() && it != "0.0.0.0" && !it.startsWith("127.") }
    val url = activeUrl.takeIf { value ->
        val uri = android.net.Uri.parse(value)
        uri.scheme in listOf("http", "https") && uri.host?.let { host ->
            !host.startsWith("127.") && host !in setOf("localhost", "0.0.0.0", "[::1]", "[::]") &&
                android.util.Patterns.IP_ADDRESS.matcher(host.removeSurrounding("[", "]")).matches()
        } == true
    } ?: ip?.let { "http://$it:$port" }
    fun copy(value: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Hearth", value))
        Toast.makeText(context, "Address copied", Toast.LENGTH_SHORT).show()
    }
    fun change(start: Boolean) {
        timeout = false
        pending = start
        onToggleServer(start)
    }
    LaunchedEffect(pending, isServerRunning) {
        if (pending == null) return@LaunchedEffect
        if (pending != isServerRunning) {
            kotlinx.coroutines.delay(10000)
            timeout = true
        }
        pending = null
    }
    LaunchedEffect(reveal) {
        if (reveal) { kotlinx.coroutines.delay(20000); reveal = false }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Stop server?") }, text = { Text("Connected devices will lose access.") },
        confirmButton = { TextButton(onClick = { confirm = false; change(false) }) { Text("Stop server") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), shadowElevation = 0.dp, color = Color.White.copy(alpha = .32f),
        border = BorderStroke(1.dp, Color.White)) {
        Column(Modifier.background(Brush.linearGradient(listOf(Color(0x8FFFFFFF), Color(0x4DFFFFFF), Color(0x75FFFFFF)))).padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isServerRunning) Icons.Rounded.CheckCircle else Icons.Rounded.PauseCircle, null,
                    tint = if (isServerRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary)
                Text(if (isServerRunning) "Server running" else "Server stopped", Modifier.weight(1f).padding(start = 8.dp),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { details = true; onOpenDiagnostics?.invoke() }) {
                    Icon(Icons.Rounded.NetworkCheck, "Network diagnostics")
                }
            }
            if (!compact) Text(if (!isServerRunning) "Start the server to connect from another device on your Wi-Fi."
                else if (url == null) "Connect to Wi-Fi for a dashboard address." else "Connect on the same Wi-Fi",
                color = MaterialTheme.colorScheme.secondary)
            if (isServerRunning) {
                if (url != null) {
                    if (!compact) Text("Dashboard address", style = MaterialTheme.typography.labelMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(url, Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 15.sp)
                        IconButton(onClick = { copy(url) }) { Icon(Icons.Rounded.ContentCopy, "Copy address") }
                    }
                }
                if (!compact) HorizontalDivider()
                if (!compact) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Session PIN", Modifier.weight(1f))
                    Text(if (reveal) sessionPin else "••••••", fontFamily = FontFamily.Monospace)
                    IconButton(onClick = { reveal = !reveal }) {
                        Icon(if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (reveal) "Hide PIN" else "Show PIN")
                    }
                }
            }
            if (timeout) Text("No confirmation received. Check diagnostics and retry.", color = MaterialTheme.colorScheme.error)
            val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            if (isServerRunning) OutlinedButton(onClick = { confirm = true }, modifier = button, enabled = pending == null,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)) {
                Text(if (pending == false) "Stopping…" else "Stop server", color = MaterialTheme.colorScheme.error)
            } else Button(onClick = { change(true) }, modifier = button, enabled = pending == null) {
                Text(if (pending == true) "Starting…" else "Start server")
            }
            if (isConnecting) Text("Connecting tunnel…")
            if (isGlobalTunnelActive && globalTunnelUrl.isNotBlank()) {
                TextButton(onClick = { copy(globalTunnelUrl) }) { Text("Copy public link") }
                if (onToggleGlobalTunnel != null) TextButton(onClick = { onToggleGlobalTunnel(false) }) { Text("Stop tunnel") }
            }
        }
    }
    if (details || showDiagnosticsDialog) AlertDialog(
        onDismissRequest = { details = false; onDismissDiagnostics?.invoke() },
        title = { Text("Network diagnostics") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(if (isServerRunning) "Server running on port $port" else "Server stopped")
                Text("Use the same trusted Wi-Fi network. Guest networks may isolate devices.")
                if (isServerRunning) nodeEndpoints.forEach { endpoint ->
                    NodeEndpointRow(endpoint, true, ::copy)
                }
                if (isGlobalTunnelActive) Text(globalTunnelUrl)
            }
        },
        confirmButton = { TextButton(onClick = { details = false; onDismissDiagnostics?.invoke() }) { Text("Close") } })
}

@Composable
fun NodeEndpointRow(
    endpoint: NodeEndpoint,
    isServerRunning: Boolean,
    onCopyUrl: (String) -> Unit
) {
    val (icon, title) = when (endpoint.type) {
        NodeType.WIFI -> Pair(Icons.Rounded.Wifi, "📶 Wi-Fi Endpoint (${endpoint.interfaceName})")
        NodeType.HOTSPOT -> Pair(Icons.Rounded.WifiTethering, "📲 Hotspot Endpoint (${endpoint.interfaceName})")
        NodeType.CELLULAR -> Pair(Icons.Rounded.SignalCellular4Bar, "🌐 Cellular 4G/5G Node (${endpoint.interfaceName})")
        NodeType.TETHERING -> Pair(Icons.Rounded.Usb, "⚡ USB / BT Tether Node (${endpoint.interfaceName})")
        NodeType.MDNS -> Pair(Icons.Rounded.Dns, "🏷️ mDNS ZeroConf Node (local)")
        NodeType.GLOBAL_RELAY -> Pair(Icons.Rounded.Public, "🌐 Global P2P HTTPS Relay")
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCopyUrl(endpoint.url) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isServerRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = endpoint.status,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = endpoint.url,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isServerRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            IconButton(
                onClick = { onCopyUrl(endpoint.url) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy Node Endpoint URL",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
