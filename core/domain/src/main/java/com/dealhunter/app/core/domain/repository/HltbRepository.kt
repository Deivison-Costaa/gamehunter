package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.HltbTimes

sealed interface HltbLookupResult {
    data class Found(
        val times: HltbTimes,
    ) : HltbLookupResult

    data object NoMatch : HltbLookupResult

    data object Error : HltbLookupResult
}

interface HltbRepository {
    /** Compat: retorna os dados ou `null` (NoMatch e Error viram null). */
    suspend fun getTimes(query: String): HltbTimes?

    /** Versão detalhada que distingue dado encontrado, sem match e falha de rede. */
    suspend fun getTimesResult(query: String): HltbLookupResult
}
