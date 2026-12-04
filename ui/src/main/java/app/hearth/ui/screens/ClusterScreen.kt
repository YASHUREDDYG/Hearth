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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.hearth.core.model.ClusterNode
import app.hearth.core.model.MigrationJob
import app.hearth.core.model.NodeRole
import app.hearth.core.model.OffloadTask
import app.hearth.ui.theme.HearthTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClusterScreen(
    nodes: List<ClusterNode> = emptyList(),
    tasks: List<OffloadTask> = emptyList(),
    migrations: List<MigrationJob> = emptyList(),
    isDiscovering: Boolean = false,
    onDiscoverNodes: () -> Unit = {},
    onPairDevice: (String) -> Unit = {},
    onUnpairDevice: (String) -> Unit = {},
    onOffloadTask: (String, String) -> Unit = { _, _ -> },
    onMigrateService: (String, String) -> Unit = { _, _ -> }
) {
    var showPairDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Cluster Mesh",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = if (nodes.isEmpty()) "Cluster discovery and task offload are not configured" else "${nodes.size} paired nodes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onDiscoverNodes, enabled = false) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "mDNS Scan",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (nodes.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showPairDialog = true },
                    icon = { Icon(Icons.Rounded.Phonelink, contentDescription = "Pair Node") },
                    text = { Text("Pair Phone", style = MaterialTheme.typography.labelLarge) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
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
                Text(
                    text = "CLUSTER NODE MAP",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (nodes.isEmpty()) {
                item {
                    Text(
                        text = "No cluster nodes are paired. Discovery, pairing, and workload transfer need a running peer protocol, which is not included in this build.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            items(nodes) { node ->
                ClusterNodeCard(
                    node = node,
                    onUnpair = { onUnpairDevice(node.id) },
                    onOffload = { onOffloadTask("Offloaded Inference", node.id) },
                    onMigrate = { onMigrateService("Web Server", node.id) }
                )
            }

            item {
                Text(
                    text = "ACTIVE OFFLOAD TASKS & MIGRATIONS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(tasks) { task ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = task.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Target: ${task.targetNodeId} • Status: ${task.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPairDialog) {
        PairPhoneDialog(
            onDismiss = { showPairDialog = false },
            onPair = { deviceName ->
                onPairDevice(deviceName)
                showPairDialog = false
            }
        )
    }
}

@Composable
fun ClusterNodeCard(
    node: ClusterNode,
    onUnpair: () -> Unit,
    onOffload: () -> Unit,
    onMigrate: () -> Unit
) {
    val isMaster = node.role == NodeRole.MASTER

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isMaster) 2.dp else 1.dp,
            color = if (isMaster) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        tonalElevation = if (isMaster) 2.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (isMaster) Icons.Rounded.Smartphone else Icons.Rounded.PhonelinkSetup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = node.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${node.ipAddress} • ${node.role.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "ONLINE",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text = "CPU: ${node.cpuUsagePercent}%", style = MaterialTheme.typography.bodySmall)
                Text(text = "Battery: ${node.batteryPercent}%", style = MaterialTheme.typography.bodySmall)
            }

            if (!isMaster) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOffload,
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Text("Offload Task", style = MaterialTheme.typography.labelSmall)
                    }

                    OutlinedButton(
                        onClick = onMigrate,
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Text("Migrate App", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun PairPhoneDialog(
    onDismiss: () -> Unit,
    onPair: (String) -> Unit
) {
    var deviceName by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("482-901") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pair Cluster Phone", style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Enter the device name and pairing code generated on the cluster node:")
                OutlinedTextField(
                    value = deviceName,
                    onValueChange = { deviceName = it },
                    label = { Text("Device Name (e.g. Pixel 8)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pairingCode,
                    onValueChange = { pairingCode = it },
                    label = { Text("Pairing Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (deviceName.isNotBlank()) {
                        onPair(deviceName)
                    }
                }
            ) {
                Text("Pair Node")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun ClusterScreenPreview() {
    HearthTheme {
        ClusterScreen()
    }
}
