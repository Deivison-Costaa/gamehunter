package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.rawg.RawgGameDto
import com.dealhunter.app.core.network.dto.rawg.RawgMovieDto
import com.dealhunter.app.core.network.dto.rawg.RawgPagedResponseDto
import com.dealhunter.app.core.network.dto.rawg.RawgScreenshotDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface RawgApiService {

    @GET("games")
    suspend fun searchGames(
        @Query("search") search: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
        @Query("key") key: String,
    ): RawgPagedResponseDto<RawgGameDto>

    @GET("games/{id}")
    suspend fun getGame(
        @Path("id") id: Int,
        @Query("key") key: String,
    ): RawgGameDto

    @GET("games/{id}/screenshots")
    suspend fun getScreenshots(
        @Path("id") id: Int,
        @Query("key") key: String,
    ): RawgPagedResponseDto<RawgScreenshotDto>

    @GET("games/{id}/movies")
    suspend fun getMovies(
        @Path("id") id: Int,
        @Query("key") key: String,
    ): RawgPagedResponseDto<RawgMovieDto>
}
