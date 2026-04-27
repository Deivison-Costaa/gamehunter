package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.igdb.IgdbCoverDto
import com.dealhunter.app.core.network.dto.igdb.IgdbGameDto
import com.dealhunter.app.core.network.dto.igdb.IgdbVideoDto
import retrofit2.http.Body
import retrofit2.http.POST

interface IgdbApiService {
    /** Query using IGDB Apicalypse query language (plain text body) */
    @POST("games")
    suspend fun queryGames(
        @Body query: String,
    ): List<IgdbGameDto>

    @POST("screenshots")
    suspend fun queryScreenshots(
        @Body query: String,
    ): List<IgdbCoverDto>

    @POST("game_videos")
    suspend fun queryVideos(
        @Body query: String,
    ): List<IgdbVideoDto>
}
