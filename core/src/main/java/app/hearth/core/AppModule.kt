package app.hearth.core

import android.content.Context
import app.hearth.core.root.RootShellManager
import app.hearth.core.privilege.PrivilegeManager
import app.hearth.core.telemetry.HardwareTelemetryManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    abstract fun bindHearthLogger(impl: DefaultHearthLogger): HearthLogger

    companion object {
        @Provides
        @Singleton
        fun provideHardwareTelemetryManager(
            @ApplicationContext context: Context
        ): HardwareTelemetryManager = HardwareTelemetryManager(context)

        @Provides
        @Singleton
        fun provideRootShellManager(): RootShellManager = RootShellManager()

        @Provides
        @Singleton
        fun providePrivilegeManager(
            @ApplicationContext context: Context,
            rootShellManager: RootShellManager
        ): PrivilegeManager = PrivilegeManager(context, rootShellManager)
    }
}
