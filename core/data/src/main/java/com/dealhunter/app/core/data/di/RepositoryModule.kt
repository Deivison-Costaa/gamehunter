package com.dealhunter.app.core.data.di

import com.dealhunter.app.core.data.backup.UserDataBackupRepositoryImpl
import com.dealhunter.app.core.data.repository.ApiKeyRepositoryImpl
import com.dealhunter.app.core.data.repository.EventCalendarRepositoryImpl
import com.dealhunter.app.core.data.repository.GameRepositoryImpl
import com.dealhunter.app.core.data.repository.HltbRepositoryImpl
import com.dealhunter.app.core.data.repository.MyListRepositoryImpl
import com.dealhunter.app.core.data.repository.PriceAlertRepositoryImpl
import com.dealhunter.app.core.data.repository.ProtonDbRepositoryImpl
import com.dealhunter.app.core.data.repository.SteamPlayersRepositoryImpl
import com.dealhunter.app.core.data.repository.TwitchRepositoryImpl
import com.dealhunter.app.core.data.repository.WishlistRepositoryImpl
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.domain.repository.EventCalendarRepository
import com.dealhunter.app.core.domain.repository.GameRepository
import com.dealhunter.app.core.domain.repository.HltbRepository
import com.dealhunter.app.core.domain.repository.MyListRepository
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.repository.ProtonDbRepository
import com.dealhunter.app.core.domain.repository.SteamPlayersRepository
import com.dealhunter.app.core.domain.repository.TwitchRepository
import com.dealhunter.app.core.domain.repository.UserDataBackupRepository
import com.dealhunter.app.core.domain.repository.WishlistRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton
    abstract fun bindGameRepository(impl: GameRepositoryImpl): GameRepository

    @Binds @Singleton
    abstract fun bindWishlistRepository(impl: WishlistRepositoryImpl): WishlistRepository

    @Binds @Singleton
    abstract fun bindMyListRepository(impl: MyListRepositoryImpl): MyListRepository

    @Binds @Singleton
    abstract fun bindApiKeyRepository(impl: ApiKeyRepositoryImpl): ApiKeyRepository

    @Binds @Singleton
    abstract fun bindPriceAlertRepository(impl: PriceAlertRepositoryImpl): PriceAlertRepository

    @Binds @Singleton
    abstract fun bindHltbRepository(impl: HltbRepositoryImpl): HltbRepository

    @Binds @Singleton
    abstract fun bindEventCalendarRepository(impl: EventCalendarRepositoryImpl): EventCalendarRepository

    @Binds @Singleton
    abstract fun bindProtonDbRepository(impl: ProtonDbRepositoryImpl): ProtonDbRepository

    @Binds @Singleton
    abstract fun bindTwitchRepository(impl: TwitchRepositoryImpl): TwitchRepository

    @Binds @Singleton
    abstract fun bindUserDataBackupRepository(impl: UserDataBackupRepositoryImpl): UserDataBackupRepository

    @Binds @Singleton
    abstract fun bindSteamPlayersRepository(impl: SteamPlayersRepositoryImpl): SteamPlayersRepository
}
