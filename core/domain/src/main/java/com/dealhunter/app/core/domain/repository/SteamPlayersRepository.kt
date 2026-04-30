package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.SteamPlayerStats

interface SteamPlayersRepository {
    suspend fun getStats(steamAppId: Int): SteamPlayerStats?
}
