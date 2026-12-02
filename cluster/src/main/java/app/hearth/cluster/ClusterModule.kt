package app.hearth.cluster

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ClusterModule {

    @Provides
    @Singleton
    fun provideClusterMeshManager(): ClusterMeshManager = ClusterMeshManager()
}
