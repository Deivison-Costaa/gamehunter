package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Deal(
    val id: String,
    val gameId: String,
    val title: String,
    val coverUrl: String?,
    val salePrice: Double,
    val normalPrice: Double,
    val savings: Int,
    val storeName: String,
    val storeId: String,
    val dealUrl: String,
    val isAllTimeLow: Boolean = false,
    val isFree: Boolean = false,
    val isHotDeal: Boolean = false,
    val lastChange: Long = 0,
    val currency: String = "BRL",
    val rank: Int = 0,
    val voucher: String? = null,
)
