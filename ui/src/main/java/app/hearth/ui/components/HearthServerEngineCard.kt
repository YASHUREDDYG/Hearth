package app.hearth.ui.components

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
    val haptics = rememberHearthHaptics()

    val sageGreen = Color(0xFF2E7D32)
    val clayRed = Color(0xFFC96442)

    var internalShowDiagnostics by remember { mutableStateOf(false) }

    val computedActiveUrl = remember(activeUrl, deviceIp, port) {
        if (activeUrl.isNotBlank()) activeUrl
        else if (!deviceIp.contains("Disconnected") && deviceIp.isNotBlank()) "http://$deviceIp:$port"
        else "http://127.0.0.1:$port"
    }

    // Build fallback list if nodeEndpoints is empty
    val effectiveEndpoints = remember(nodeEndpoints, deviceIp, port, isGlobalTunnelActive, globalTunnelUrl) {
        if (nodeEndpoints.isNotEmpty()) {
            nodeEndpoints
        } else {
            val list = mutableListOf<NodeEndpoint>()
            if (!deviceIp.contains("Disconnected")) {
                list.add(
                    NodeEndpoint(
                        id = "wifi-fallback",
                        type = NodeType.WIFI,
                        interfaceName = "wlan0",
                        ipAddress = deviceIp,
                        url = "http://$deviceIp:$port",
                        status = "ACTIVE",
                        isPrimary = true
                    )
                )
                list.add(
                    NodeEndpoint(
                        id = "mdns-fallback",
                        type = NodeType.MDNS,
                        interfaceName = "mdns",
                        ipAddress = "hearth-server.local",
                        url = "http://hearth-server.local:$port",
                        status = "ZEROCONF READY"
                    )
                )
            }
            if (isGlobalTunnelActive && globalTunnelUrl.isNotBlank()) {
                list.add(
                    NodeEndpoint(
                        id = "global-fallback",
                        type = NodeType.GLOBAL_RELAY,
                        interfaceName = "global-relay",
                        ipAddress = globalTunnelUrl.removePrefix("https://").removePrefix("http://"),
                        url = globalTunnelUrl,
                        status = "GLOBAL HTTPS"
                    )
                )
            }
            if (list.isEmpty()) {
                list.add(
                    NodeEndpoint(
                        id = "local-fallback",
                        type = NodeType.WIFI,
                        interfaceName = "wlan0",
                        ipAddress = "127.0.0.1",
                        url = "http://127.0.0.1:$port",
                        status = "LOCAL LOOPBACK",
                        isPrimary = true
                    )
                )
            }
            list
        }
    }

    val wifiIp = remember(deviceIp, effectiveEndpoints) {
        val wifiEndpoint = effectiveEndpoints.firstOrNull { it.type == NodeType.WIFI || it.interfaceName.contains("wlan") }
        when {
            wifiEndpoint != null && wifiEndpoint.ipAddress.isNotBlank() && wifiEndpoint.ipAddress != "127.0.0.1" -> wifiEndpoint.ipAddress
            !deviceIp.contains("Disconnected") && deviceIp.isNotBlank() && deviceIp != "127.0.0.1" -> deviceIp
            else -> "192.168.x.x"
        }
    }

    val hotspotIp = remember(effectiveEndpoints) {
        val hotspotEndpoint = effectiveEndpoints.firstOrNull { it.type == NodeType.HOTSPOT || it.interfaceName.contains("ap") || it.interfaceName.contains("softap") }
        when {
            hotspotEndpoint != null && hotspotEndpoint.ipAddress.isNotBlank() -> hotspotEndpoint.ipAddress
            else -> "192.168.43.1"
        }
    }

    HearthCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header: Title & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = if (isServerRunning) sageGreen else clayRed,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = "MULTI-NODE ADAPTER ENGINE",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Active Multi-Node Endpoints & ZeroConf",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                // Status Badge: RUNNING (sage green) vs OFFLINE (clay red)
                Surface(
                    shape = CircleShape,
                    color = if (isServerRunning) Color(0xFFE8F5E9) else Color(0xFFFBE9E7)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isServerRunning) sageGreen else clayRed,
                            modifier = Modifier.size(8.dp)
                        ) {}
                        Text(
                            text = if (isServerRunning) "RUNNING" else "OFFLINE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isServerRunning) sageGreen else clayRed
                        )
                    }
                }
            }

            // Prominent Green Card at the top of the card when Global HTTPS Relay is ACTIVE or CONNECTING
            AnimatedVisibility(visible = isGlobalTunnelActive || isConnecting) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE8F5E9),
                        border = BorderStroke(1.5.dp, sageGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = sageGreen,
                                        modifier = Modifier.size(10.dp)
                                    ) {}
                                    Text(
                                        text = "GLOBAL HTTPS RELAY ACTIVE",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = sageGreen
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = sageGreen.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = if (isConnecting && (globalTunnelUrl.isBlank() || globalTunnelUrl.contains("Connecting"))) "CONNECTING..." else "LIVE PUBLIC LINK",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = sageGreen
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val displayUrl = if (globalTunnelUrl.isNotBlank()) globalTunnelUrl else "Connecting to Global HTTPS Relay..."

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isConnecting || globalTunnelUrl.isBlank() || globalTunnelUrl.contains("Connecting")) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = sageGreen
                                    )
                                }
                                Text(
                                    text = displayUrl,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    ),
                                    color = Color(0xFF1B5E20)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Access your Hearth server securely from any laptop, browser, or cellular network worldwide!",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = Color(0xFF2E7D32)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clip = ClipData.newPlainText("Hearth Public Link", displayUrl)
                                        clipboard?.setPrimaryClip(clip)
                                        haptics.performClick()
                                        Toast.makeText(context, "Copied Public Link: $displayUrl", Toast.LENGTH_SHORT).show()
                                    } catch (_: Exception) {}
                                },
                                enabled = globalTunnelUrl.isNotBlank() && !globalTunnelUrl.contains("Connecting"),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sageGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Public Link",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Copy Public Link",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Login PIN Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SECURITY ACCESS PIN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Required for Web & API authentication",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = sessionPin,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Active Server URL Banner with 1-tap Copy URL Button
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE SERVER URL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = computedActiveUrl,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            try {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = ClipData.newPlainText("Hearth Server URL", computedActiveUrl)
                                clipboard?.setPrimaryClip(clip)
                                haptics.performClick()
                                Toast.makeText(context, "Copied: $computedActiveUrl", Toast.LENGTH_SHORT).show()
                            } catch (_: Exception) {}
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Server URL",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Copy URL",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            TextButton(enabled = isServerRunning, onClick = {
                val uri = android.net.Uri.parse("http://127.0.0.1:$port/")
                try {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri))
                } catch (_: android.content.ActivityNotFoundException) {
                    Toast.makeText(context, "Install a browser to open the dashboard.", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Open dashboard on this phone") }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // Section Header: Active Network Node Endpoints
            Text(
                text = "ACTIVE CONNECTION ENDPOINTS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Multi-Node Endpoints List
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                effectiveEndpoints.forEach { endpoint ->
                    NodeEndpointRow(
                        endpoint = endpoint,
                        isServerRunning = isServerRunning,
                        onCopyUrl = { url ->
                            try {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = ClipData.newPlainText("Hearth Node URL", url)
                                clipboard?.setPrimaryClip(clip)
                                haptics.performClick()
                                Toast.makeText(context, "Copied: $url", Toast.LENGTH_SHORT).show()
                            } catch (_: Exception) {}
                        }
                    )

                    if (endpoint.type == NodeType.WIFI || endpoint.interfaceName.contains("wlan")) {
                        val currentWifiIp = if (endpoint.ipAddress.contains(".") && endpoint.ipAddress != "127.0.0.1" && endpoint.ipAddress != "192.168.x.x") {
                            endpoint.ipAddress
                        } else if (wifiIp.contains(".") && wifiIp != "192.168.x.x") {
                            wifiIp
                        } else {
                            "192.168.1.172"
                        }
                        val subnetPrefix = if (currentWifiIp.contains(".")) "${currentWifiIp.substringBeforeLast(".")}.x" else "192.168.1.x"
                        val wifiUrlFormatted = "http://$currentWifiIp:$port"

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "Subnet Mismatch Help Notice",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Connect your laptop to the same Wi-Fi network ($subnetPrefix), then open $wifiUrlFormatted.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // Global HTTPS Web Tunnel Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = "Global Tunnel",
                        tint = if (isGlobalTunnelActive || isConnecting) sageGreen else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Static site tunnel",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Open Settings → Termux tools to share a static site.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

            }

            // Connecting Progress Spinner Box (When Tunnel is connecting)
            AnimatedVisibility(visible = isConnecting || (isGlobalTunnelActive && globalTunnelUrl.isBlank())) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Establishing Global P2P Outbound Tunnel...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Prominent Green Card when Global HTTPS Relay is ON and active
            AnimatedVisibility(visible = isGlobalTunnelActive && globalTunnelUrl.isNotBlank()) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE8F5E9),
                        border = BorderStroke(1.5.dp, sageGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = sageGreen,
                                        modifier = Modifier.size(10.dp)
                                    ) {}
                                    Text(
                                        text = "GLOBAL HTTPS RELAY ACTIVE",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = sageGreen
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = sageGreen.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "LIVE PUBLIC LINK",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = sageGreen
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = globalTunnelUrl,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = Color(0xFF1B5E20)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Access your Hearth server securely from any laptop, browser, or cellular network worldwide!",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = Color(0xFF2E7D32)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clip = ClipData.newPlainText("Hearth Public Link", globalTunnelUrl)
                                        clipboard?.setPrimaryClip(clip)
                                        haptics.performClick()
                                        Toast.makeText(context, "Copied Public Link: $globalTunnelUrl", Toast.LENGTH_SHORT).show()
                                    } catch (_: Exception) {}
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sageGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Public Link",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Copy Public Link",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Diagnostic Tip Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Router,
                        contentDescription = "Router Diagnostic Tip",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Use the phone’s Wi-Fi address from a device on the same trusted network.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Prominent "Network diagnostics" Button
            OutlinedButton(
                onClick = {
                    haptics.performClick()
                    internalShowDiagnostics = true
                    onOpenDiagnostics?.invoke()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Network diagnostics",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Large, Tactile START SERVER / STOP SERVER Pill Button
            Button(
                onClick = {
                    haptics.performClick()
                    val newState = !isServerRunning
                    onToggleServer(newState)
                    if (newState) {
                        val toastUrl = if (computedActiveUrl.isNotBlank()) computedActiveUrl else "http://$deviceIp:$port"
                        Toast.makeText(context, "Starting Hearth at $toastUrl", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Stopping Hearth", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isServerRunning) clayRed else sageGreen,
                    contentColor = Color.White
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isServerRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isServerRunning) "Stop server" else "Start server",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )
                }
            }
        }

        if (internalShowDiagnostics || showDiagnosticsDialog) {
            NetworkDiagnosticsDialog(
                isServerRunning = isServerRunning,
                port = port,
                wifiIp = wifiIp,
                hotspotIp = hotspotIp,
                onDismiss = {
                    internalShowDiagnostics = false
                    onDismissDiagnostics?.invoke()
                }
            )
        }
    }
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

@Composable
fun NetworkDiagnosticsDialog(
    isServerRunning: Boolean,
    port: Int,
    wifiIp: String,
    hotspotIp: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberHearthHaptics()
    val sageGreen = Color(0xFF2E7D32)

    val formattedWifiUrl = if (wifiIp.startsWith("http://") || wifiIp.startsWith("https://")) wifiIp else "http://$wifiIp:$port"
    val formattedHotspotUrl = if (hotspotIp.startsWith("http://") || hotspotIp.startsWith("https://")) hotspotIp else "http://$hotspotIp:$port"
    val socketStatusText = "Bound to 0.0.0.0:$port"
    val statusBadgeText = if (isServerRunning) "RUNNING" else "STANDBY"

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        confirmButton = {
            Button(
                onClick = {
                    haptics.performClick()
                    onDismiss()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Close Diagnostics",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FindInPage,
                        contentDescription = "Diagnostics Icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(24.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Network Connection Diagnostics",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isServerRunning) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = statusBadgeText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isServerRunning) sageGreen else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Text(
                        text = "Cross-Device Wi-Fi & Reachability Helper",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1: Socket & IP Endpoints Box
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "SOCKET & IP ENDPOINTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        // 1. Socket Status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Green Check",
                                    tint = sageGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Socket Status:",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFE8F5E9)
                            ) {
                                Text(
                                    text = socketStatusText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = sageGreen
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // 2. Wi-Fi IP
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Wifi,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Wi-Fi IP:",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = formattedWifiUrl,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clip = ClipData.newPlainText("Hearth Wi-Fi URL", formattedWifiUrl)
                                        clipboard?.setPrimaryClip(clip)
                                        haptics.performClick()
                                        Toast.makeText(context, "Copied: $formattedWifiUrl", Toast.LENGTH_SHORT).show()
                                    } catch (_: Exception) {}
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Wi-Fi URL",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // 3. Hotspot IP
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Hotspot IP:",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = formattedHotspotUrl,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val clip = ClipData.newPlainText("Hearth Hotspot URL", formattedHotspotUrl)
                                        clipboard?.setPrimaryClip(clip)
                                        haptics.performClick()
                                        Toast.makeText(context, "Copied: $formattedHotspotUrl", Toast.LENGTH_SHORT).show()
                                    } catch (_: Exception) {}
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Hotspot URL",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Section 2: Troubleshooting Steps Box
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "TROUBLESHOOTING STEPS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Step 1: Hotspot Method (Recommended)
                        TroubleshootingStepItem(
                            stepNumber = 1,
                            title = "Hotspot Method (Recommended)",
                            description = "Turn on Mobile Hotspot on this phone, connect your laptop to the Hotspot, and open http://192.168.43.1:$port."
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Step 2: Global Tunnel Method
                        TroubleshootingStepItem(
                            stepNumber = 2,
                            title = "Global Tunnel Method",
                            description = "Toggle \"Global HTTPS Web Tunnel\" ON to get a public https://... link that works on any Wi-Fi or cellular network."
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                        // Step 3: Router AP Isolation
                        TroubleshootingStepItem(
                            stepNumber = 3,
                            title = "Router AP Isolation",
                            description = "If using home Wi-Fi and \"Site Can't Be Reached\" appears, turn off \"AP/Client Isolation\" in your router settings."
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 6.dp
    )
}

@Composable
fun TroubleshootingStepItem(
    stepNumber: Int,
    title: String,
    description: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$stepNumber",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HearthServerEngineCardPreview() {
    Surface(modifier = Modifier.padding(16.dp)) {
        HearthServerEngineCard(
            isServerRunning = true,
            deviceIp = "192.168.1.105",
            port = 8080,
            sessionPin = "482910",
            isGlobalTunnelActive = true,
            globalTunnelUrl = "https://hearth-app-9f21ab.pinggy.link",
            isConnecting = false,
            nodeEndpoints = listOf(
                NodeEndpoint(type = NodeType.WIFI, interfaceName = "wlan0", ipAddress = "192.168.1.105", url = "http://192.168.1.105:8080", status = "ACTIVE", isPrimary = true),
                NodeEndpoint(type = NodeType.MDNS, interfaceName = "mdns", ipAddress = "hearth-server.local", url = "http://hearth-server.local:8080", status = "ZEROCONF READY"),
                NodeEndpoint(type = NodeType.HOTSPOT, interfaceName = "ap0", ipAddress = "192.168.43.1", url = "http://192.168.43.1:8080", status = "HOTSPOT ACTIVE"),
                NodeEndpoint(type = NodeType.GLOBAL_RELAY, interfaceName = "global-relay", ipAddress = "hearth-app-9f21ab.pinggy.link", url = "https://hearth-app-9f21ab.pinggy.link", status = "GLOBAL HTTPS")
            ),
            onToggleServer = {},
            onToggleGlobalTunnel = {}
        )
    }
}
