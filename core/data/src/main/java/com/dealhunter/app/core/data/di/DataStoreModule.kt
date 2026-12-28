package com.dealhunter.app.core.data.di

import com.dealhunter.app.core.data.network.ApiKeyProviderImpl
import com.dealhunter.app.core.data.network.MatureContentPolicyImpl
import com.dealhunter.app.core.network.ApiKeyProvider
import com.dealhunter.app.core.network.MatureContentPolicy
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataStoreModule {
    @Binds
    @Singleton
    abstract fun bindApiKeyProvider(impl: ApiKeyProviderImpl): ApiKeyProvider

    @Binds
    @Singleton
    abstract fun bindMatureContentPolicy(impl: MatureContentPolicyImpl): MatureContentPolicy
}
