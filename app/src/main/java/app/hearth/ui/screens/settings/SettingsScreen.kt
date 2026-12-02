package app.hearth.ui.screens.settings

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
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
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Hardware protection, alerts, root controls & system credits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                HearthChip(
                    text = if (isRooted) "SU Root Active" else "Unrooted",
                    containerColor = if (isRooted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isRooted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. ROOT SU HARDWARE CONTROLS CARD
        item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.DeveloperMode,
                        title = "Root SU Hardware Controls"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isRooted) "Sysfs Hardware Direct Control: ACTIVE" else "Sysfs Hardware Direct Control: UNROOTED (Fallback Mode)",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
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
                            "When charge limit (${sentryConfig.targetThresholdPercent}%) or thermal limit is reached, Hearth directly writes to Linux kernel sysfs nodes via SU root shell to halt battery charging."
                        else
                            "Device is not rooted. Hearth uses smart plug webhooks and notification alerts as fallback hardware protection.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. BATTERY & THERMAL SENTRY LIMITS CARD (50%-95% SLIDER)
        item {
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
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Halts charging to prevent swelling (50% - 95%)",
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
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Triggers thermal throttling on overheat",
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

        // 3. TELEGRAM BOT & WEBHOOK ALERTS CARD
        item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Telegram Bot & Webhook Alerts"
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
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = alertConfig.telegramBotToken,
                        onValueChange = { onUpdateAlertConfig(alertConfig.copy(telegramBotToken = it)) },
                        label = { Text("Telegram Bot Token") },
                        placeholder = { Text("123456789:ABCdefGhIJKlmNoPQ...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = alertConfig.telegramChatId,
                        onValueChange = { onUpdateAlertConfig(alertConfig.copy(telegramChatId = it)) },
                        label = { Text("Telegram Chat ID") },
                        placeholder = { Text("-100123456789") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Alert Channels", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold))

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
                                },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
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
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Notification Alert", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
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
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // 4. SCHEDULED SNAPSHOT VAULT SETTINGS CARD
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

                    Text("Backup Target", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold))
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
                            onClick = { onUpdateSnapshotConfig(snapshotConfig.copy(backupTarget = BackupTarget.REMOTE_CLOUD)) },
                            label = { Text("Remote Cloud") },
                            shape = CircleShape
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Backup Schedule", style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackupFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = snapshotConfig.frequency == freq,
                                onClick = { onUpdateSnapshotConfig(snapshotConfig.copy(frequency = freq)) },
                                label = { Text(freq.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }
        }

        // 5. ABOUT SECTION WITH GPL-3.0 HOMEDROID CREDIT
        item {
            HearthCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.Info,
                        title = "About Hearth"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Hearth Home Server Manager v1.0",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Licensed under GNU General Public License v3.0 (GPL-3.0)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Includes credits and code adapted from Homedroid GPL-3.0 Android project. Powered by embedded Alpine Linux proot, real ProcessBuilder shell engines, and on-device neural AI models.",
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
                fontFamily = FontFamily.Serif,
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
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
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
