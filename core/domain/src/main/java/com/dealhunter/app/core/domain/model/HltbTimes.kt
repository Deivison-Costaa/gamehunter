package com.dealhunter.app.core.domain.model

/**
 * HowLongToBeat playtime estimates for a single game match.
 *
 * Hours are floating-point (HLTB serves seconds; we divide by 3600). A value of
 * `null` means HLTB has no community report for that completion category — the
 * UI should hide the corresponding stat instead of showing "0h".
 *
 * `confidence` is the normalized similarity (0.0..1.0) between the query that
 * produced this match and `matchedName`. The repository rejects matches below
 * a threshold, so values surfaced to the UI are always above it; the field is
 * exposed so the UI can surface "via HLTB: {matchedName}" for user verification.
 */
data class HltbTimes(
    val matchedName: String,
    val releaseYear: Int?,
    val mainHours: Double?,
    val mainPlusHours: Double?,
    val completionistHours: Double?,
    val confidence: Float,
)
