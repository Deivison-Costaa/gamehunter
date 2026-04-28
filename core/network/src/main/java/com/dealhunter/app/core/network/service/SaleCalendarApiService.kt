package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.salecalendar.SaleCalendarDto
import retrofit2.http.GET

interface SaleCalendarApiService {
    // Hosted as a public gist so it stays reachable without auth even with a private repo.
    // Edit the gist via GitHub UI to push updates to all app users within 24h.
    @GET("Deivison-Costaa/80395fda22c8785311057c9d62a8c1d8/raw/sale_calendar.json")
    suspend fun getCalendar(): SaleCalendarDto
}
