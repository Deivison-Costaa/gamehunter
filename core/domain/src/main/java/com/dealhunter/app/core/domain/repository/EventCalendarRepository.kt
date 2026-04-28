package com.dealhunter.app.core.domain.repository

import com.dealhunter.app.core.domain.model.SaleEvent

interface EventCalendarRepository {
    suspend fun loadEvents(): List<SaleEvent>
}
