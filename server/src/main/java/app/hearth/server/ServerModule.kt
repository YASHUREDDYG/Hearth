package app.hearth.server

import android.content.Context
import app.hearth.core.root.RootShellManager
import app.hearth.core.privilege.PrivilegeManager
import app.hearth.core.telemetry.HardwareTelemetryManager
import app.hearth.server.db.HearthDatabaseManager
import app.hearth.server.http.HearthHttpServer
import app.hearth.server.manager.BatteryThermalManager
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
import app.hearth.server.projects.HearthProjectManager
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
    fun provideTunnelManager(): TunnelManager = TunnelManager()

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
    fun provideSnapshotManager(@ApplicationContext context: Context): SnapshotManager = SnapshotManager(context)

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
        realShellEngine: RealShellEngine
    ): TerminalManager = TerminalManager(realShellEngine)

    @Provides
    @Singleton
    fun provideHearthHttpServer(
        @ApplicationContext context: Context,
        telemetryManager: HardwareTelemetryManager,
        shellEngine: RealShellEngine,
        databaseManager: HearthDatabaseManager,
        ai: app.hearth.ai.OnDeviceAiEngine,
        site: app.hearth.server.manager.FolderSite,
        snapshots: SnapshotManager,
        privilegeManager: PrivilegeManager,
        sshServer: SshSftpServerManager,
        alpine: ProotAlpineManager,
        tunnels: TunnelManager,
        projects: HearthProjectManager
    ): HearthHttpServer = HearthHttpServer(
        context, telemetryManager, shellEngine, databaseManager, ai, site, snapshots, privilegeManager, sshServer, alpine, tunnels, projects
    )
}
