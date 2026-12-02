package app.hearth.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
import androidx.hilt.navigation.compose.hiltViewModel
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

    SettingsScreenContent(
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
            testAlertStatus = if (event != null) "Test alert sent to Telegram/Webhook successfully!" else "Alert failed (disabled)."
        }
    )
}

@Composable
fun SettingsScreenContent(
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "System Settings",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "Configure hardware protection, backup vault, and notification alerts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HearthChip(
                    text = if (isRooted) "SU Root Active" else "Unrooted",
                    containerColor = if (isRooted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isRooted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ROOT BATTERY CONTROL STATUS CARD
        item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.DeveloperMode,
                        title = "Root SU Hardware Battery Sentry"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isRooted) "Direct Sysfs Hardware Control: ACTIVE" else "Direct Sysfs Hardware Control: UNROOTED (Fallback Mode)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isRooted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Sysfs Node: /sys/class/power_supply/battery/charging_enabled",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isRooted)
                            "When battery charge limit (${sentryConfig.targetThresholdPercent}%) or thermal limit is reached, Hearth directly writes to Linux kernel sysfs nodes via SU root shell to halt physical battery charging."
                        else
                            "Device is not rooted. Hearth uses smart plug webhooks and notification alerts as fallback protection.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. SMART BATTERY & THERMAL SENTRY SETTINGS
        item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = "Smart Battery & Thermal Sentry"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Target Charge Limit (${sentryConfig.targetThresholdPercent}%)", style = MaterialTheme.typography.titleMedium)
                            Text("Prevents battery swelling by halting charge", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Slider(
                        value = sentryConfig.targetThresholdPercent.toFloat(),
                        onValueChange = { onUpdateSentryConfig(sentryConfig.copy(targetThresholdPercent = it.roundToInt())) },
                        valueRange = 50f..95f,
                        steps = 8
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Max Thermal Limit (%.0f°C)".format(sentryConfig.maxTempCelsius), style = MaterialTheme.typography.titleMedium)
                            Text("Triggers thermal throttling on overheat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Slider(
                        value = sentryConfig.maxTempCelsius,
                        onValueChange = { onUpdateSentryConfig(sentryConfig.copy(maxTempCelsius = (it * 10).roundToInt() / 10f)) },
                        valueRange = 38f..55f,
                        steps = 16
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    SettingToggleRow(
                        title = "Enable Battery Protection",
                        subtitle = "Auto-halt charging when target limit reached",
                        checked = sentryConfig.enableProtection,
                        onCheckedChange = { onUpdateSentryConfig(sentryConfig.copy(enableProtection = it)) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingToggleRow(
                        title = "Auto-Throttle on Overheat",
                        subtitle = "Limit CPU power state when temperature exceeds limit",
                        checked = sentryConfig.autoThrottleOnOverheat,
                        onCheckedChange = { onUpdateSentryConfig(sentryConfig.copy(autoThrottleOnOverheat = it)) }
                    )
                }
            }
        }

        // 2. HEALTH ALERTS (TELEGRAM / WEBHOOK) SETTINGS
        item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Server Health Alerts (Telegram / Webhook)"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    SettingToggleRow(
                        title = "Alert System Active",
                        subtitle = "Dispatch notifications on thermal & server events",
                        checked = alertConfig.isEnabled,
                        onCheckedChange = { onUpdateAlertConfig(alertConfig.copy(isEnabled = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = alertConfig.webhookUrl,
                        onValueChange = { onUpdateAlertConfig(alertConfig.copy(webhookUrl = it)) },
                        label = { Text("Webhook URL") },
                        placeholder = { Text("https://hooks.slack.com/services/...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = alertConfig.telegramBotToken,
                        onValueChange = { onUpdateAlertConfig(alertConfig.copy(telegramBotToken = it)) },
                        label = { Text("Telegram Bot Token") },
                        placeholder = { Text("123456789:ABCdefGhIJKlmNoPQ...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = alertConfig.telegramChatId,
                        onValueChange = { onUpdateAlertConfig(alertConfig.copy(telegramChatId = it)) },
                        label = { Text("Telegram Chat ID") },
                        placeholder = { Text("-100123456789") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Alert Channels", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Spacer(modifier = Modifier.height(8.dp))

                    AlertChannel.entries.forEach { channel ->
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
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (channel) {
                                    AlertChannel.BATTERY_HIGH_TEMP -> "High Battery Temp (>45°C)"
                                    AlertChannel.BATTERY_FULL -> "Charge Threshold Reached (80%)"
                                    AlertChannel.SERVER_OFFLINE -> "Server Offline / Heartbeat"
                                    AlertChannel.STORAGE_LOW -> "Low Storage Warning (<10%)"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onSendTestAlert,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Notification Alert")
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
                            text = "Dispatched $alertHistoryCount alert event(s) in current session.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        // 3. SCHEDULED SNAPSHOT VAULT SETTINGS
        item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.CloudUpload,
                        title = "Snapshot Vault Schedule & Target"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    SettingToggleRow(
                        title = "Automated System Snapshots",
                        subtitle = "Periodic backups of server containers & data",
                        checked = snapshotConfig.autoBackupEnabled,
                        onCheckedChange = { onUpdateSnapshotConfig(snapshotConfig.copy(autoBackupEnabled = it)) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Backup Target", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = snapshotConfig.backupTarget == BackupTarget.LOCAL,
                            onClick = { onUpdateSnapshotConfig(snapshotConfig.copy(backupTarget = BackupTarget.LOCAL)) },
                            label = { Text("Local Storage") }
                        )
                        FilterChip(
                            selected = snapshotConfig.backupTarget == BackupTarget.REMOTE_CLOUD,
                            onClick = { onUpdateSnapshotConfig(snapshotConfig.copy(backupTarget = BackupTarget.REMOTE_CLOUD)) },
                            label = { Text("Remote Cloud") }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Backup Schedule", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackupFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = snapshotConfig.frequency == freq,
                                onClick = { onUpdateSnapshotConfig(snapshotConfig.copy(frequency = freq)) },
                                label = { Text(freq.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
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
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
