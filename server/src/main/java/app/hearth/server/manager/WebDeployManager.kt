package app.hearth.server.manager

import app.hearth.core.model.DeployLog
import app.hearth.core.model.WebDeployConfig
import app.hearth.core.model.WebHostingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Deployment state remains inactive until a real build and webhook adapter is configured. */
@Singleton
class WebDeployManager @Inject constructor() {
    private val _hostingStatus = MutableStateFlow(WebHostingStatus())
    val hostingStatus: StateFlow<WebHostingStatus> = _hostingStatus.asStateFlow()

    private val _deployConfig = MutableStateFlow(WebDeployConfig())
    val deployConfig: StateFlow<WebDeployConfig> = _deployConfig.asStateFlow()

    private val _deployLogs = MutableStateFlow<List<DeployLog>>(emptyList())
    val deployLogs: StateFlow<List<DeployLog>> = _deployLogs.asStateFlow()

    fun startServer(port: Int = 8080) {
        _hostingStatus.value = WebHostingStatus()
    }

    fun stopServer() {
        _hostingStatus.value = WebHostingStatus()
    }

    fun configureGitHubDeploy(repoUrl: String, branch: String, buildCommand: String, secret: String) {
        _deployConfig.value = _deployConfig.value.copy(
            repoUrl = repoUrl,
            branch = branch,
            buildCommand = buildCommand,
            webhookSecret = secret,
            isAutoDeployEnabled = false
        )
    }

    fun triggerDeploy(): DeployLog {
        val failed = DeployLog(
            id = UUID.randomUUID().toString(),
            timestampMillis = System.currentTimeMillis(),
            commitHash = "",
            message = "Deployment unavailable: no repository build or webhook adapter is installed.",
            isSuccess = false
        )
        _deployLogs.value = listOf(failed) + _deployLogs.value
        return failed
    }

    fun generateNewWebhookSecret(): String {
        val bytes = ByteArray(32).also(SecureRandom()::nextBytes)
        val secret = "whsec_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        _deployConfig.value = _deployConfig.value.copy(webhookSecret = secret)
        return secret
    }

    /** Verify a GitHub-style sha256 signature without executing the webhook. */
    fun verifyWebhookSignature(payload: ByteArray, signatureHeader: String): Boolean {
        val secret = _deployConfig.value.webhookSecret
        if (secret.isBlank() || payload.isEmpty()) return false
        val supplied = signatureHeader.removePrefix("sha256=").trim().lowercase()
        if (supplied.length != 64 || supplied.any { it !in "0123456789abcdef" }) return false
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        val expected = mac.doFinal(payload).joinToString("") { "%02x".format(it) }
        return java.security.MessageDigest.isEqual(expected.toByteArray(StandardCharsets.US_ASCII), supplied.toByteArray(StandardCharsets.US_ASCII))
    }
}
