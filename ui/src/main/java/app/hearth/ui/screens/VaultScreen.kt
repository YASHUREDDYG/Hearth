package app.hearth.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.core.model.BackupTarget
import app.hearth.core.model.DeployLog
import app.hearth.core.model.Snapshot
import app.hearth.core.model.SnapshotStatus
import app.hearth.core.model.WebDeployConfig
import app.hearth.ui.theme.HearthTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    snapshots: List<Snapshot> = emptyList(),
    webDeployConfig: WebDeployConfig = WebDeployConfig(),
    deployLogs: List<DeployLog> = emptyList(),
    collections: List<String> = emptyList(),
    totalDocCount: Int = 0,
    deviceIp: String = "Unavailable",
    port: Int = 8080,
    sessionPin: String = "Sign in on the dashboard to obtain a session token.",
    onGetCollectionDocs: (String) -> List<String> = { emptyList() },
    onInsertDocument: (String, String) -> Unit = { _, _ -> },
    onDeleteDocument: (String, String) -> Unit = { _, _ -> },
    onCreateSnapshot: () -> Unit = {},
    onRestoreSnapshot: (String) -> Unit = {},
    onDeleteSnapshot: (String) -> Unit = {},
    onTriggerDeploy: () -> Unit = {},
    onGenerateSecret: () -> Unit = {}
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("Hearth Database", "Local Snapshots", "Deployments")

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Vault & Embedded Database",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "On-Device Firebase Alternative & System Snapshots",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = { Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
        ) {
            when (selectedTabIndex) {
                0 -> HearthDatabaseTab(
                    collections = collections,
                    totalDocCount = totalDocCount,
                    deviceIp = deviceIp,
                    port = port,
                    sessionPin = sessionPin,
                    onGetCollectionDocs = onGetCollectionDocs,
                    onInsertDocument = onInsertDocument,
                    onDeleteDocument = onDeleteDocument
                )
                1 -> SnapshotVaultTab(
                    snapshots = snapshots,
                    onCreateSnapshot = onCreateSnapshot,
                    onRestoreSnapshot = onRestoreSnapshot,
                    onDeleteSnapshot = onDeleteSnapshot
                )
                2 -> GitHubWebhooksTab(
                    config = webDeployConfig,
                    logs = deployLogs,
                    onTriggerDeploy = onTriggerDeploy,
                    onGenerateSecret = onGenerateSecret
                )
            }
        }
    }
}

@Composable
fun HearthDatabaseTab(
    collections: List<String>,
    totalDocCount: Int,
    deviceIp: String,
    port: Int,
    sessionPin: String,
    onGetCollectionDocs: (String) -> List<String>,
    onInsertDocument: (String, String) -> Unit,
    onDeleteDocument: (String, String) -> Unit
) {
    var selectedCollection by remember { mutableStateOf(collections.firstOrNull() ?: "devices") }
    var newCollectionInput by remember { mutableStateOf("devices") }
    var newJsonInput by remember { mutableStateOf("""{"name":"New Node","type":"iot"}""") }
    var currentDocs by remember { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(selectedCollection, collections, totalDocCount) {
        currentDocs = onGetCollectionDocs(selectedCollection)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 0.dp)
    ) {
        // OVERVIEW HERO CARD
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Hearth REST Database (Firebase Alt)",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            )
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = "$totalDocCount Docs",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "REST Endpoint: http://$deviceIp:$port/api/db/:collection",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                                text = sessionPin,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // COLLECTION SELECTOR CHIPS
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "DATABASE COLLECTIONS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(collections) { col ->
                        FilterChip(
                            selected = selectedCollection == col,
                            onClick = {
                                selectedCollection = col
                                currentDocs = onGetCollectionDocs(col)
                            },
                            label = { Text(col, style = MaterialTheme.typography.labelMedium) },
                            shape = CircleShape
                        )
                    }
                }
            }
        }

        // DOCUMENT CREATOR CARD
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Insert Document to Collection",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newCollectionInput,
                        onValueChange = { newCollectionInput = it },
                        label = { Text("Collection Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newJsonInput,
                        onValueChange = { newJsonInput = it },
                        label = { Text("Document JSON Payload") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (newCollectionInput.isNotBlank() && newJsonInput.isNotBlank()) {
                                onInsertDocument(newCollectionInput.trim(), newJsonInput.trim())
                                selectedCollection = newCollectionInput.trim()
                                currentDocs = onGetCollectionDocs(selectedCollection)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Insert Document")
                    }
                }
            }
        }

        // DOCUMENTS INSPECTOR HEADER
        item {
            Text(
                text = "DOCUMENTS IN '$selectedCollection' (${currentDocs.size})",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (currentDocs.isEmpty()) {
            item {
                Text(
                    text = "No documents found in collection '$selectedCollection'.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        } else {
            items(currentDocs) { docJson ->
                val docId = remember(docJson) {
                    val pattern = """"id"\s*:\s*"([^"]*)"""".toRegex()
                    pattern.find(docJson)?.groupValues?.get(1) ?: "unknown"
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Doc ID: $docId",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )

                            IconButton(
                                onClick = {
                                    onDeleteDocument(selectedCollection, docId)
                                    currentDocs = onGetCollectionDocs(selectedCollection)
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = docJson,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // REST API CODE SNIPPET CARD
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "API Endpoint Code Snippets",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Fetch Collection (JS):\nfetch('http://$deviceIp:$port/api/db/$selectedCollection', {\n  headers: { 'X-Hearth-Auth': 'YOUR_SESSION_TOKEN' }\n}).then(r => r.json()).then(console.log);",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SnapshotVaultTab(
    snapshots: List<Snapshot>,
    onCreateSnapshot: () -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onDeleteSnapshot: (String) -> Unit
) {
    var restoreConfirmationId by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Create local data snapshot",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Back up Hearth's local JSON database.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Button(
                        onClick = onCreateSnapshot,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Snapshot")
                    }
                }
            }
        }

        if (snapshots.isEmpty()) {
            item {
                Text(
                    text = "No snapshots yet. Create one to back up the local Hearth database.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        items(snapshots) { snap ->
            val sizeLabel = when {
                snap.sizeBytes >= 1024L * 1024L -> "${snap.sizeBytes / (1024L * 1024L)} MB"
                snap.sizeBytes >= 1024L -> "${snap.sizeBytes / 1024L} KB"
                else -> "${snap.sizeBytes} bytes"
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = snap.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = snap.target.name,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Size: $sizeLabel • Status: ${snap.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { restoreConfirmationId = snap.id }) {
                            Icon(Icons.Rounded.Restore, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteSnapshot(snap.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    val selectedRestoreId = restoreConfirmationId
    if (selectedRestoreId != null) {
        AlertDialog(
            onDismissRequest = { restoreConfirmationId = null },
            title = { Text("Restore snapshot?") },
            text = { Text("Restoring replaces the current local Hearth database with this snapshot.") },
            confirmButton = {
                TextButton(onClick = {
                    restoreConfirmationId = null
                    onRestoreSnapshot(selectedRestoreId)
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { restoreConfirmationId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun GitHubWebhooksTab(
    config: WebDeployConfig,
    logs: List<DeployLog>,
    onTriggerDeploy: () -> Unit,
    onGenerateSecret: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Deployment integration unavailable",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No repository build runner or webhook receiver is installed. This screen cannot deploy a site.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Trigger Deploy")
                        }

                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("New Secret")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "DEPLOYMENT LOGS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(logs) { log ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (log.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                contentDescription = null,
                                tint = if (log.isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Commit ${log.commitHash}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(text = log.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (logs.isEmpty()) {
            item {
                Text("No deployment attempts recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun VaultScreenPreview() {
    HearthTheme {
        VaultScreen()
    }
}
