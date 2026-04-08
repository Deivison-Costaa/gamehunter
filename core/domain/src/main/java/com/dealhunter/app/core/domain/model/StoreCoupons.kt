package com.dealhunter.app.core.domain.model

data class StoreCoupons(
    val store: Store,
    val coupons: List<Coupon>,
)

data class Coupon(
    val code: String,
    val gameTitle: String,
    val gameId: String,
    val discountPct: Int,
    val priceAmount: Double,
    val currency: String,
    val dealUrl: String,
    val gamesCount: Int = 1,
)
