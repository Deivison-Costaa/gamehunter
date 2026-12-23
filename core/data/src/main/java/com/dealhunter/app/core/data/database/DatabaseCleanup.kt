package com.dealhunter.app.core.data.database

import android.content.Context
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.DealDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.PriceHistoryDao
import com.dealhunter.app.core.data.database.dao.SearchHistoryDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseCleanup
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val gameDao: GameDao,
        private val dealDao: DealDao,
        private val priceHistoryDao: PriceHistoryDao,
        private val alertLogDao: AlertLogDao,
        private val searchHistoryDao: SearchHistoryDao,
    ) {
        suspend fun pruneOldData() = withContext(Dispatchers.IO) {
            runCatching {
                val sevenDaysAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000

                gameDao.deleteCachedBefore(sevenDaysAgo)
                dealDao.deleteOlderThan(sevenDaysAgo)
                priceHistoryDao.deleteOlderThan(thirtyDaysAgo)
                alertLogDao.deleteOlderThan(thirtyDaysAgo)

                Timber.d("Database cleanup completed")
            }.onFailure { Timber.e(it, "Database cleanup failed") }
        }

        /**
         * Clears all caches without touching user data (saved games, price alerts, wishlist,
         * price history). Removes cached game/deal metadata, search history and the Coil image
         * cache (memory + disk). O `alert_log` fica: ele evita repetir avisos já enviados no ciclo.
         */
        @OptIn(ExperimentalCoilApi::class)
        suspend fun clearCache() = withContext(Dispatchers.IO) {
            runCatching {
                gameDao.deleteAll()
                dealDao.deleteAll()
                searchHistoryDao.clear()

                val loader = SingletonImageLoader.get(context)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()

                Timber.d("Cache cleared")
            }.onFailure { Timber.e(it, "clearCache failed") }
        }

        /** Total size in bytes of the Room database files (main + WAL + SHM). */
        fun getDatabaseSizeBytes(): Long {
            val dbPath: File = context.getDatabasePath(DealHunterDatabase.DB_NAME)
            if (!dbPath.exists()) return 0L
            val dir = dbPath.parentFile ?: return dbPath.length()
            return dir
                .listFiles()
                ?.filter { it.name.startsWith(DealHunterDatabase.DB_NAME) }
                ?.sumOf { it.length() }
                ?: dbPath.length()
        }

        /** Size in bytes of the Coil image disk cache. */
        @OptIn(ExperimentalCoilApi::class)
        fun getImageCacheSizeBytes(): Long = runCatching {
            SingletonImageLoader.get(context).diskCache?.size ?: 0L
        }.getOrDefault(0L)
    }
