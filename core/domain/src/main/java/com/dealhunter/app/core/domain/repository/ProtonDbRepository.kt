package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.ProtonDbReport

interface ProtonDbRepository {
    /**
     * Returns ProtonDB Steam Deck compatibility for [steamAppId] or `null`
     * when ProtonDB has no usable data, the network call fails, the response
     * cannot be mapped to a known tier, or any other error occurs. Callers
     * should hide the ProtonDB UI for `null` rather than surface an error.
     */
    suspend fun getReport(steamAppId: Int): ProtonDbReport?
}
