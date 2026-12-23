package com.dealhunter.app.core.data.repository

import com.dealhunter.app.core.data.datastore.ApiKeyDataStore
import com.dealhunter.app.core.domain.model.KeyCheck
import com.dealhunter.app.core.domain.repository.ApiKeyRepository
import com.dealhunter.app.core.network.ApiCredentials
import com.dealhunter.app.core.network.service.GgDealsApiService
import com.dealhunter.app.core.network.service.ItadApiService
import com.dealhunter.app.core.network.service.TwitchHelixApiService
import com.dealhunter.app.core.network.service.TwitchOAuthApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiKeyRepositoryImpl
    @Inject
    constructor(
        private val apiKeyDataStore: ApiKeyDataStore,
        private val itadApiService: ItadApiService,
        private val ggDealsApiService: GgDealsApiService,
        private val twitchHelixApiService: TwitchHelixApiService,
        private val twitchOAuthApiService: TwitchOAuthApiService,
    ) : ApiKeyRepository {
        override fun isSecureStorageAvailable(): Flow<Boolean> = apiKeyDataStore.secureStorageAvailable

        override fun isItadConfigured(): Flow<Boolean> = apiKeyDataStore.getItadKey().map { !it.isNullOrBlank() }

        override suspend fun validateItadKey(key: String): KeyCheck {
            val candidate = ApiCredentials.sanitize(key)
            if (candidate.isBlank() || !ApiCredentials.isHeaderSafe(candidate)) return KeyCheck.INVALID
            // A chave candidata vai só nesta requisição (cabeçalho interno lido pelo interceptor):
            // a chave salva nunca é trocada, então cancelar o teste ou um crash no meio não a perde.
            return checkKey("ITAD") { itadApiService.searchGames("a", results = 1, keyOverride = candidate) }
        }

        override suspend fun saveItadKey(key: String) = apiKeyDataStore.saveItadKey(ApiCredentials.sanitize(key))

        override suspend fun clearItadKey() = apiKeyDataStore.clearItadKey()

        override suspend fun saveRawgKey(key: String) = apiKeyDataStore.saveRawgKey(ApiCredentials.sanitize(key))

        override suspend fun saveIgdbCredentials(
            clientId: String,
            token: String,
            clientSecret: String?,
        ) {
            // O interceptor agora lê snapshot em memória do ApiKeyDataStore, então
            // saveIgdbCredentials já basta — não precisa propagar manualmente ao interceptor.
            val cleanClientId = ApiCredentials.sanitize(clientId)
            val cleanToken = ApiCredentials.sanitize(token)
            val cleanSecret = clientSecret?.let(ApiCredentials::sanitize)?.takeIf { it.isNotBlank() }
            require(
                ApiCredentials.isHeaderSafe(cleanClientId) &&
                    ApiCredentials.isHeaderSafe(cleanToken) &&
                    (cleanSecret == null || ApiCredentials.isHeaderSafe(cleanSecret)),
            ) {
                "Credenciais IGDB com caracteres inválidos"
            }
            apiKeyDataStore.saveIgdbCredentials(cleanClientId, cleanToken, cleanSecret)
        }

        override suspend fun generateIgdbToken(
            clientId: String,
            clientSecret: String,
        ): String? {
            val id = ApiCredentials.sanitize(clientId)
            val secret = ApiCredentials.sanitize(clientSecret)
            if (id.isBlank() || secret.isBlank()) return null
            return try {
                twitchOAuthApiService.fetchToken(id, secret).accessToken.takeIf { it.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "ApiKeyRepository: Twitch recusou gerar o token")
                null
            }
        }

        override fun getIgdbClientId(): Flow<String?> = apiKeyDataStore.getIgdbClientId()

        override fun getIgdbToken(): Flow<String?> = apiKeyDataStore.getIgdbToken()

        override suspend fun validateIgdbCredentials(
            clientId: String,
            token: String,
        ): KeyCheck {
            val cleanClientId = ApiCredentials.sanitize(clientId)
            val cleanToken = ApiCredentials.sanitize(token)
            if (!ApiCredentials.isHeaderSafe(cleanClientId) || !ApiCredentials.isHeaderSafe(cleanToken)) return KeyCheck.INVALID
            // Valida contra o Helix (mesma autenticação da IGDB) com as credenciais só na requisição.
            return checkKey("IGDB") {
                twitchHelixApiService.getGames("Hades", clientIdOverride = cleanClientId, tokenOverride = cleanToken)
            }
        }

        override fun getItadKey(): Flow<String?> = apiKeyDataStore.getItadKey()

        override fun getRawgKey(): Flow<String?> = apiKeyDataStore.getRawgKey()

        override fun getGgDealsKey(): Flow<String?> = apiKeyDataStore.getGgDealsKey()

        override suspend fun saveGgDealsKey(key: String) = apiKeyDataStore.saveGgDealsKey(ApiCredentials.sanitize(key))

        override suspend fun clearGgDealsKey() = apiKeyDataStore.clearGgDealsKey()

        override suspend fun validateGgDealsKey(key: String): KeyCheck {
            val candidate = ApiCredentials.sanitize(key)
            if (candidate.isBlank() || !ApiCredentials.isHeaderSafe(candidate)) return KeyCheck.INVALID
            // CS2 (730) é um jogo conhecido: se a resposta vier com sucesso, a chave é válida.
            return checkKey("GG.deals") {
                if (ggDealsApiService.getPricesBySteamAppId(ids = "730", region = "br", keyOverride = candidate).success) {
                    Unit
                } else {
                    throw InvalidKeyException()
                }
            }
        }

        /** Resposta do serviço que indica credencial recusada mesmo com HTTP 200. */
        private class InvalidKeyException : Exception()

        /**
         * 401/403 (ou resposta de chave inválida) significa credencial recusada; qualquer outra falha
         * (rede, tempo esgotado, 429, 5xx) significa que não deu para validar, e não que a chave é ruim.
         */
        private suspend fun checkKey(
            nome: String,
            block: suspend () -> Unit,
        ): KeyCheck = try {
            block()
            KeyCheck.VALID
        } catch (e: CancellationException) {
            throw e
        } catch (ignored: InvalidKeyException) {
            KeyCheck.INVALID
        } catch (e: HttpException) {
            Timber.w(e, "Validação da chave %s: HTTP %d", nome, e.code())
            if (e.code() == 401 || e.code() == 403) KeyCheck.INVALID else KeyCheck.UNAVAILABLE
        } catch (e: Exception) {
            Timber.w(e, "Validação da chave %s não concluída", nome)
            KeyCheck.UNAVAILABLE
        }
    }
