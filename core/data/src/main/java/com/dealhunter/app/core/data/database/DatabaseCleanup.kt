package com.dealhunter.app.core.data.database

import android.content.Context
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.domain.util.suspendRunCatching
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.days

@Singleton
class DatabaseCleanup
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val gameDao: GameDao,
        private val alertLogDao: AlertLogDao,
    ) {
        suspend fun pruneOldData() = withContext(Dispatchers.IO) {
            suspendRunCatching {
                val sevenDaysAgo = System.currentTimeMillis() - 7.days.inWholeMilliseconds
                val thirtyDaysAgo = System.currentTimeMillis() - 30.days.inWholeMilliseconds

                gameDao.deleteCachedBefore(sevenDaysAgo)
                alertLogDao.deleteOlderThan(thirtyDaysAgo)

                Timber.d("Database cleanup completed")
            }.onFailure { Timber.e(it, "Database cleanup failed") }
        }

        /**
         * Clears all caches without touching user data (saved games, price alerts). Removes cached
         * game metadata and the Coil image cache (memory + disk). O `alert_log` fica: ele evita repetir avisos já enviados no ciclo.
         */
        @OptIn(ExperimentalCoilApi::class)
        suspend fun clearCache() = withContext(Dispatchers.IO) {
            suspendRunCatching {
                gameDao.deleteAll()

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
