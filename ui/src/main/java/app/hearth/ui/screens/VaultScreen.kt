package app.hearth.ui.screens

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val tabTitles = listOf("Hearth DB", "Snapshots")
    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0,0,0,0), topBar = {
            Column {
                TabRow(
                    selectedTabIndex = selectedTabIndex.coerceAtMost(1),
                    containerColor = Color.Transparent,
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
                .padding(horizontal = 16.dp)
        ) {
            if (selectedTabIndex == 2) TextButton(onClick = { selectedTabIndex = 0 }) { Text("Return to database") }
            when (selectedTabIndex) {
                0 -> HearthDatabaseTab(
                    collections = collections,
                    totalDocCount = totalDocCount,
                    deviceIp = deviceIp,
                    port = port,
                    sessionPin = sessionPin,
                    onGetCollectionDocs = onGetCollectionDocs,
                    onInsertDocument = onInsertDocument,
                    onDeployInfo = { selectedTabIndex = 2 },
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
    onDeleteDocument: (String, String) -> Unit,
    onDeployInfo: () -> Unit = {}
) {
    var selectedCollection by remember { mutableStateOf(collections.firstOrNull().orEmpty()) }
    var newCollectionInput by remember { mutableStateOf("") }
    var newJsonInput by remember { mutableStateOf("") }
    var currentDocs by remember { mutableStateOf(emptyList<String>()) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    LaunchedEffect(selectedCollection, collections, totalDocCount) {
        if (selectedCollection.isEmpty()) selectedCollection = collections.firstOrNull().orEmpty()
        currentDocs = if (selectedCollection.isBlank()) emptyList() else withContext(Dispatchers.IO) { onGetCollectionDocs(selectedCollection) }
    }
    if (editing) AlertDialog(
        onDismissRequest = { if (!busy) editing = false },
        title = { Text("Add document") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(newCollectionInput, { newCollectionInput = it }, label = { Text("Collection name") }, singleLine = true)
                OutlinedTextField(newJsonInput, { newJsonInput = it }, label = { Text("JSON object") }, minLines = 2, maxLines = 5)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                val name = newCollectionInput.trim()
                val json = newJsonInput.trim()
                if (!name.matches(Regex("[A-Za-z0-9_-]{1,64}"))) error = "Use 1–64 letters, numbers, underscores or hyphens."
                else if (runCatching { org.json.JSONObject(json) }.isFailure) error = "Enter a JSON object."
                else {
                    busy = true
                    scope.launch {
                        try {
                            val (before, after) = withContext(Dispatchers.IO) {
                                val previous = onGetCollectionDocs(name)
                                onInsertDocument(name, json)
                                previous to onGetCollectionDocs(name)
                            }
                            if (before == after) error = "No change detected. Check the document ID and try again."
                            else {
                                selectedCollection = name
                                currentDocs = after
                                newJsonInput = ""
                                editing = false
                            }
                        } finally { busy = false }
                    }
                }
            }) { Text("Insert") }
        }, dismissButton = { TextButton(enabled = !busy, onClick = { editing = false }) { Text("Cancel") } })
    deleteId?.let { id ->
        AlertDialog(onDismissRequest = { deleteId = null }, title = { Text("Delete document?") },
            text = { Text("$selectedCollection / $id") },
            confirmButton = { TextButton(onClick = {
                val collection = selectedCollection
                scope.launch {
                    val records = withContext(Dispatchers.IO) {
                        onDeleteDocument(collection, id)
                        onGetCollectionDocs(collection)
                    }
                    if (collection == selectedCollection) currentDocs = records
                }
                deleteId = null
            }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancel") } })
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Collections", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                FilledTonalButton(onClick = { newCollectionInput = selectedCollection; error = ""; editing = true }) {
                    Text("+ Add document")
                }
            }
        }
        if (collections.isEmpty()) item { Text("No collections yet") }
        items(collections) { name ->
            Surface(onClick = { selectedCollection = name }, shape = RoundedCornerShape(18.dp),
                color = if (selectedCollection == name) MaterialTheme.colorScheme.primaryContainer else Color.White) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TableRows, null)
                    Text(name, Modifier.weight(1f).padding(horizontal = 12.dp))
                    Icon(Icons.Rounded.ChevronRight, null)
                }
            }
        }
        if (selectedCollection.isEmpty()) item { TextButton(onClick = onDeployInfo) { Text("Deployment unavailable · Details") } }
        if (selectedCollection.isEmpty()) return@LazyColumn
        // Documents inSPECTOR HEADER
        item {
            Text(
                text = "Documents in '$selectedCollection' (${currentDocs.size})",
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
                    runCatching { org.json.JSONObject(docJson).optString("id") }.getOrDefault("")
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
                                modifier = Modifier.weight(1f),
                                text = "ID: $docId",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )

                            IconButton(
                                onClick = { deleteId = docId },
                                enabled = docId.isNotBlank(),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = remember(docJson) { runCatching { org.json.JSONObject(docJson).toString(2) }.getOrDefault(docJson) },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            var showApi by remember { mutableStateOf(false) }
            TextButton(onClick = { showApi = !showApi }) { Text(if (showApi) "Hide API example" else "Show API example") }
            if (showApi)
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
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { TextButton(onClick = onDeployInfo) { Text("Deployment unavailable · Details") } }
    }
}

@Composable
fun SnapshotVaultTab(
    snapshots: List<Snapshot>,
    onCreateSnapshot: () -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onDeleteSnapshot: (String) -> Unit
) {
    var deleteSnapshot by remember { mutableStateOf<String?>(null) }
    deleteSnapshot?.let { id ->
        AlertDialog(onDismissRequest = { deleteSnapshot = null }, title = { Text("Delete snapshot?") },
            text = { Text("This local copy cannot be recovered.") },
            confirmButton = { TextButton(onClick = { deleteSnapshot = null; onDeleteSnapshot(id) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteSnapshot = null }) { Text("Cancel") } })
    }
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
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Back up the local Hearth database.", style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onCreateSnapshot, modifier = Modifier.fillMaxWidth()) {
                        Text("Create snapshot")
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
                        Text(snap.name, style = MaterialTheme.typography.titleSmall)
                        Text(snap.target.name.replace('_', ' '), style = MaterialTheme.typography.bodySmall)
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
                        IconButton(onClick = { deleteSnapshot = snap.id }) {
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
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No repository build runner or webhook receiver is installed. This screen cannot deploy a site.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)

                    Spacer(modifier = Modifier.height(12.dp))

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
