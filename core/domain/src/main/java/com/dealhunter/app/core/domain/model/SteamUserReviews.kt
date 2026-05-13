package com.dealhunter.app.core.domain.model

data class SteamUserReviews(
    val globalReviewScore: Int,
    val globalPositivePercent: Int,
    val globalTotal: Int,
    val ptBrReviewScore: Int?,
    val ptBrPositivePercent: Int?,
    val ptBrTotal: Int?,
)
