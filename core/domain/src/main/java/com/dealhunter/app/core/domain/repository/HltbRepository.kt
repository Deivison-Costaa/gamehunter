package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.HltbTimes

interface HltbRepository {
    /**
     * Returns playtime estimates for [query] (typically a game title) or `null`
     * when HLTB has no usable data, the network call fails, the response cannot
     * be matched with sufficient confidence, or any other error occurs. Callers
     * should hide HLTB UI for `null` rather than surface an error.
     */
    suspend fun getTimes(query: String): HltbTimes?
}
