package com.dealhunter.app.core.domain.model

sealed class SaveProgress {
    data object Started : SaveProgress()

    data class Step(
        val label: String,
        val progress: Float,
    ) : SaveProgress()

    data object Done : SaveProgress()

    data class Failed(
        val reason: String,
    ) : SaveProgress()
}
