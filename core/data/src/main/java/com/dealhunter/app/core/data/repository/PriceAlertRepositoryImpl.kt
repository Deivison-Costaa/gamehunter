package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.database.dao.AlertLogDao
import com.dealhunter.app.core.data.database.dao.PriceAlertDao
import com.dealhunter.app.core.data.database.entity.PriceAlertEntity
import com.dealhunter.app.core.data.datastore.PriceAlertPreferences
import com.dealhunter.app.core.domain.model.AlertType
import com.dealhunter.app.core.domain.model.PriceAlert
import com.dealhunter.app.core.domain.repository.PriceAlertRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PriceAlertRepositoryImpl
    @Inject
    constructor(
        private val priceAlertDao: PriceAlertDao,
        private val priceAlertPreferences: PriceAlertPreferences,
        private val alertLogDao: AlertLogDao,
    ) : PriceAlertRepository {
        override fun getAlertForGame(gameId: String): Flow<PriceAlert?> = priceAlertDao.getByGameId(gameId).map { it?.toDomain() }

        override fun getAllGameAlerts(): Flow<List<PriceAlert>> = priceAlertDao.getAll().map { entities -> entities.map { it.toDomain() } }

        override suspend fun getAllGameAlertsOnce(): List<PriceAlert> = priceAlertDao.getAllOnce().map { it.toDomain() }

        override suspend fun saveGameAlert(alert: PriceAlert) = priceAlertDao.upsert(alert.toEntity())

        override suspend fun deleteGameAlert(gameId: String) = priceAlertDao.deleteByGameId(gameId)

        override fun getGlobalAlert(): Flow<PriceAlert?> = priceAlertPreferences.getGlobalAlert()

        override suspend fun saveGlobalAlert(alert: PriceAlert) {
            priceAlertPreferences.saveGlobalAlert(alert)
        }

        override suspend fun clearGlobalAlert() {
            priceAlertPreferences.clearGlobalAlert()
        }

        override suspend fun clearAlertLog() {
            alertLogDao.deleteAll()
        }

        override fun getEffectiveAlert(gameId: String): Flow<PriceAlert?> = combine(getAlertForGame(gameId), getGlobalAlert()) { perGame, global ->
            perGame ?: global
        }

        private fun PriceAlertEntity.toDomain(): PriceAlert = PriceAlert(
            gameId = gameId,
            alertType = runCatching { AlertType.valueOf(alertType) }.getOrDefault(AlertType.PERCENTAGE),
            threshold = threshold,
            storeIds = parseStoreIds(storeIds),
            isEnabled = isEnabled,
            createdAt = Instant.ofEpochMilli(createdAt),
        )

        private fun PriceAlert.toEntity(): PriceAlertEntity = PriceAlertEntity(
            gameId = gameId,
            alertType = alertType.name,
            threshold = threshold,
            storeIds = storeIds.joinToString(",", "[", "]"),
            isEnabled = isEnabled,
            createdAt = createdAt.toEpochMilli(),
        )

        private fun parseStoreIds(json: String): List<Int> = json
            .trim('[', ']')
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
    }
