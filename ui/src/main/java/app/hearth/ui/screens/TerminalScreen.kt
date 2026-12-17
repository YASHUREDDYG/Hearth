package app.hearth.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import app.hearth.core.model.TerminalOutputLine
import app.hearth.ui.theme.HearthTheme

@Composable
fun TerminalScreen(
    outputLines: List<TerminalOutputLine> = emptyList(),
    useRoot: Boolean = false,
    isRooted: Boolean = false,
    onExecuteCommand: (String) -> Unit = {},
    onClearConsole: () -> Unit = {},
    onToggleUseRoot: (Boolean) -> Unit = {}
) {
    TerminalScreenContent(
        outputLines = outputLines,
        useRoot = useRoot,
        isRooted = isRooted,
        onExecuteCommand = onExecuteCommand,
        onClearConsole = onClearConsole,
        onToggleUseRoot = onToggleUseRoot
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreenContent(
    outputLines: List<TerminalOutputLine>,
    useRoot: Boolean = false,
    isRooted: Boolean = false,
    onExecuteCommand: (String) -> Unit,
    onClearConsole: () -> Unit,
    onToggleUseRoot: (Boolean) -> Unit
) {
    var commandInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickCommands = listOf(
        "uptime",
        "df -h",
        "ip addr",
        "uname -a",
        "id",
        "free -m",
        "cat /proc/meminfo",
        "neofetch"
    )

    LaunchedEffect(outputLines.size) {
        if (outputLines.isNotEmpty()) {
            listState.animateScrollToItem(outputLines.size - 1)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (useRoot && isRooted) "Root shell" else "Local shell", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Text("Root", style = MaterialTheme.typography.labelLarge)
            Switch(checked = useRoot && isRooted, enabled = isRooted, onCheckedChange = onToggleUseRoot)
            TextButton(onClick = onClearConsole) { Text("Clear") }
        }
        Surface(Modifier.weight(1f).fillMaxWidth(), shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp) {
            androidx.compose.foundation.text.selection.SelectionContainer {
                LazyColumn(state = listState, contentPadding = PaddingValues(16.dp)) {
                    if (outputLines.isEmpty()) item { Text("Enter a command to begin", color = MaterialTheme.colorScheme.secondary) }
                    items(outputLines) { line ->
                        Text(line.text, fontFamily = FontFamily.Monospace, fontSize = 14.sp,
                            color = if (line.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickCommands) { cmd -> SuggestionChip(onClick = { commandInput = cmd }, label = { Text(cmd) }) }
        }
        OutlinedTextField(value = commandInput, onValueChange = { commandInput = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
            placeholder = { Text("Command") }, trailingIcon = {
                Button(enabled = commandInput.isNotBlank(), onClick = {
                    onExecuteCommand(commandInput.trim())
                    commandInput = ""
                }) { Text("Run") }
            })
    }
}
