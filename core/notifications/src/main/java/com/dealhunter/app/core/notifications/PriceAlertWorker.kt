package com.dealhunter.app.core.notifications

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.AlertLogEntity
import com.dealhunter.app.core.domain.model.Price
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import com.dealhunter.app.core.domain.usecase.CheckPriceAlertsUseCase
import com.dealhunter.app.core.network.mapper.ItadMapper.toPriceList
import com.dealhunter.app.core.network.service.ItadApiService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber

private const val BATCH_SIZE = 200
private const val DEDUP_WINDOW_MS = 22 * 60 * 60 * 1000L

data class MatchingDeal(
    val gameId: String,
    val gameTitle: String,
    val price: Double,
    val storeName: String,
    val storeId: String,
    val discount: Int,
    val dealUrl: String,
    val alert: PriceAlert,
    val currency: String,
)

@HiltWorker
class PriceAlertWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val savedGameDao: SavedGameDao,
    private val priceAlertRepository: PriceAlertRepository,
    private val itadApiService: ItadApiService,
    private val alertLogDao: AlertLogDao,
    private val checkPriceAlertsUseCase: CheckPriceAlertsUseCase,
    private val notifier: PriceAlertNotifier,
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_BYPASS_DEDUP = "bypass_dedup"
        private const val WORKER_NOTIFICATION_ID = 2001
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = buildWorkerNotification()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                WORKER_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(WORKER_NOTIFICATION_ID, notification)
        }
    }

    private fun buildWorkerNotification(): Notification =
        NotificationCompat.Builder(applicationContext, PriceAlertNotificationChannel.WORKER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("GameHunter")
            .setContentText("Verificando preços...")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()

    override suspend fun doWork(): Result = runCatching {
        runCatching { setForeground(getForegroundInfo()) }
            .onFailure { Timber.w(it, "Nao foi possivel promover worker para foreground") }
        val bypassDedup = inputData.getBoolean(KEY_BYPASS_DEDUP, false)
        val allGames = savedGameDao.getAllOnce()
        if (allGames.isEmpty()) return Result.success()

        val globalAlert = priceAlertRepository.getGlobalAlert().first()
        val perGameAlerts = priceAlertRepository.getAllGameAlertsOnce()
            .associateBy { it.gameId }

        val effectiveAlerts = allGames.mapNotNull { game ->
            val alert = perGameAlerts[game.gameId] ?: globalAlert ?: return@mapNotNull null
            if (!alert.isEnabled) return@mapNotNull null
            game.gameId to alert
        }.toMap()

        if (effectiveAlerts.isEmpty()) return Result.success()

        val recentlyNotified = if (bypassDedup) emptySet() else {
            alertLogDao.getRecent(System.currentTimeMillis() - DEDUP_WINDOW_MS)
                .map { it.gameId }
                .toSet()
        }

        val allMatches = mutableListOf<MatchingDeal>()

        val byStoreFilter = effectiveAlerts.entries
            .groupBy { (_, alert) -> alert.storeIds.sorted() }

        for ((storeIds, entries) in byStoreFilter) {
            val shopsParam = storeIds.takeIf { it.isNotEmpty() }?.joinToString(",")
            val gameIds = entries.map { (gameId, _) -> gameId }

            gameIds.chunked(BATCH_SIZE).forEach { batch ->
                runCatching {
                    val prices = itadApiService.getPrices(
                        country = "BR",
                        deals = true,
                        shops = shopsParam,
                        ids = batch,
                    )

                    for (priceDto in prices) {
                        val alert = effectiveAlerts[priceDto.id] ?: continue
                        val freshPrices = priceDto.toPriceList()
                            .filter { p ->
                                !p.storeName.contains("Epic", ignoreCase = true) &&
                                    (p.drm.isEmpty() || p.drm.contains("Steam", ignoreCase = true))
                            }

                        if (freshPrices.isNotEmpty()) {
                            savedGameDao.updatePrices(priceDto.id, serializePrices(freshPrices), System.currentTimeMillis())
                        }

                        if (priceDto.id in recentlyNotified) continue

                        val matching = checkPriceAlertsUseCase(freshPrices, alert)
                        if (matching.isEmpty()) continue

                        val bestDeal = matching.minByOrNull { it.current } ?: continue
                        val game = allGames.find { it.gameId == priceDto.id } ?: continue

                        allMatches += MatchingDeal(
                            gameId = priceDto.id,
                            gameTitle = game.title,
                            price = bestDeal.current,
                            storeName = bestDeal.storeName,
                            storeId = bestDeal.storeId,
                            discount = bestDeal.cut,
                            dealUrl = bestDeal.url,
                            alert = alert,
                            currency = bestDeal.currency,
                        )
                    }
                }.onFailure { Timber.e(it, "Erro ao verificar preços para batch $batch") }
            }
        }

        if (allMatches.isNotEmpty()) {
            notifier.notifyDeals(allMatches)

            if (!bypassDedup) {
                allMatches.forEach { match ->
                    alertLogDao.insert(
                        AlertLogEntity(
                            gameId = match.gameId,
                            gameName = match.gameTitle,
                            currentPrice = match.price,
                            storeName = match.storeName,
                            storeId = match.storeId,
                            alertType = match.alert.alertType.name,
                            threshold = match.alert.threshold,
                            discount = match.discount,
                            dealUrl = match.dealUrl,
                        )
                    )
                }
            }
        }

        Result.success()
    }.getOrElse { e ->
        Timber.e(e, "PriceAlertWorker falhou")
        Result.retry()
    }

    private fun serializePrices(prices: List<Price>): String =
        Json.encodeToString(prices.map { p ->
            mapOf(
                "current" to p.current.toString(),
                "regular" to p.regular.toString(),
                "cut" to p.cut.toString(),
                "storeName" to p.storeName,
                "storeId" to p.storeId,
                "url" to p.url,
                "drm" to p.drm,
                "currency" to p.currency,
            )
        })
}
