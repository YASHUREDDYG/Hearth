package app.hearth.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hearth.core.model.AiChatMessage
import app.hearth.core.model.AiModelInfo
import app.hearth.core.model.AiRole
import app.hearth.ui.theme.HearthTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    activeModel: AiModelInfo = AiModelInfo("llama-3-8b", "Llama-3-8B-Instruct", "8.0B", true),
    availableModels: List<AiModelInfo> = listOf(
        AiModelInfo("tinyllama-1.1b", "TinyLlama 1.1B Chat", "1.1B", true),
        AiModelInfo("llama-3-8b", "Llama-3-8B-Instruct", "8.0B", true),
        AiModelInfo("phi-3-mini", "Phi-3-Mini 4K Instruct", "3.8B", false)
    ),
    messages: List<AiChatMessage> = listOf(
        AiChatMessage(role = AiRole.SYSTEM, text = "You are Hearth AI, a warm paper server assistant."),
        AiChatMessage(role = AiRole.ASSISTANT, text = "Hello! I am Hearth AI, running on-device. How can I assist you with your home server, battery sentry, or automated routines today?")
    ),
    networkEnabled: Boolean = false,
    webLookup: Boolean = false,
    onWebLookup: (Boolean) -> Unit = {},
    progress: Float? = null,
    downloadError: String? = null,
    onDownload: () -> Unit = {},
    isGenerating: Boolean = false,
    onSelectModel: (String) -> Unit = {},
    onSendMessage: (String) -> Unit = {},
    onClearChat: () -> Unit = {},
    relatedScreen: String? = null,
    onOpenRelated: () -> Unit = {}
) {
    var promptText by remember { mutableStateOf("") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val promptSuggestions = listOf(
        "/status",
        "/services",
        "/telemetry",
        "/diagnostics",
        "/database",
        "/website",
        "/privileges",
        "/start-server",
        "/stop-server",
        "/backup",
        "/stop-site"
    )

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(messages.lastOrNull()?.text) {
        if (isGenerating && messages.lastOrNull()?.role == AiRole.ASSISTANT &&
            !listState.isScrollInProgress && listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == messages.lastIndex) {
            val last = listState.layoutInfo.visibleItemsInfo.last()
            val overflow = last.offset + last.size - listState.layoutInfo.viewportEndOffset
            if (overflow in 1..160) listState.scrollBy(overflow.toFloat())
        }
    }
    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false },
        title = { Text("Clear conversation?") },
        confirmButton = { TextButton(onClick = { onClearChat(); confirmClear = false }) { Text("Clear") } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } })
    var privacy by remember { mutableStateOf(false) }
    if (privacy) AlertDialog(onDismissRequest = { privacy = false },
        title = { Text("AI connections") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (networkEnabled) "Network AI is enabled. Prompts and recent messages may go to your configured provider. Manage the provider in the browser dashboard."
                    else "Network AI is off. Downloaded models run on this phone.")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Web lookup", Modifier.weight(1f))
                    Switch(checked = webLookup, onCheckedChange = onWebLookup)
                }
                Text("For web searches or current information, up to 240 characters go to DuckDuckGo. Try “Search the web for …”. Avoid sharing sensitive information.")
            }
        }, confirmButton = { TextButton(onClick = { privacy = false }) { Text("Done") } })
    if (dropdownExpanded) ModalBottomSheet(onDismissRequest = { dropdownExpanded = false },
        containerColor = MaterialTheme.colorScheme.surface) {
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            item {
                Text("Choose model", style = MaterialTheme.typography.headlineSmall)
                Text("Models are stored on this phone in HEARTH/AI.", color = MaterialTheme.colorScheme.secondary)
            }
            if (availableModels.isEmpty()) item { Text("No models available", Modifier.padding(vertical = 18.dp)) }
            items(availableModels) { model ->
                ListItem(headlineContent = { Text(model.name) },
                    supportingContent = { Text(model.parameterSize + " · " + formatBytes(model.downloadSizeBytes) + if (model.isDownloaded) " · Installed" else " · Download required") },
                    trailingContent = { if (model.id == activeModel.id) Icon(Icons.Rounded.Check, "Selected") },
                    modifier = Modifier.clickable(enabled = progress == null && !isGenerating) {
                        if (activeModel.id != model.id) onSelectModel(model.id)
                        dropdownExpanded = false
                    })
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = { dropdownExpanded = true }, modifier = Modifier.weight(1f)) {
                Text(if (availableModels.isEmpty()) "Choose model" else activeModel.name, Modifier.weight(1f))
                Icon(Icons.Rounded.ExpandMore, null)
            }
            IconButton(onClick = { confirmClear = true }, enabled = messages.isNotEmpty() && !isGenerating) {
                Icon(Icons.Rounded.DeleteOutline, "Clear chat")
            }
        }
        Row(Modifier.fillMaxWidth().clickable { privacy = true }.heightIn(min = 42.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(if (networkEnabled || webLookup) Icons.Rounded.Public else Icons.Rounded.PhoneAndroid, null,
                Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text((if (networkEnabled) "Network AI" else "On this phone") + (if (webLookup) " · Web lookup on" else " · Web lookup off"),
                Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.labelLarge)
            Icon(Icons.Rounded.Tune, "AI connections")
        }
        if (progress != null) {
            LinearProgressIndicator(progress = { progress.coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth())
            Text("Downloading to HEARTH/AI · ${(100*progress).toInt()}%")
        } else if (!downloadError.isNullOrBlank()) {
            Text(downloadError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        } else if (!activeModel.isDownloaded && availableModels.isNotEmpty()) {
            Button(onClick = onDownload, modifier = Modifier.fillMaxWidth()) { Text("Download to phone") }
        }
        if (messages.isEmpty()) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                item {
                    Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("How can I help?", Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.headlineMedium)
                    FilledTonalButton(onClick = { onSendMessage("/status") }) { Text("Check server status") }
                    FilledTonalButton(onClick = { onSendMessage("/services") }) { Text("Show my services") }
                }
            }
        } else LazyColumn(Modifier.weight(1f), state = listState) {
            items(messages) { ChatBubble(it) }
            if (isGenerating && messages.lastOrNull()?.role == AiRole.USER) item { GeneratingIndicator() }
        }
        if (relatedScreen != null && !isGenerating && promptText.isBlank()) {
            TextButton(onClick = onOpenRelated) {
                Text("Open $relatedScreen")
                Icon(Icons.Rounded.ChevronRight, null)
            }
        }
        if (promptText.startsWith("/")) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(promptSuggestions) { cmd -> SuggestionChip(onClick = { promptText = cmd }, label = { Text(cmd) }) }
        }
        OutlinedTextField(value = promptText, onValueChange = { promptText = it },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), maxLines = 4,
            placeholder = { Text("Ask Hearth or type /") },
            trailingIcon = {
                FilledIconButton(enabled = promptText.isNotBlank() && !isGenerating, onClick = {
                    onSendMessage(promptText.trim())
                    promptText = ""
                }) { Icon(Icons.Rounded.ArrowUpward, "Send") }
            })
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> "%.0f MB".format(bytes / (1024.0 * 1024.0))
    else -> "size unknown"
}

@Composable
fun ChatBubble(message: AiChatMessage) {
    val isUser = message.role == AiRole.USER

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Surface(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Hearth AI",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = if (isUser) 0.dp else 1.dp,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Text(
                        text = "Hearth AI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 22.sp,
                        color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}

@Composable
fun GeneratingIndicator() {
    Row(
        modifier = Modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Responding…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AiChatScreenPreview() {
    HearthTheme {
        AiChatScreen()
    }
}
