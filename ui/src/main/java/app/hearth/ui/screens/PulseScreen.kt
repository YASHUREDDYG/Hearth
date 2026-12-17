package app.hearth.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.SafetyStatus
import app.hearth.ui.theme.HearthTheme

data class ProcessItem(
    val pid: Int,
    val name: String,
    val cpuPercent: Float,
    val ramMb: Int,
    val status: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseScreen(
    cpuPercent: Float = -1f,
    ramUsedGb: Float = -1f,
    ramTotalGb: Float = -1f,
    storageUsedGb: Float = -1f,
    storageTotalGb: Float = -1f,
    thermalState: BatteryThermalState = BatteryThermalState(),
    uptimeMs: Long = 0L,
    serverRunning: Boolean = false,
    processes: List<ProcessItem> = emptyList(),
    onKillProcess: (Int) -> Unit = {}
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            val missing = "Unavailable"
            val metrics = listOf(
                "CPU" to if (cpuPercent >= 0) "$cpuPercent%" else missing,
                "RAM" to if (ramUsedGb >= 0) "%.1f / %.1f GB".format(ramUsedGb,ramTotalGb) else missing,
                "Storage used" to if (storageUsedGb >= 0) "%.1f / %.1f GB".format(storageUsedGb,storageTotalGb) else missing,
                "Temperature" to if (thermalState.temperatureCelsius >= 0) "%.1f°C".format(thermalState.temperatureCelsius) else missing,
                "Battery" to if (thermalState.batteryLevel >= 0) "${thermalState.batteryLevel}%" else missing,
                "Device uptime" to if (uptimeMs > 0) "${uptimeMs/3600000}h ${uptimeMs/60000%60}m" else missing
            )
            Surface(shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp) {
                Column {
                    metrics.forEach { (key, value) ->
                        ListItem(headlineContent = { Text(key) }, trailingContent = { Text(value, style = MaterialTheme.typography.bodyMedium) })
                    }
                }
            }
        }
        item {
            Text("Diagnostics", style = MaterialTheme.typography.titleLarge)
            ListItem(modifier = Modifier.padding(vertical = 12.dp), headlineContent = { Text("Local HTTP server") },
                trailingContent = { Text(if (serverRunning) "Running" else "Stopped") })
            Text("Process telemetry", style = MaterialTheme.typography.titleMedium)
        }
            if (processes.isEmpty()) {
                item {
                    Text(
                        text = "Process enumeration is unavailable through the current Android permissions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            items(processes) { proc ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = proc.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "PID ${proc.pid}",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "CPU: ${proc.cpuPercent}% • RAM: ${proc.ramMb} MB • Status: ${proc.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        IconButton(onClick = { onKillProcess(proc.pid) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Kill Process",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
