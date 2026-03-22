package com.dealhunter.app.core.data.repository.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.dealhunter.app.core.domain.model.Game
import com.dealhunter.app.core.network.service.ItadApiService
import timber.log.Timber

class GameSearchPagingSource(
    private val itadApiService: ItadApiService,
    private val query: String,
) : PagingSource<Int, Game>() {

    override fun getRefreshKey(state: PagingState<Int, Game>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Game> {
        return try {
            val results = itadApiService.searchGames(
                title = query,
                results = params.loadSize,
            )

            val games = results.map { dto ->
                Game(
                    id = dto.id,
                    title = dto.title,
                    coverUrl = dto.assets?.banner600
                        ?: dto.assets?.banner400
                        ?: dto.assets?.banner300
                        ?: dto.assets?.banner145
                        ?: dto.assets?.boxart,
                )
            }

            LoadResult.Page(
                data = games,
                prevKey = null,
                nextKey = null, // ITAD search is not paged
            )
        } catch (e: Exception) {
            Timber.e(e, "GameSearchPagingSource error for query=$query")
            LoadResult.Error(e)
        }
    }
}
