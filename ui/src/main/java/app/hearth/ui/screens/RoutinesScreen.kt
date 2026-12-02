package app.hearth.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.hearth.core.model.ActionType
import app.hearth.core.model.Routine
import app.hearth.core.model.TriggerType
import app.hearth.ui.theme.HearthTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    routines: List<Routine> = listOf(
        Routine(
            id = "rt-01",
            name = "Thermal Overheat Protection",
            triggerType = TriggerType.THERMAL_OVERHEAT,
            triggerCondition = "Temperature > 45.0°C",
            actionType = ActionType.TELEGRAM_ALERT,
            actionDetail = "Send Telegram alert & throttle workload",
            isEnabled = true
        ),
        Routine(
            id = "rt-02",
            name = "Nightly Snapshot Vault",
            triggerType = TriggerType.SCHEDULED_TIME,
            triggerCondition = "Daily at 02:00 AM",
            actionType = ActionType.SNAPSHOT_BACKUP,
            actionDetail = "Create automated full snapshot",
            isEnabled = true
        ),
        Routine(
            id = "rt-03",
            name = "Battery Full Safety Pause",
            triggerType = TriggerType.BATTERY_THRESHOLD,
            triggerCondition = "Battery Level >= 80%",
            actionType = ActionType.RESTART_SERVICE,
            actionDetail = "Pause charging & restart SSH daemon",
            isEnabled = false
        )
    ),
    onToggleRoutine: (String) -> Unit = {},
    onDeleteRoutine: (String) -> Unit = {},
    onCreateRoutine: (Routine) -> Unit = {}
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Routine Engine",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Automated Trigger & Action Rules (${routines.count { it.isEnabled }} active)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = "Add Routine") },
                text = { Text("New Routine", style = MaterialTheme.typography.labelLarge) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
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
            items(routines) { routine ->
                RoutineCard(
                    routine = routine,
                    onToggle = { onToggleRoutine(routine.id) },
                    onDelete = { onDeleteRoutine(routine.id) }
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateRoutineDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { newRoutine ->
                onCreateRoutine(newRoutine)
                showCreateDialog = false
            }
        )
    }
}

@Composable
fun RoutineCard(
    routine: Routine,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = routine.isEnabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Trigger & Action Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (routine.triggerType) {
                                    TriggerType.THERMAL_OVERHEAT -> Icons.Rounded.Thermostat
                                    TriggerType.BATTERY_THRESHOLD -> Icons.Rounded.BatteryChargingFull
                                    TriggerType.SCHEDULED_TIME -> Icons.Rounded.Schedule
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "TRIGGER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = routine.triggerCondition,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (routine.actionType) {
                                    ActionType.TELEGRAM_ALERT -> Icons.AutoMirrored.Rounded.Send
                                    ActionType.SNAPSHOT_BACKUP -> Icons.Rounded.Backup
                                    ActionType.RESTART_SERVICE -> Icons.Rounded.RestartAlt
                                    ActionType.RUN_ALPINE_CMD -> Icons.Rounded.Code
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ACTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = routine.actionDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreateRoutineDialog(
    onDismiss: () -> Unit,
    onCreate: (Routine) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedTrigger by remember { mutableStateOf(TriggerType.THERMAL_OVERHEAT) }
    var selectedAction by remember { mutableStateOf(ActionType.TELEGRAM_ALERT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Create New Routine",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Routine Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Select Trigger Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTrigger == TriggerType.THERMAL_OVERHEAT,
                        onClick = { selectedTrigger = TriggerType.THERMAL_OVERHEAT },
                        label = { Text("Thermal") }
                    )
                    FilterChip(
                        selected = selectedTrigger == TriggerType.BATTERY_THRESHOLD,
                        onClick = { selectedTrigger = TriggerType.BATTERY_THRESHOLD },
                        label = { Text("Battery") }
                    )
                    FilterChip(
                        selected = selectedTrigger == TriggerType.SCHEDULED_TIME,
                        onClick = { selectedTrigger = TriggerType.SCHEDULED_TIME },
                        label = { Text("Time") }
                    )
                }

                Text("Select Action Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedAction == ActionType.TELEGRAM_ALERT,
                        onClick = { selectedAction = ActionType.TELEGRAM_ALERT },
                        label = { Text("Telegram") }
                    )
                    FilterChip(
                        selected = selectedAction == ActionType.SNAPSHOT_BACKUP,
                        onClick = { selectedAction = ActionType.SNAPSHOT_BACKUP },
                        label = { Text("Snapshot") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(
                            Routine(
                                name = name,
                                triggerType = selectedTrigger,
                                triggerCondition = "Custom condition",
                                actionType = selectedAction,
                                actionDetail = "Custom routine action",
                                isEnabled = true
                            )
                        )
                    }
                }
            ) {
                Text("Create")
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
fun RoutinesScreenPreview() {
    HearthTheme {
        RoutinesScreen()
    }
}
