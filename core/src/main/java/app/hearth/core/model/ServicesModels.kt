package app.hearth.core.model

import java.util.UUID

// --- Alpine Linux Proot Models ---
data class AlpineStatus(
    val isInitialized: Boolean = false,
    val isRunning: Boolean = false,
    val rootfsSizeBytes: Long = 0,
    val installedPackageCount: Int = 0,
    val version: String = "Not installed",
    val uptimeSeconds: Long = 0L,
    val memoryUsageMb: Int = 0
)

data class AlpinePackage(
    val name: String,
    val version: String,
    val description: String,
    val isInstalled: Boolean = true
)

// --- SSH / SFTP Server Models ---
data class SshServerStatus(
    val isRunning: Boolean = false,
    val port: Int = 2222,
    val sftpEnabled: Boolean = true,
    val activeSessionCount: Int = 0,
    val hostKeyFingerprint: String = ""
)

data class SshSession(
    val id: String = UUID.randomUUID().toString().take(8),
    val user: String = "",
    val clientIp: String = "",
    val connectedAtMillis: Long = 0L,
    val protocol: String = "SSH-2.0"
)

data class SshKeyPair(
    val keyType: String = "Ed25519",
    val publicKey: String = "",
    val privateKeyFingerprint: String = ""
)

// --- Multi-Node Network Models ---
enum class NodeType {
    WIFI,
    MDNS,
    HOTSPOT,
    CELLULAR,
    TETHERING,
    GLOBAL_RELAY
}

data class NodeEndpoint(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: NodeType,
    val interfaceName: String,
    val ipAddress: String,
    val url: String,
    val status: String = "ACTIVE",
    val isPrimary: Boolean = false
)

// --- Tunnels & VPN Models ---
data class TunnelStatus(
    val isActive: Boolean = false,
    val publicUrl: String = "",
    val isConnecting: Boolean = false,
    val cloudflareActive: Boolean = isActive,
    val cloudflareUrl: String = publicUrl,
    val globalTunnelActive: Boolean = isActive,
    val globalTunnelUrl: String = publicUrl,
    val tailscaleConnected: Boolean = false,
    val tailscaleIp: String = "",
    val deviceName: String = "hearth-node-01"
)

data class RoutingRule(
    val id: String = UUID.randomUUID().toString().take(8),
    val publicPath: String,
    val localPort: Int,
    val targetService: String
)

// --- Web Deploy Engine Models ---
data class WebHostingStatus(
    val isRunning: Boolean = false,
    val port: Int = 8080,
    val deployedAppsCount: Int = 0,
    val totalRequestsServed: Long = 0L
)

data class WebDeployConfig(
    val repoUrl: String = "",
    val branch: String = "main",
    val buildCommand: String = "npm run build",
    val webhookSecret: String = "",
    val lastDeployTimestamp: Long = 0L,
    val isAutoDeployEnabled: Boolean = false
)

data class DeployLog(
    val id: String = UUID.randomUUID().toString().take(8),
    val timestampMillis: Long = System.currentTimeMillis(),
    val commitHash: String = "",
    val message: String = "",
    val isSuccess: Boolean = false
)

// --- Terminal Models ---
data class TerminalOutputLine(
    val text: String,
    val isError: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

// --- Routine Automation Models ---
enum class TriggerType {
    THERMAL_OVERHEAT,
    BATTERY_THRESHOLD,
    SCHEDULED_TIME
}

enum class ActionType {
    TELEGRAM_ALERT,
    SNAPSHOT_BACKUP,
    RESTART_SERVICE,
    RUN_ALPINE_CMD
}

data class Routine(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val triggerType: TriggerType,
    val triggerCondition: String,
    val actionType: ActionType,
    val actionDetail: String,
    val isEnabled: Boolean = true,
    val lastTriggeredMillis: Long? = null
)

// --- On-Device AI Models ---
data class AiModelInfo(
    val id: String,
    val name: String,
    val parameterSize: String,
    val isDownloaded: Boolean = false,
    val downloadSizeBytes: Long = 0L,
    val contextLength: Int = 4096
)

enum class AiRole {
    USER, ASSISTANT, SYSTEM
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString().take(8),
    val role: AiRole,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

// --- Cluster Mesh Models ---
enum class NodeRole {
    MASTER, WORKER
}

data class ClusterNode(
    val id: String,
    val name: String,
    val ipAddress: String,
    val role: NodeRole = NodeRole.WORKER,
    val batteryPercent: Int = 85,
    val cpuUsagePercent: Float = 14.5f,
    val isOnline: Boolean = true
)

data class OffloadTask(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val targetNodeId: String,
    val status: String = "Running"
)

data class MigrationJob(
    val id: String = UUID.randomUUID().toString().take(8),
    val serviceName: String,
    val sourceNodeId: String,
    val targetNodeId: String,
    val progressPercent: Int = 100
)
