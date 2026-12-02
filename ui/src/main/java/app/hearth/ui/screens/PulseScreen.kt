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
    cpuPercent: Float = 18.5f,
    ramUsedGb: Float = 3.8f,
    ramTotalGb: Float = 8.0f,
    storageUsedGb: Float = 32.4f,
    storageTotalGb: Float = 128.0f,
    thermalState: BatteryThermalState = BatteryThermalState(batteryLevel = 84, temperatureCelsius = 34.2f, safetyStatus = SafetyStatus.NORMAL),
    processes: List<ProcessItem> = listOf(
        ProcessItem(1042, "sshd (Port 2222)", 4.2f, 32, "Running"),
        ProcessItem(1105, "hearth-web-server", 2.1f, 128, "Running"),
        ProcessItem(1201, "cloudflared-tunnel", 1.8f, 64, "Running"),
        ProcessItem(1340, "proot-alpine-container", 8.4f, 256, "Running"),
        ProcessItem(1590, "ollama-ai-inference", 2.0f, 1024, "Idle")
    ),
    onKillProcess: (Int) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "System Pulse",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Supervisor Metrics & Process Monitoring",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                // Metric Cards Grid
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            modifier = Modifier.weight(1f),
                            title = "CPU Utilization",
                            value = "${cpuPercent}%",
                            subtitle = "8 Cores Active",
                            progress = cpuPercent / 100f,
                            icon = Icons.Rounded.Memory
                        )
                        MetricCard(
                            modifier = Modifier.weight(1f),
                            title = "RAM Memory",
                            value = "${ramUsedGb} GB",
                            subtitle = "of ${ramTotalGb} GB",
                            progress = ramUsedGb / ramTotalGb,
                            icon = Icons.Rounded.PieChart
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            modifier = Modifier.weight(1f),
                            title = "Storage Space",
                            value = "${storageUsedGb} GB",
                            subtitle = "of ${storageTotalGb} GB",
                            progress = storageUsedGb / storageTotalGb,
                            icon = Icons.Rounded.SdCard
                        )
                        MetricCard(
                            modifier = Modifier.weight(1f),
                            title = "Thermal Sentry",
                            value = "${thermalState.temperatureCelsius}°C",
                            subtitle = "Battery: ${thermalState.batteryLevel}%",
                            progress = (thermalState.temperatureCelsius / 60.0f).coerceIn(0f, 1f),
                            icon = Icons.Rounded.Thermostat
                        )
                    }
                }
            }

            item {
                Text(
                    text = "ACTIVE PROCESSES",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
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
}

@Composable
fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    progress: Float,
    icon: ImageVector
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PulseScreenPreview() {
    HearthTheme {
        PulseScreen()
    }
}
