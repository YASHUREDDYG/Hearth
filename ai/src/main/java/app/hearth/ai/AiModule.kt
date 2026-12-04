package app.hearth.ai

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {

    @Provides
    @Singleton
    fun provideOnDeviceAiEngine(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): OnDeviceAiEngine = OnDeviceAiEngine(context)
}
