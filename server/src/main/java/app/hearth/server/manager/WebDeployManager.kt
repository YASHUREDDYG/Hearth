package app.hearth.server.manager

import app.hearth.core.model.DeployLog
import app.hearth.core.model.WebDeployConfig
import app.hearth.core.model.WebHostingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WebDeployManager @Inject constructor() {

    private val _hostingStatus = MutableStateFlow(WebHostingStatus())
    val hostingStatus: StateFlow<WebHostingStatus> = _hostingStatus.asStateFlow()

    private val _deployConfig = MutableStateFlow(WebDeployConfig())
    val deployConfig: StateFlow<WebDeployConfig> = _deployConfig.asStateFlow()

    private val initialLogs = listOf(
        DeployLog(id = "log-01", timestampMillis = System.currentTimeMillis() - 7200000L, commitHash = "7f83a21", message = "Built static bundle in 1.4s", isSuccess = true),
        DeployLog(id = "log-02", timestampMillis = System.currentTimeMillis() - 86400000L, commitHash = "3e91b05", message = "Initial GitHub release deployed", isSuccess = true)
    )

    private val _deployLogs = MutableStateFlow<List<DeployLog>>(initialLogs)
    val deployLogs: StateFlow<List<DeployLog>> = _deployLogs.asStateFlow()

    fun startServer(port: Int = 8080) {
        _hostingStatus.value = _hostingStatus.value.copy(
            isRunning = true,
            port = port
        )
    }

    fun stopServer() {
        _hostingStatus.value = _hostingStatus.value.copy(
            isRunning = false
        )
    }

    fun configureGitHubDeploy(repoUrl: String, branch: String, buildCommand: String, secret: String) {
        _deployConfig.value = _deployConfig.value.copy(
            repoUrl = repoUrl,
            branch = branch,
            buildCommand = buildCommand,
            webhookSecret = secret
        )
    }

    fun triggerDeploy(): DeployLog {
        val hash = UUID.randomUUID().toString().take(7)
        val newLog = DeployLog(
            commitHash = hash,
            message = "Triggered deploy for ${_deployConfig.value.branch} branch ($hash)",
            isSuccess = true
        )
        _deployLogs.value = listOf(newLog) + _deployLogs.value
        _deployConfig.value = _deployConfig.value.copy(
            lastDeployTimestamp = newLog.timestampMillis
        )
        _hostingStatus.value = _hostingStatus.value.copy(
            totalRequestsServed = _hostingStatus.value.totalRequestsServed + 1
        )
        return newLog
    }

    fun generateNewWebhookSecret(): String {
        val newSecret = "whsec_hearth_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        _deployConfig.value = _deployConfig.value.copy(webhookSecret = newSecret)
        return newSecret
    }
}
