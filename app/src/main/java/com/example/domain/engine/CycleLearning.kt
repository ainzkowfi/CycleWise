package com.example.domain.engine

import com.example.domain.model.SimpleDate
import kotlin.math.roundToInt

/**
 * Turns logged period starts into a personal cycle average, so predictions
 * follow the user's real rhythm instead of a fixed assumption.
 *
 * Pure Kotlin and deterministic: the same history always learns the same
 * numbers, which keeps it unit-testable without Android.
 */
object CycleLearning {

    /** How many past starts are kept. */
    const val MAX_HISTORY = 12

    /** How many recent cycles feed the learned average. */
    const val WINDOW = 6

    // Intervals outside this range are almost certainly data-entry slips
    // (same-day taps, a typo years back), so they are ignored.
    private const val MIN_PLAUSIBLE_INTERVAL = 15
    private const val MAX_PLAUSIBLE_INTERVAL = 60

    /**
     * History after a new period start is saved: the previous anchor becomes
     * history, duplicates collapse and only [MAX_HISTORY] entries are kept.
     */
    fun withNewStart(
        historyNewestFirst: List<String>,
        previousStartIso: String?
    ): List<String> {
        if (previousStartIso.isNullOrBlank()) return historyNewestFirst.take(MAX_HISTORY)
        return (listOf(previousStartIso) + historyNewestFirst)
            .distinct()
            .take(MAX_HISTORY)
    }

    /**
     * Observed cycle lengths in days, newest first, from the current anchor
     * plus past starts. Implausible intervals are skipped.
     */
    fun intervals(anchorIso: String, historyNewestFirst: List<String>): List<Int> {
        val anchor = SimpleDate.parseIso(anchorIso) ?: return emptyList()
        val dates = listOf(anchor) + historyNewestFirst.mapNotNull(SimpleDate::parseIso)
        return dates.zipWithNext { newer, older ->
            older.daysUntil(newer)
        }.filter { it in MIN_PLAUSIBLE_INTERVAL..MAX_PLAUSIBLE_INTERVAL }
    }

    /** Average of the most recent [WINDOW] intervals, rounded, or null with none. */
    fun average(intervals: List<Int>): Int? {
        val window = intervals.take(WINDOW)
        if (window.isEmpty()) return null
        return window.average().roundToInt()
    }

    /** Spread (max - min) of the most recent [WINDOW] intervals, or null with fewer than two. */
    fun variability(intervals: List<Int>): Int? {
        val window = intervals.take(WINDOW)
        if (window.size < 2) return null
        return window.max() - window.min()
    }
}
