package com.dealhunter.app.core.data.database

import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.DealDao
import com.dealhunter.app.core.data.database.dao.GameDao
import com.dealhunter.app.core.data.database.dao.PriceHistoryDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseCleanup @Inject constructor(
    private val gameDao: GameDao,
    private val dealDao: DealDao,
    private val priceHistoryDao: PriceHistoryDao,
    private val alertLogDao: AlertLogDao,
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
}
