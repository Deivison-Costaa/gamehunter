package com.dealhunter.app.core.network.interceptor

import com.dealhunter.app.core.network.MatureContentPolicy
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Envia os cookies de bypass do age gate da Steam (`birthtime`, `wants_mature_content`) só enquanto
 * a preferência "Permitir conteúdo adulto" estiver ligada. Sem eles, jogos com conteúdo adulto
 * (ex.: The Witcher 3) redirecionam para a página de verificação de idade e os trailers não são
 * encontrados no HTML. O cookie declara uma data de nascimento fixa (maior de idade) em nome do usuário.
 */
class SteamAgeGateInterceptor
    @Inject
    constructor(
        private val policy: MatureContentPolicy,
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            if (!policy.isAllowed()) return chain.proceed(request)
            return chain.proceed(request.newBuilder().addHeader("Cookie", AGE_GATE_COOKIE).build())
        }

        private companion object {
            const val AGE_GATE_COOKIE = "birthtime=628502401; wants_mature_content=1"
        }
    }
