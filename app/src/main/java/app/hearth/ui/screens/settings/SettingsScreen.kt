package app.hearth.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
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
import androidx.hilt.navigation.compose.hiltViewModel
import app.hearth.core.model.AlertChannel
import app.hearth.core.model.AlertConfig
import app.hearth.core.model.BackupFrequency
import app.hearth.core.model.BackupTarget
import app.hearth.core.model.BatteryThermalState
import app.hearth.core.model.SentryConfig
import app.hearth.core.model.SnapshotConfig
import app.hearth.ui.components.HearthCard
import app.hearth.ui.components.HearthChip
import app.hearth.ui.theme.HearthTheme
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val sentryConfig by viewModel.sentryConfig.collectAsState()
    val alertConfig by viewModel.alertConfig.collectAsState()
    val snapshotConfig by viewModel.snapshotConfig.collectAsState()
    val alertHistory by viewModel.alertHistory.collectAsState()
    val isRooted by viewModel.isRooted.collectAsState()
    val batteryState by viewModel.batteryThermalState.collectAsState()

    var testAlertStatus by remember { mutableStateOf<String?>(null) }

    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) runCatching { viewModel.selectBackupFolder(uri) }.onFailure { testAlertStatus = "Could not use this folder" } }

    SettingsScreenContent(
        onPickFolder = { picker.launch(null) },
        sentryConfig = sentryConfig,
        alertConfig = alertConfig,
        snapshotConfig = snapshotConfig,
        alertHistoryCount = alertHistory.size,
        testAlertStatus = testAlertStatus,
        isRooted = isRooted,
        batteryState = batteryState,
        onUpdateSentryConfig = viewModel::updateSentryConfig,
        onUpdateAlertConfig = viewModel::updateAlertConfig,
        onUpdateSnapshotConfig = viewModel::updateSnapshotConfig,
        onSendTestAlert = {
            val event = viewModel.sendTestAlert()
            testAlertStatus = if (event != null) "Test event recorded locally. No external delivery provider is configured." else "Local alert recording is disabled."
        }
    )
}

@Composable
fun SettingsScreenContent(
    onPickFolder: () -> Unit = {},
    sentryConfig: SentryConfig,
    alertConfig: AlertConfig,
    snapshotConfig: SnapshotConfig,
    alertHistoryCount: Int,
    testAlertStatus: String?,
    isRooted: Boolean = false,
    batteryState: BatteryThermalState = BatteryThermalState(),
    onUpdateSentryConfig: (SentryConfig) -> Unit,
    onUpdateAlertConfig: (AlertConfig) -> Unit,
    onUpdateSnapshotConfig: (SnapshotConfig) -> Unit,
    onSendTestAlert: () -> Unit
) {
    var expanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Permissions & hardware", style = MaterialTheme.typography.titleMedium) }
        item {
            Surface(shape = RoundedCornerShape(18.dp)) {
                ListItem(headlineContent = { Text("Device access") },
                    supportingContent = { Text(if (isRooted) "Root available" else "Standard Android access") },
                    leadingContent = { Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Icon(if (expanded == "Device access") Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
                    modifier = Modifier.clickable { expanded = if (expanded == "Device access") "" else "Device access" })
            }
        }
        if (expanded == "Device access") item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.DeveloperMode,
                        title = "Root SU Hardware Controls"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isRooted) "Sysfs Hardware Direct Control: ACTIVE" else "Sysfs Hardware Direct Control: UNROOTED (Fallback Mode)",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
                        color = if (isRooted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Node: /sys/class/power_supply/battery/charging_enabled",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isRooted)
                            "When enabled, Hearth can request root access and attempt to stop charging at the configured limit. Device support varies; check the charging state after enabling."
                        else
                            "Root access is unavailable. Hearth can show battery and temperature readings but cannot stop hardware charging.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(18.dp)) {
                ListItem(headlineContent = { Text("Battery and thermal limits") },
                    supportingContent = { Text(if (isRooted) "Hardware support varies" else "Monitoring only") },
                    leadingContent = { Icon(Icons.Rounded.BatteryChargingFull, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Icon(if (expanded == "Battery and thermal limits") Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
                    modifier = Modifier.clickable { expanded = if (expanded == "Battery and thermal limits") "" else "Battery and thermal limits" })
            }
        }
        if (expanded == "Battery and thermal limits") item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Battery & Thermal Sentry Limits"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Target Charge Limit (${sentryConfig.targetThresholdPercent}%)",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Requests charging control on supported devices (50% – 95%).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = sentryConfig.targetThresholdPercent.toFloat(),
                        onValueChange = { onUpdateSentryConfig(sentryConfig.copy(targetThresholdPercent = it.roundToInt())) },
                        valueRange = 50f..95f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Max Thermal Limit (%.0f°C)".format(sentryConfig.maxTempCelsius),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Records a thermal warning when the measured battery temperature crosses this limit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = sentryConfig.maxTempCelsius,
                        onValueChange = { onUpdateSentryConfig(sentryConfig.copy(maxTempCelsius = (it * 10).roundToInt() / 10f)) },
                        valueRange = 38f..55f,
                        steps = 16,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)

                    SettingToggleRow(
                        title = "Enable Battery Protection",
                        subtitle = "On a rooted compatible phone, attempt charging control at the target limit.",
                        checked = sentryConfig.enableProtection,
                        enabled = isRooted || sentryConfig.enableProtection,
                        onCheckedChange = { onUpdateSentryConfig(sentryConfig.copy(enableProtection = it)) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "CPU throttling cannot be controlled by this app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        item { Text("Backups & alerts", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium) }
        item {
            Surface(shape = RoundedCornerShape(18.dp)) {
                ListItem(headlineContent = { Text("Local alerts") },
                    supportingContent = { Text(if (alertConfig.isEnabled) "On" else "Off") },
                    leadingContent = { Icon(Icons.Rounded.Notifications, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Icon(if (expanded == "Local alerts") Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
                    modifier = Modifier.clickable { expanded = if (expanded == "Local alerts") "" else "Local alerts" })
            }
        }
        if (expanded == "Local alerts") item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Local Alert History"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    SettingToggleRow(
                        title = "Record alert events",
                        subtitle = "Events are stored in this app. External delivery is unavailable.",
                        checked = alertConfig.isEnabled,
                        onCheckedChange = { onUpdateAlertConfig(alertConfig.copy(isEnabled = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Test alerts and device warnings are recorded locally. Hearth does not send them to a webhook or Telegram in this build.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Alert Channels", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold))

                    Spacer(modifier = Modifier.height(8.dp))

                    listOf(AlertChannel.BATTERY_HIGH_TEMP, AlertChannel.BATTERY_FULL).forEach { channel ->
                        val isChecked = channel in alertConfig.enabledChannels
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    val newChannels = if (checked) {
                                        alertConfig.enabledChannels + channel
                                    } else {
                                        alertConfig.enabledChannels - channel
                                    }
                                    onUpdateAlertConfig(alertConfig.copy(enabledChannels = newChannels))
                                },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (channel) {
                                    AlertChannel.BATTERY_HIGH_TEMP -> "High battery temperature (> ${sentryConfig.maxTempCelsius}°C)"
                                    AlertChannel.BATTERY_FULL -> "Charge threshold reached (${sentryConfig.targetThresholdPercent}%)"
                                    else -> channel.name
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onSendTestAlert,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Record Test Alert", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    if (testAlertStatus != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = testAlertStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (alertHistoryCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Recorded $alertHistoryCount local alert event(s) in this session.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(18.dp)) {
                ListItem(headlineContent = { Text("Scheduled snapshots") },
                    supportingContent = { Text(if (snapshotConfig.autoBackupEnabled) "On" else "Off") },
                    leadingContent = { Icon(Icons.Rounded.Backup, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Icon(if (expanded == "Scheduled snapshots") Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
                    modifier = Modifier.clickable { expanded = if (expanded == "Scheduled snapshots") "" else "Scheduled snapshots" })
            }
        }
        if (expanded == "Scheduled snapshots") item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.CloudUpload,
                        title = "Snapshot Vault Schedule & Target"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Scheduled backups", Modifier.weight(1f))
                        Switch(snapshotConfig.autoBackupEnabled, onCheckedChange = {
                            onUpdateSnapshotConfig(snapshotConfig.copy(autoBackupEnabled = it))
                        })
                    }
                    if (snapshotConfig.autoBackupEnabled) {
                        BackupFrequency.entries.forEach { frequency ->
                            FilterChip(selected = frequency == snapshotConfig.frequency,
                                onClick = { onUpdateSnapshotConfig(snapshotConfig.copy(frequency = frequency)) },
                                label = { Text(frequency.name.lowercase().replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Text(
                        text = "Android runs scheduled snapshots in the background. Timing depends on device power settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Backup Target", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = snapshotConfig.backupTarget == BackupTarget.LOCAL,
                            onClick = { onUpdateSnapshotConfig(snapshotConfig.copy(backupTarget = BackupTarget.LOCAL)) },
                            label = { Text("Local Storage") },
                            shape = CircleShape
                        )
                        FilterChip(
                            selected = snapshotConfig.backupTarget == BackupTarget.REMOTE_CLOUD,
                            onClick = onPickFolder,
                            label = { Text("Choose folder") },
                            shape = CircleShape
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        item { OutlinedButton(onClick = onPickFolder, modifier = Modifier.fillMaxWidth()) { Text("Choose backup folder") } }
        item { Text("Hosting & tools", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium) }
        item { SiteSettings() }
        item { RuntimeToolsCard() }

        item { Text("Application info", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium) }
        item {
            Surface(shape = RoundedCornerShape(18.dp)) {
                ListItem(headlineContent = { Text("About Hearth") },
                    leadingContent = { Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Icon(if (expanded == "About Hearth") Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
                    modifier = Modifier.clickable { expanded = if (expanded == "About Hearth") "" else "About Hearth" })
            }
        }
        if (expanded == "About Hearth") item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.Info,
                        title = "About Hearth"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Hearth Home Server",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                            text = "Hearth Private Source License — evaluation and inspection only",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Hearth provides a local dashboard, device telemetry, and phone-side administration tools.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            enabled = enabled,
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Preview
@Composable
fun SettingsScreenPreview() {
    HearthTheme {
        SettingsScreenContent(
            sentryConfig = SentryConfig(),
            alertConfig = AlertConfig(),
            snapshotConfig = SnapshotConfig(),
            alertHistoryCount = 2,
            testAlertStatus = null,
            isRooted = true,
            batteryState = BatteryThermalState(),
            onUpdateSentryConfig = {},
            onUpdateAlertConfig = {},
            onUpdateSnapshotConfig = {},
            onSendTestAlert = {}
        )
    }
}
