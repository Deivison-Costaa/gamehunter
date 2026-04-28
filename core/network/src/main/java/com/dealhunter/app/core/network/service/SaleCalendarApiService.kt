package com.dealhunter.app.core.network.service

import com.dealhunter.app.core.network.dto.salecalendar.SaleCalendarDto
import retrofit2.http.GET

interface SaleCalendarApiService {
    @GET("Deivison-Costaa/gamehunter/master/docs/data/sale_calendar.json")
    suspend fun getCalendar(): SaleCalendarDto
}
