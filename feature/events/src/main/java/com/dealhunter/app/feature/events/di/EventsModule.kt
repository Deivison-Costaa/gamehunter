package com.dealhunter.app.feature.events.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object EventsModule {
    @Provides
    @Singleton
    fun provideEventsJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
}
