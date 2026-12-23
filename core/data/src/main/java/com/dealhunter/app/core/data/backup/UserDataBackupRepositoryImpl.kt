package com.dealhunter.app.core.data.backup

import com.dealhunter.app.core.data.database.dao.PriceAlertDao
import com.dealhunter.app.core.data.database.dao.SavedGameDao
import com.dealhunter.app.core.data.database.entity.PriceAlertEntity
import com.dealhunter.app.core.data.database.entity.SavedGameEntity
import com.dealhunter.app.core.domain.repository.BackupImportResult
import com.dealhunter.app.core.domain.repository.UserDataBackupRepository
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserDataBackupRepositoryImpl
    @Inject
    constructor(
        private val savedGameDao: SavedGameDao,
        private val priceAlertDao: PriceAlertDao,
        private val clock: Clock,
    ) : UserDataBackupRepository {
        private val json = Json { ignoreUnknownKeys = true }
        private val tagsSerializer = ListSerializer(String.serializer())

        private fun decodeTags(raw: String): List<String> {
            val parsed = runCatching { json.decodeFromString(tagsSerializer, raw) }
            return parsed.getOrDefault(emptyList())
        }

        override suspend fun exportJson(): String {
            val games =
                savedGameDao.getAllOnce().map {
                    BackupGame(
                        gameId = it.gameId,
                        title = it.title,
                        coverUrl = it.coverUrl,
                        developer = it.developer,
                        note = it.personalNote,
                        tags = decodeTags(it.tags),
                        savedAt = it.savedAt,
                        ignoreKeyshopFromBestPrice = it.ignoreKeyshopFromBestPrice,
                    )
                }
            val alerts =
                priceAlertDao.getAllOnce().map {
                    BackupAlert(
                        gameId = it.gameId,
                        type = it.alertType,
                        threshold = it.threshold,
                        storeIds = parseStoreIds(it.storeIds),
                        enabled = it.isEnabled,
                    )
                }
            return UserDataBackupCodec.encode(UserDataBackup(exportedAt = clock.millis(), games = games, alerts = alerts))
        }

        override suspend fun importJson(json: String): BackupImportResult {
            // decode() valida tudo antes de qualquer gravação: arquivo inválido não deixa nada pela metade.
            val backup = UserDataBackupCodec.decode(json)
            val existingGames = savedGameDao.getAllOnce().map { it.gameId }.toSet()
            val existingAlerts = priceAlertDao.getAllOnce().map { it.gameId }.toSet()

            var added = 0
            var skipped = 0
            for (g in backup.games.distinctBy { it.gameId }) {
                if (g.gameId in existingGames) {
                    skipped++
                    continue
                }
                savedGameDao.insert(g.toEntity())
                added++
            }
            var alertsAdded = 0
            for (a in backup.alerts.distinctBy { it.gameId }) {
                // Alerta só vale para jogo que está na lista (o que já estava ou o que acabou de entrar).
                val inList = a.gameId in existingGames || backup.games.any { it.gameId == a.gameId }
                if (!inList || a.gameId in existingAlerts) continue
                priceAlertDao.upsert(a.toEntity())
                alertsAdded++
            }
            return BackupImportResult(gamesAdded = added, gamesSkipped = skipped, alertsAdded = alertsAdded)
        }

        private fun BackupGame.toEntity() = SavedGameEntity(
            id = gameId,
            gameId = gameId,
            title = title,
            developer = developer,
            coverUrl = coverUrl,
            personalNote = note,
            // Sem preços: o refresh da Minha Lista busca tudo ao abrir (lista vazia conta como desatualizada).
            savedAt = if (savedAt > 0) savedAt else clock.millis(),
            tags = json.encodeToString(tagsSerializer, tags),
            ignoreKeyshopFromBestPrice = ignoreKeyshopFromBestPrice,
        )

        private fun BackupAlert.toEntity() = PriceAlertEntity(
            gameId = gameId,
            alertType = type,
            threshold = threshold,
            storeIds = storeIds.joinToString(",", "[", "]"),
            isEnabled = enabled,
            createdAt = clock.millis(),
        )

        private fun parseStoreIds(raw: String): List<Int> = raw
            .trim()
            .removePrefix("[")
            .removeSuffix("]")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
    }
