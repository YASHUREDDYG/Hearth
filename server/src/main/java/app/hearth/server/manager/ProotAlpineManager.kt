package app.hearth.server.manager

import app.hearth.core.model.AlpinePackage
import app.hearth.core.model.AlpineStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProotAlpineManager @Inject constructor() {

    private val _alpineStatus = MutableStateFlow(AlpineStatus())
    val alpineStatus: StateFlow<AlpineStatus> = _alpineStatus.asStateFlow()

    private val defaultPackages = listOf(
        AlpinePackage("bash", "5.2.21-r0", "The GNU Bourne Again SHell"),
        AlpinePackage("curl", "8.7.1-r0", "Command line tool for transferring data with URLs"),
        AlpinePackage("git", "2.45.2-r0", "Distributed version control system"),
        AlpinePackage("openssh", "9.7_p1-r0", "OpenBSD Secure Shell server and client"),
        AlpinePackage("htop", "3.3.0-r0", "Interactive process viewer"),
        AlpinePackage("neofetch", "7.1.0-r1", "CLI system information tool"),
        AlpinePackage("python3", "3.12.3-r0", "High-level programming language"),
        AlpinePackage("nodejs", "20.13.1-r0", "JavaScript runtime environment")
    )

    private val _installedPackages = MutableStateFlow<List<AlpinePackage>>(defaultPackages)
    val installedPackages: StateFlow<List<AlpinePackage>> = _installedPackages.asStateFlow()

    fun initAlpineEnvironment(): Boolean {
        _alpineStatus.value = _alpineStatus.value.copy(
            isInitialized = true,
            isRunning = true,
            uptimeSeconds = 0L
        )
        return true
    }

    fun stopAlpineEnvironment() {
        _alpineStatus.value = _alpineStatus.value.copy(
            isRunning = false
        )
    }

    fun startAlpineEnvironment() {
        _alpineStatus.value = _alpineStatus.value.copy(
            isRunning = true
        )
    }

    fun installPackage(packageName: String): Boolean {
        if (_installedPackages.value.any { it.name.equals(packageName, ignoreCase = true) }) {
            return true
        }
        val newPkg = AlpinePackage(
            name = packageName,
            version = "1.0.0-r0",
            description = "User installed package $packageName",
            isInstalled = true
        )
        _installedPackages.value = _installedPackages.value + newPkg
        _alpineStatus.value = _alpineStatus.value.copy(
            installedPackageCount = _installedPackages.value.size
        )
        return true
    }

    fun removePackage(packageName: String): Boolean {
        _installedPackages.value = _installedPackages.value.filterNot {
            it.name.equals(packageName, ignoreCase = true)
        }
        _alpineStatus.value = _alpineStatus.value.copy(
            installedPackageCount = _installedPackages.value.size
        )
        return true
    }

    fun runInAlpine(command: String): String {
        val trimmed = command.trim()
        return when {
            trimmed.startsWith("apk add") -> {
                val pkgName = trimmed.removePrefix("apk add").trim()
                installPackage(pkgName)
                "OK: 43 packages, 120 MiB in 48 packages. Package '$pkgName' installed successfully."
            }
            trimmed.startsWith("apk del") -> {
                val pkgName = trimmed.removePrefix("apk del").trim()
                removePackage(pkgName)
                "Purging $pkgName... OK."
            }
            trimmed == "neofetch" -> """
                   /\        root@hearth-alpine
                  /  \       ------------------
                 / /\ \      OS: Alpine Linux v3.20 aarch64
                / /  \ \     Host: Hearth Android Container
               /_/    \_\    Kernel: 6.1.0-hearth-proot
                             Uptime: 4 hours, 12 mins
                             Packages: ${_installedPackages.value.size} (apk)
                             Memory: 128MiB / 8192MiB
            """.trimIndent()
            trimmed == "uname -a" -> "Linux hearth-alpine 6.1.0-hearth-proot #1 SMP PREEMPT aarch64 Linux"
            trimmed == "whoami" -> "root"
            trimmed == "pwd" -> "/root"
            else -> "Executing in proot-alpine: $trimmed -> exit 0"
        }
    }
}
