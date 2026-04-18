package com.dealhunter.app.core.domain.model

data class KeyshopPrice(
    val currentPrice: Double,
    val historicalLow: Double?,
    val currency: String,
    val gameUrl: String,
)
