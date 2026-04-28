package com.dealhunter.app.core.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dealhunter.app.core.data.database.DealHunterDatabase
import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.DealDao
import com.dealhunter.app.core.data.database.dao.EventCalendarCacheDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.HltbCacheDao
import com.dealhunter.app.core.data.database.dao.PriceAlertDao
import com.dealhunter.app.core.data.database.dao.PriceHistoryDao
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.dao.SearchHistoryDao
import com.dealhunter.app.core.data.database.dao.WishlistDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    private val MIGRATION_4_5 =
        object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_games ADD COLUMN keyshopPrice REAL")
                db.execSQL("ALTER TABLE saved_games ADD COLUMN keyshopCurrency TEXT")
            }
        }

    private val MIGRATION_5_6 =
        object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_games ADD COLUMN ignoreKeyshopFromBestPrice INTEGER NOT NULL DEFAULT 0")
            }
        }

    private val MIGRATION_6_7 =
        object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hltb_cache (
                        queryNorm TEXT NOT NULL PRIMARY KEY,
                        matchedName TEXT NOT NULL,
                        releaseYear INTEGER,
                        mainHours REAL,
                        mainPlusHours REAL,
                        completionistHours REAL,
                        confidence REAL NOT NULL,
                        fetchedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

    private val MIGRATION_7_8 =
        object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS event_calendar_cache (
                        cacheKey TEXT NOT NULL PRIMARY KEY,
                        payload TEXT NOT NULL,
                        fetchedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): DealHunterDatabase = Room
        .databaseBuilder(context, DealHunterDatabase::class.java, DealHunterDatabase.DB_NAME)
        // Preserve user data (saved games, price alerts, wishlist) across app updates.
        // Only destroy on downgrade — schema bumps must come with a Migration.
        .fallbackToDestructiveMigrationOnDowngrade()
        .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
        .build()

    @Provides fun provideGameDao(db: DealHunterDatabase): GameDao = db.gameDao()

    @Provides fun provideDealDao(db: DealHunterDatabase): DealDao = db.dealDao()

    @Provides fun provideWishlistDao(db: DealHunterDatabase): WishlistDao = db.wishlistDao()

    @Provides fun provideSavedGameDao(db: DealHunterDatabase): SavedGameDao = db.savedGameDao()

    @Provides fun provideSearchHistoryDao(db: DealHunterDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides fun provideAlertLogDao(db: DealHunterDatabase): AlertLogDao = db.alertLogDao()

    @Provides fun providePriceHistoryDao(db: DealHunterDatabase): PriceHistoryDao = db.priceHistoryDao()

    @Provides fun providePriceAlertDao(db: DealHunterDatabase): PriceAlertDao = db.priceAlertDao()

    @Provides fun provideHltbCacheDao(db: DealHunterDatabase): HltbCacheDao = db.hltbCacheDao()

    @Provides
    fun provideEventCalendarCacheDao(db: DealHunterDatabase): EventCalendarCacheDao = db.eventCalendarCacheDao()
}
