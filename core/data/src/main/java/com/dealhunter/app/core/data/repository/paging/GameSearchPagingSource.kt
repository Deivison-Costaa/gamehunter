package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.domain.util.suspendRunCatching
import com.dealhunter.app.core.network.dto.itad.ItadGameDto
import com.dealhunter.app.core.network.service.ItadApiService
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import timber.log.Timber

class GameSearchPagingSource(
    private val itadApiService: ItadApiService,
    private val query: String,
) : PagingSource<Int, Game>() {
    override fun getRefreshKey(state: PagingState<Int, Game>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Game> = try {
        coroutineScope {
            // Busca e lookup rodam em paralelo para não somar latência: a busca normal e a
            // consulta por título exato (games/lookup/v1) são duas chamadas independentes.
            // games/search/v1 omite jogos sem disponibilidade atual (deslistados como Jump Force);
            // o lookup faz match exato contra o catálogo inteiro e os encontra. Mescla no topo
            // quando o usuário digita o título completo (não cobre buscas parciais).
            val searchDeferred =
                async {
                    itadApiService
                        .searchGames(title = query, results = params.loadSize)
                        .map { it.toSearchGame() }
                }
            val exactDeferred =
                async {
                    suspendRunCatching { itadApiService.lookupGameByTitle(title = query) }
                        .getOrNull()
                        ?.takeIf { it.found }
                        ?.game
                        ?.toSearchGame()
                }

            LoadResult.Page(
                data = mergeExactLookup(searchDeferred.await(), exactDeferred.await()),
                prevKey = null,
                nextKey = null, // ITAD search is not paged
            )
        }
    } catch (e: Exception) {
        Timber.e(e, "GameSearchPagingSource error for query=$query")
        LoadResult.Error(e)
    }
}

internal fun ItadGameDto.toSearchGame(): Game = Game(
    id = id,
    title = title,
    coverUrl =
        assets?.banner600
            ?: assets?.banner400
            ?: assets?.banner300
            ?: assets?.banner145
            ?: assets?.boxart,
)

// Coloca o match exato do lookup no topo dos resultados, a menos que já esteja presente (por id).
internal fun mergeExactLookup(
    searchResults: List<Game>,
    exact: Game?,
): List<Game> = when {
    exact == null -> searchResults
    searchResults.any { it.id == exact.id } -> searchResults
    else -> listOf(exact) + searchResults
}
