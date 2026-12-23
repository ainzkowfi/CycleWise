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

    // Period bleeding durations outside 2..10 days are likely forgotten taps or typos.
    private const val MIN_PLAUSIBLE_PERIOD_DURATION = 2
    private const val MAX_PLAUSIBLE_PERIOD_DURATION = 10

    // Luteal phase length is biologically tight across cycles (typically 10..17 days).
    private const val MIN_PLAUSIBLE_LUTEAL = 10
    private const val MAX_PLAUSIBLE_LUTEAL = 17

    /**
     * Inclusive period duration in days (start..end), or null if outside plausible bounds.
     */
    fun periodDurationForRange(start: SimpleDate, end: SimpleDate): Int? {
        val days = start.daysUntil(end) + 1
        return days.takeIf { it in MIN_PLAUSIBLE_PERIOD_DURATION..MAX_PLAUSIBLE_PERIOD_DURATION }
    }

    /**
     * Updates stored period durations (newest first). When [replaceHead] is true,
     * the user adjusted the end date of the current cycle, so we replace the
     * latest entry instead of double-counting.
     */
    fun withPeriodDuration(
        historyNewestFirst: List<Int>,
        durationDays: Int,
        replaceHead: Boolean = false
    ): List<Int> {
        if (durationDays !in MIN_PLAUSIBLE_PERIOD_DURATION..MAX_PLAUSIBLE_PERIOD_DURATION) {
            return historyNewestFirst.take(MAX_HISTORY)
        }
        val base = if (replaceHead && historyNewestFirst.isNotEmpty()) {
            historyNewestFirst.drop(1)
        } else {
            historyNewestFirst
        }
        return (listOf(durationDays) + base).take(MAX_HISTORY)
    }

    /** Average of the most recent [WINDOW] plausible period durations, rounded, or null. */
    fun averagePeriodDuration(durations: List<Int>): Int? {
        val window = durations
            .filter { it in MIN_PLAUSIBLE_PERIOD_DURATION..MAX_PLAUSIBLE_PERIOD_DURATION }
            .take(WINDOW)
        if (window.isEmpty()) return null
        return window.average().roundToInt()
    }

    /** Adds a logged ovulation date, keeping unique dates newest first. */
    fun withNewOvulationDate(
        existingNewestFirst: List<String>,
        newDateIso: String
    ): List<String> {
        if (newDateIso.isBlank()) return existingNewestFirst.take(MAX_HISTORY)
        return (listOf(newDateIso) + existingNewestFirst)
            .distinct()
            .sortedDescending()
            .take(MAX_HISTORY)
    }

    /**
     * Observed luteal phase lengths in days, newest first. Pairs each recorded
     * ovulation date with the earliest subsequent period start and filters to
     * biologically plausible 10..17 day values.
     */
    fun lutealIntervals(
        anchorIso: String,
        pastPeriodStartsIso: List<String>,
        ovulationDatesIso: List<String>
    ): List<Int> {
        val startsAscending = (listOf(anchorIso) + pastPeriodStartsIso)
            .mapNotNull(SimpleDate::parseIso)
            .distinct()
            .sorted()
        if (startsAscending.isEmpty()) return emptyList()

        return ovulationDatesIso
            .mapNotNull(SimpleDate::parseIso)
            .distinct()
            .sortedDescending()
            .mapNotNull { ovulationDate ->
                val nextStart = startsAscending.firstOrNull { it > ovulationDate } ?: return@mapNotNull null
                val days = ovulationDate.daysUntil(nextStart)
                days.takeIf { it in MIN_PLAUSIBLE_LUTEAL..MAX_PLAUSIBLE_LUTEAL }
            }
    }

    /** Average of the most recent [WINDOW] plausible luteal intervals, rounded, or null. */
    fun averageLutealLength(intervals: List<Int>): Int? {
        val window = intervals
            .filter { it in MIN_PLAUSIBLE_LUTEAL..MAX_PLAUSIBLE_LUTEAL }
            .take(WINDOW)
        if (window.isEmpty()) return null
        return window.average().roundToInt()
    }
}
