package app.hearth.server.manager

import app.hearth.core.model.AlpinePackage
import app.hearth.core.model.AlpineStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** State holder for an optional Linux runtime. This build does not bundle one. */
@Singleton
class ProotAlpineManager @Inject constructor() {
    private val _alpineStatus = MutableStateFlow(AlpineStatus())
    val alpineStatus: StateFlow<AlpineStatus> = _alpineStatus.asStateFlow()

    private val _installedPackages = MutableStateFlow<List<AlpinePackage>>(emptyList())
    val installedPackages: StateFlow<List<AlpinePackage>> = _installedPackages.asStateFlow()

    fun initAlpineEnvironment(): Boolean = false

    fun stopAlpineEnvironment() {
        _alpineStatus.value = AlpineStatus()
    }

    fun startAlpineEnvironment() {
        _alpineStatus.value = AlpineStatus()
    }

    fun installPackage(packageName: String): Boolean = false

    fun removePackage(packageName: String): Boolean = false

    fun runInAlpine(command: String): String =
        "Alpine Linux is unavailable because no root filesystem or proot runtime is installed."
}
