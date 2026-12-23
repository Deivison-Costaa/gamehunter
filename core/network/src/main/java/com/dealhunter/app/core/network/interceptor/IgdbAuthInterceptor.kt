package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.ApiCredentials
import com.dealhunter.app.core.network.ApiKeyProvider
import com.dealhunter.app.core.network.CredentialOverride
import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adiciona Client-ID + Authorization Bearer em chamadas IGDB/Twitch Helix.
 * Lê credenciais do snapshot em memória do [ApiKeyProvider] — sem suspender,
 * sem bloquear thread. Renovação em 401 é tratada pelo [IgdbTokenAuthenticator].
 */
@Singleton
class IgdbAuthInterceptor
    @Inject
    constructor(
        private val apiKeyProvider: ApiKeyProvider,
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            // Teste de credenciais candidatas: usa os valores da requisição, sem tocar nas salvas.
            val original = chain.request()
            val clientId = original.header(CredentialOverride.CLIENT_ID) ?: apiKeyProvider.getIgdbClientIdSync()
            val token = original.header(CredentialOverride.TOKEN) ?: apiKeyProvider.getIgdbTokenSync()

            if (clientId == null || token == null) {
                Timber.w("IgdbAuthInterceptor: missing credentials, skipping auth headers")
                return chain.proceed(chain.request())
            }

            // Valor com espaço, quebra de linha ou caractere fora do ASCII faria o OkHttp lançar
            // IllegalArgumentException e derrubar o app. IOException vira falha de rede comum.
            if (!ApiCredentials.isHeaderSafe(clientId) || !ApiCredentials.isHeaderSafe(token)) {
                throw IOException("Credenciais IGDB com caracteres inválidos: revise o Client ID e o token em Configurações")
            }

            val request =
                original
                    .newBuilder()
                    .removeHeader(CredentialOverride.CLIENT_ID)
                    .removeHeader(CredentialOverride.TOKEN)
                    .header("Client-ID", clientId)
                    .header("Authorization", "Bearer $token")
                    .build()

            return chain.proceed(request)
        }
    }
