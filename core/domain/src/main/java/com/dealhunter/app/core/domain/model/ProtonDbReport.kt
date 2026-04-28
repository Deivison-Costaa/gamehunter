package com.dealhunter.app.core.domain.model

/**
 * ProtonDB Steam Deck compatibility tier for a single Steam appId.
 *
 * Tiers correspond to the ones returned by the public ProtonDB summaries
 * endpoint. `PENDING` means ProtonDB knows about the appId but does not yet
 * have enough community reports for a confident verdict — UI should still
 * surface it (as a neutral state) instead of hiding, since silence would be
 * indistinguishable from "API down".
 */
enum class ProtonTier {
    PLATINUM,
    GOLD,
    SILVER,
    BRONZE,
    BORKED,
    PENDING,
    ;

    companion object {
        fun fromApi(value: String?): ProtonTier? = when (value?.lowercase()) {
            "platinum" -> PLATINUM
            "gold" -> GOLD
            "silver" -> SILVER
            "bronze" -> BRONZE
            "borked" -> BORKED
            "pending" -> PENDING
            else -> null
        }
    }
}

data class ProtonDbReport(
    val tier: ProtonTier,
    val total: Int,
    val confidence: String?,
)
