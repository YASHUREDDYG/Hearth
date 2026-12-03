package app.hearth.server

import android.content.Context
import app.hearth.ai.OnDeviceAiEngine
import app.hearth.core.root.RootShellManager
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.db.HearthDatabaseManager
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.BatteryThermalManager
import app.hearth.server.manager.HearthJavaTunnelEngine
import app.hearth.server.manager.HearthMdnsDiscovery
import app.hearth.server.manager.MultiNodeNetworkManager
import app.hearth.server.manager.ProotAlpineManager
import app.hearth.server.manager.RoutineEngine
import app.hearth.server.manager.SnapshotManager
import app.hearth.server.manager.SshSftpServerManager
import app.hearth.server.manager.TerminalManager
import app.hearth.server.manager.TunnelManager
import app.hearth.server.manager.WebDeployManager
import app.hearth.server.notifier.HealthAlertNotifier
import app.hearth.server.repository.TemplateDeploymentRepository
import app.hearth.server.shell.RealShellEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ServerModule {

    @Provides
    @Singleton
    fun provideHearthDatabaseManager(
        @ApplicationContext context: Context
    ): HearthDatabaseManager = HearthDatabaseManager(context)

    @Provides
    @Singleton
    fun provideRealShellEngine(
        rootShellManager: RootShellManager
    ): RealShellEngine = RealShellEngine(rootShellManager)

    @Provides
    @Singleton
    fun provideProotAlpineManager(): ProotAlpineManager = ProotAlpineManager()

    @Provides
    @Singleton
    fun provideSshSftpServerManager(
        rootShellManager: RootShellManager
    ): SshSftpServerManager = SshSftpServerManager(rootShellManager)

    @Provides
    @Singleton
    fun provideMultiNodeNetworkManager(
        @ApplicationContext context: Context
    ): MultiNodeNetworkManager = MultiNodeNetworkManager(context)

    @Provides
    @Singleton
    fun provideHearthMdnsDiscovery(
        @ApplicationContext context: Context
    ): HearthMdnsDiscovery = HearthMdnsDiscovery(context)

    @Provides
    @Singleton
    fun provideHearthJavaTunnelEngine(): HearthJavaTunnelEngine = HearthJavaTunnelEngine()

    @Provides
    @Singleton
    fun provideTunnelManager(
        javaTunnelEngine: HearthJavaTunnelEngine
    ): TunnelManager = TunnelManager(javaTunnelEngine)

    @Provides
    @Singleton
    fun provideWebDeployManager(): WebDeployManager = WebDeployManager()

    @Provides
    @Singleton
    fun provideHealthAlertNotifier(): HealthAlertNotifier = HealthAlertNotifier()

    @Provides
    @Singleton
    fun provideBatteryThermalManager(
        healthAlertNotifier: HealthAlertNotifier,
        rootShellManager: RootShellManager
    ): BatteryThermalManager = BatteryThermalManager(healthAlertNotifier, rootShellManager)

    @Provides
    @Singleton
    fun provideSnapshotManager(): SnapshotManager = SnapshotManager()

    @Provides
    @Singleton
    fun provideTemplateDeploymentRepository(): TemplateDeploymentRepository = TemplateDeploymentRepository()

    @Provides
    @Singleton
    fun provideRoutineEngine(
        healthAlertNotifier: HealthAlertNotifier,
        snapshotManager: SnapshotManager,
        prootAlpineManager: ProotAlpineManager
    ): RoutineEngine = RoutineEngine(healthAlertNotifier, snapshotManager, prootAlpineManager)

    @Provides
    @Singleton
    fun provideTerminalManager(
        prootAlpineManager: ProotAlpineManager
    ): TerminalManager = TerminalManager(prootAlpineManager)

    @Provides
    @Singleton
    fun provideHearthHttpServer(
        @ApplicationContext context: Context,
        telemetryManager: HardwareTelemetryManager,
        shellEngine: RealShellEngine,
        alpineManager: ProotAlpineManager,
        sshManager: SshSftpServerManager,
        tunnelManager: TunnelManager,
        webDeployManager: WebDeployManager,
        aiEngine: OnDeviceAiEngine,
        rootShellManager: RootShellManager,
        databaseManager: HearthDatabaseManager
    ): HearthHttpServer = HearthHttpServer(
        context, telemetryManager, shellEngine, alpineManager,
        sshManager, tunnelManager, webDeployManager, aiEngine, rootShellManager, databaseManager
    )
}
