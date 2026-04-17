package com.dealhunter.app.core.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class SteamPackage(
    val packageId: Int,
    val name: String,
    val headerImageUrl: String?,
    val primaryAppId: Int? = null,
    val itadGameId: String? = null,   // resolvido no repo para navegação direta
    val currentPrice: Double? = null, // menor preço atual no ITAD
    val lowestPrice: Double? = null,  // menor preço histórico no ITAD
    val discount: Int = 0,
    val flag: String? = null,
    val isFree: Boolean = false,
)
