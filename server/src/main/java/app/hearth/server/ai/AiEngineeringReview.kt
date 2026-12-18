package app.hearth.server.ai

import java.security.MessageDigest

data class EngineeringReview(
    val accepted: Boolean,
    val findings: List<String>,
    val fingerprint: String,
    val changedFiles: List<String>
)

/** Hearth's small patch policy. It reviews a proposed patch before any build step. */
class AiEngineeringReview {
    private val allowedRoots = setOf("app/", "ai/", "core/", "server/", "ui/", "dashboard-api/", "cluster/")
    private val forbidden = listOf(
        "Runtime.getRuntime().exec", "ProcessBuilder(", "DexClassLoader(", "setWorldReadable",
        "su -c", "curl | sh", "wget | sh", "chmod 777", "disableKeyguard"
    )
    private val secretPatterns = listOf(
        Regex("-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----"),
        Regex("(?i)(api[_-]?key|secret|token)\\s*[:=]\\s*['\"][^'\"]{12,}['\"]")
    )

    fun review(patch: String): EngineeringReview {
        val findings = mutableListOf<String>()
        if (patch.isBlank()) findings += "Patch is empty"
        if (patch.length > 512_000) findings += "Patch exceeds 512 KB"
        val files = patch.lineSequence().filter { it.startsWith("+++ b/") }
            .map { it.removePrefix("+++ b/") }.distinct().toList()
        files.forEach { file ->
            if (file.contains("..") || allowedRoots.none { file.startsWith(it) }) {
                findings += "File is outside the Hearth source allowlist: $file"
            }
            if (file.contains("/build/") || file.endsWith(".apk") || file.endsWith(".aab")) {
                findings += "Generated artifacts cannot be patched directly: $file"
            }
        }
        patch.lineSequence().forEachIndexed { index, line ->
            if (line.length > 240) findings += "Line ${index + 1} exceeds 240 characters"
            forbidden.firstOrNull { line.contains(it) }?.let { findings += "Line ${index + 1} contains blocked operation: $it" }
            if (secretPatterns.any { it.containsMatchIn(line) }) findings += "Line ${index + 1} looks like a credential or private key"
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(patch.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return EngineeringReview(findings.isEmpty(), findings.distinct(), digest, files)
    }
}
