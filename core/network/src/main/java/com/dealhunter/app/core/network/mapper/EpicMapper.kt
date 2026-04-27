package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.network.dto.epic.EpicFreeGameDto
import java.util.UUID

object EpicMapper {
    private const val EPIC_STORE_URL = "https://store.epicgames.com/en-US/p/"

    fun EpicFreeGameDto.toDomain(): Deal {
        val thumbnailUrl =
            keyImages
                .firstOrNull { it.type == "Thumbnail" || it.type == "DieselStoreFrontWide" }
                ?.url
        val offers = promotions?.promotionalOffers?.flatMap { it.promotionalOffers } ?: emptyList()
        val endDate = offers.firstOrNull()?.endDate

        return Deal(
            id = "epic-${UUID.nameUUIDFromBytes(title.toByteArray())}",
            gameId = "epic-${title.lowercase().replace(" ", "-")}",
            title = title,
            coverUrl = thumbnailUrl,
            salePrice = 0.0,
            normalPrice = (price?.totalPrice?.originalPrice?.toDouble() ?: 0.0) / 100.0,
            savings = 100,
            storeName = "Epic Games",
            storeId = "epic",
            dealUrl = "$EPIC_STORE_URL${urlSlug ?: title.lowercase().replace(" ", "-")}",
            isFree = true,
        )
    }

    fun EpicFreeGameDto.isCurrentlyFree(): Boolean {
        val offers = promotions?.promotionalOffers?.flatMap { it.promotionalOffers } ?: emptyList()
        return offers.any { it.discountSetting?.discountPercentage == 0 }
    }
}
