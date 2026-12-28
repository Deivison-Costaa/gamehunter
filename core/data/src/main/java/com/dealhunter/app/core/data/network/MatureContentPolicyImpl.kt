package com.dealhunter.app.core.data.network

import com.dealhunter.app.core.data.datastore.UserPreferencesDataStore
import com.dealhunter.app.core.network.MatureContentPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Espelha em memória a preferência "Permitir conteúdo adulto" para o interceptor da Steam, que roda
 * em thread de rede e não pode suspender. Começa em `true` (comportamento anterior) até a primeira leitura.
 */
@Singleton
class MatureContentPolicyImpl
    @Inject
    constructor(
        userPreferences: UserPreferencesDataStore,
    ) : MatureContentPolicy {
        @Volatile private var allowed: Boolean = true

        init {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                userPreferences
                    .getAllowMatureContent()
                    .catch { Timber.e(it, "MatureContentPolicy: falha ao ler a preferência") }
                    .collect { allowed = it }
            }
        }

        override fun isAllowed(): Boolean = allowed
    }
