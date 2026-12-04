package app.hearth.core.model

enum class TemplateStatus {
    AVAILABLE,
    DEPLOYING,
    INSTALLED,
    FAILED,
    UNAVAILABLE
}

data class AppTemplate(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val iconName: String,
    val status: TemplateStatus = TemplateStatus.AVAILABLE,
    val port: Int,
    val memoryMb: Int
)

object PresetAppTemplates {
    val defaultTemplates = listOf(
        AppTemplate(
            id = "home-assistant",
            name = "Home Assistant",
            category = "Home Automation",
            description = "Central hub for home automation, IoT sensors, and smart device controls.",
            iconName = "ic_home",
            status = TemplateStatus.UNAVAILABLE,
            port = 8123,
            memoryMb = 512
        ),
        AppTemplate(
            id = "pihole-alt",
            name = "Pi-hole Alt",
            category = "Network Security",
            description = "Network-wide ad blocker and DNS sinkhole protecting all connected devices.",
            iconName = "ic_security",
            status = TemplateStatus.UNAVAILABLE,
            port = 8080,
            memoryMb = 256
        ),
        AppTemplate(
            id = "vault-nas",
            name = "Vault NAS",
            category = "File Storage",
            description = "Encrypted private file vault and local cloud document storage.",
            iconName = "ic_folder",
            status = TemplateStatus.UNAVAILABLE,
            port = 9000,
            memoryMb = 512
        ),
        AppTemplate(
            id = "media-server",
            name = "Media Server",
            category = "Media Stream",
            description = "Stream high-definition movies, music collections, and household photos.",
            iconName = "ic_play",
            status = TemplateStatus.UNAVAILABLE,
            port = 8096,
            memoryMb = 1024
        ),
        AppTemplate(
            id = "security-guard",
            name = "Security Guard",
            category = "Security",
            description = "Local RTSP camera feed recorder with motion detection and sentry logs.",
            iconName = "ic_videocam",
            status = TemplateStatus.UNAVAILABLE,
            port = 8443,
            memoryMb = 512
        )
    )
}
