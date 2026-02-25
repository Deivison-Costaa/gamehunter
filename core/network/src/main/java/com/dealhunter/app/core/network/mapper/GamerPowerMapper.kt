package com.dealhunter.app.core.network.mapper

import com.dealhunter.app.core.domain.model.Deal
import com.dealhunter.app.core.network.dto.gamerpower.GamerPowerDto

object GamerPowerMapper {

    fun GamerPowerDto.toDomain(): Deal = Deal(
        id = "gamerpower-$id",
        gameId = "gamerpower-$id",
        title = title,
        coverUrl = image ?: thumbnail,
        salePrice = 0.0,
        normalPrice = parseWorth(worth),
        savings = 100,
        storeName = "GamerPower",
        storeId = "gamerpower",
        dealUrl = openGiveawayUrl ?: gamerpowerUrl ?: "",
        isFree = true,
    )

    private fun parseWorth(worth: String?): Double {
        if (worth == null) return 0.0
        return worth.replace("$", "").trim().toDoubleOrNull() ?: 0.0
    }
}
