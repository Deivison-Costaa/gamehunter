package com.dealhunter.app.core.network.mapper

object SteamChartsMapper {
    private const val HOURS_IN_24H = 24
    private const val HOURS_IN_30D = 24 * 30

    fun List<List<Double>>.toPeak24h(): Int? = peakOfLast(HOURS_IN_24H)

    fun List<List<Double>>.toPeak30d(): Int? = peakOfLast(HOURS_IN_30D)

    fun List<List<Double>>.toPeakAllTime(): Int? {
        if (isEmpty()) return null
        val max = mapNotNull { it.getOrNull(1) }.maxOrNull() ?: return null
        return max.toInt().takeIf { it > 0 }
    }

    private fun List<List<Double>>.peakOfLast(window: Int): Int? {
        if (isEmpty()) return null
        val tail = if (size > window) takeLast(window) else this
        val maxPlayers =
            tail
                .mapNotNull { it.getOrNull(1) }
                .maxOrNull()
                ?: return null
        return maxPlayers.toInt().takeIf { it > 0 }
    }
}
