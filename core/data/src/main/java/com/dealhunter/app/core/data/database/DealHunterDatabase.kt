package com.dealhunter.app.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dealhunter.app.core.data.database.converter.Converters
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
import com.dealhunter.app.core.data.database.entity.AlertLogEntity
import com.dealhunter.app.core.data.database.entity.DealEntity
import com.dealhunter.app.core.data.database.entity.EventCalendarCacheEntity
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.data.database.entity.HltbCacheEntity
import com.dealhunter.app.core.data.database.entity.PriceAlertEntity
import com.dealhunter.app.core.data.database.entity.PriceHistoryEntity
import com.dealhunter.app.core.data.database.entity.SavedGameEntity
import com.dealhunter.app.core.data.database.entity.SearchHistoryEntity
import com.dealhunter.app.core.data.database.entity.WishlistEntity

@Database(
    entities = [
        GameEntity::class,
        DealEntity::class,
        WishlistEntity::class,
        SavedGameEntity::class,
        SearchHistoryEntity::class,
        AlertLogEntity::class,
        PriceHistoryEntity::class,
        PriceAlertEntity::class,
        HltbCacheEntity::class,
        EventCalendarCacheEntity::class,
    ],
    version = 21,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class DealHunterDatabase : RoomDatabase() {
    companion object {
        const val DB_NAME = "dealhunter.db"
    }

    abstract fun gameDao(): GameDao

    abstract fun dealDao(): DealDao

    abstract fun wishlistDao(): WishlistDao

    abstract fun savedGameDao(): SavedGameDao

    abstract fun searchHistoryDao(): SearchHistoryDao

    abstract fun alertLogDao(): AlertLogDao

    abstract fun priceHistoryDao(): PriceHistoryDao

    abstract fun priceAlertDao(): PriceAlertDao

    abstract fun hltbCacheDao(): HltbCacheDao

    abstract fun eventCalendarCacheDao(): EventCalendarCacheDao
}
