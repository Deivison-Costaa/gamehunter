package com.dealhunter.app.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dealhunter.app.core.data.database.converter.Converters
import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.EventCalendarCacheDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.HltbCacheDao
import com.dealhunter.app.core.data.database.dao.PriceAlertDao
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.AlertLogEntity
import com.dealhunter.app.core.data.database.entity.EventCalendarCacheEntity
import com.dealhunter.app.core.data.database.entity.GameEntity
import com.dealhunter.app.core.data.database.entity.HltbCacheEntity
import com.dealhunter.app.core.data.database.entity.PriceAlertEntity
import com.dealhunter.app.core.data.database.entity.SavedGameEntity

@Database(
    entities = [
        GameEntity::class,
        SavedGameEntity::class,
        AlertLogEntity::class,
        PriceAlertEntity::class,
        HltbCacheEntity::class,
        EventCalendarCacheEntity::class,
    ],
    version = 23,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class DealHunterDatabase : RoomDatabase() {
    companion object {
        const val DB_NAME = "dealhunter.db"
    }

    abstract fun gameDao(): GameDao

    abstract fun savedGameDao(): SavedGameDao

    abstract fun alertLogDao(): AlertLogDao

    abstract fun priceAlertDao(): PriceAlertDao

    abstract fun hltbCacheDao(): HltbCacheDao

    abstract fun eventCalendarCacheDao(): EventCalendarCacheDao
}
