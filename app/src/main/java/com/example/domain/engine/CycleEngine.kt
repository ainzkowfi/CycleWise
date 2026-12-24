package com.example.domain.engine

import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.domain.model.CervicalFluidType
import com.example.domain.model.ClinicalHormoneValues
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.DailyInsight
import com.example.domain.model.HormoneDataPoint
import com.example.domain.model.HormoneLevels
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate
import com.example.domain.model.SubPhaseId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Deterministic, 100% offline-first cycle prediction & hormone interpolation engine.
 * Never hardcodes 28-day assumptions; scales dynamically using:
 *   predictedOvulationDay = predictedCycleLength - averageLutealLength
 * and respects user-calibrated period duration, personal goals, hormonal BC status, and BBT/fluid signals.
 */
object CycleEngine {

    const val MIN_CYCLE_LENGTH = 21
    const val MAX_CYCLE_LENGTH = 45
    const val MIN_PERIOD_DURATION = 2
    const val MAX_PERIOD_DURATION = 8
    const val MIN_LUTEAL_LENGTH = 10
    const val MAX_LUTEAL_LENGTH = 17
    const val DEFAULT_BBT_BASELINE_C = 36.3

    data class CyclePhaseBoundaries(
        val cycleLength: Int,
        val periodDuration: Int,
        val lutealLength: Int,
        val predictedOvulationDay: Int,
        val menstrualRange: IntRange,
        val follicularRange: IntRange,
        val ovulatoryRange: IntRange,
        val lutealRange: IntRange
    )

    fun computeBoundaries(
        averageCycleLength: Int,
        averageLutealLength: Int = 14,
        typicalPeriodDuration: Int = 5
    ): CyclePhaseBoundaries {
        val safeCycleLength = averageCycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        val maxAllowedLuteal = (safeCycleLength - 9).coerceAtLeast(MIN_LUTEAL_LENGTH)
        val safeLutealLength = averageLutealLength.coerceIn(MIN_LUTEAL_LENGTH, min(MAX_LUTEAL_LENGTH, maxAllowedLuteal))

        val predictedOvulationDay = (safeCycleLength - safeLutealLength).coerceAtLeast(8)
        val menstrualEnd = typicalPeriodDuration
            .coerceIn(MIN_PERIOD_DURATION, MAX_PERIOD_DURATION)
            .coerceAtMost((predictedOvulationDay - 3).coerceAtLeast(MIN_PERIOD_DURATION))
        val ovulatoryStart = (predictedOvulationDay - 1).coerceAtLeast(menstrualEnd + 2)
        val ovulatoryEnd = (predictedOvulationDay + 1).coerceAtMost(safeCycleLength - 2)
        val follicularEnd = (ovulatoryStart - 1).coerceAtLeast(menstrualEnd + 1)
        val lutealStart = (ovulatoryEnd + 1).coerceAtMost(safeCycleLength)

        return CyclePhaseBoundaries(
            cycleLength = safeCycleLength,
            periodDuration = menstrualEnd,
            lutealLength = safeLutealLength,
            predictedOvulationDay = predictedOvulationDay,
            menstrualRange = 1..menstrualEnd,
            follicularRange = (menstrualEnd + 1)..follicularEnd,
            ovulatoryRange = ovulatoryStart..ovulatoryEnd,
            lutealRange = lutealStart..safeCycleLength
        )
    }

    fun calculateCycleDay(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        targetDate: SimpleDate
    ): Int {
        val safeCycleLength = averageCycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        val daysElapsed = lastPeriodStartDate.daysUntil(targetDate)
        return Math.floorMod(daysElapsed, safeCycleLength) + 1
    }

    /**
     * Real elapsed cycle day when [targetDate] is on or after [lastPeriodStartDate]
     * (can exceed [averageCycleLength] when a period hasn't been logged yet).
     * Historical dates prior to [lastPeriodStartDate] still wrap to 1..cycleLength.
     */
    fun calculateActualCycleDay(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        targetDate: SimpleDate
    ): Int {
        val daysElapsed = lastPeriodStartDate.daysUntil(targetDate)
        return if (daysElapsed >= 0) {
            daysElapsed + 1
        } else {
            calculateCycleDay(lastPeriodStartDate, averageCycleLength, targetDate)
        }
    }

    fun resolveSubPhase(
        cycleDay: Int,
        boundaries: CyclePhaseBoundaries
    ): SubPhaseId {
        return when (cycleDay) {
            in boundaries.menstrualRange -> {
                if (cycleDay <= 2) SubPhaseId.MENSTRUAL_EARLY else SubPhaseId.MENSTRUAL_LATE
            }
            in boundaries.follicularRange -> {
                val mid = boundaries.follicularRange.first +
                    (boundaries.follicularRange.last - boundaries.follicularRange.first) / 2
                if (cycleDay <= mid) SubPhaseId.FOLLICULAR_EARLY else SubPhaseId.FOLLICULAR_LATE
            }
            in boundaries.ovulatoryRange -> SubPhaseId.OVULATORY_PEAK
            else -> {
                val lutealSpan = (boundaries.lutealRange.last - boundaries.lutealRange.first + 1).coerceAtLeast(1)
                val earlyEnd = boundaries.lutealRange.first + (lutealSpan / 2) - 1
                if (cycleDay <= earlyEnd) SubPhaseId.LUTEAL_EARLY else SubPhaseId.LUTEAL_LATE_PMS
            }
        }
    }

    fun phaseRangeFor(phaseId: PhaseId, boundaries: CyclePhaseBoundaries): IntRange = when (phaseId) {
        PhaseId.MENSTRUAL -> boundaries.menstrualRange
        PhaseId.FOLLICULAR -> boundaries.follicularRange
        PhaseId.OVULATORY -> boundaries.ovulatoryRange
        PhaseId.LUTEAL -> boundaries.lutealRange
    }

    /**
     * Sympto-thermal 3-over-6 rule: the last three temperatures must sit above the
     * highest of the six preceding them (coverline + 0.05 C), which filters out a
     * single noisy reading from illness, alcohol, or poor sleep. With fewer than
     * nine readings it falls back to requiring three consecutive days above
     * baseline + 0.3 C.
     */
    fun isThermalShiftConfirmed(
        bbtHistoryCelsius: List<Double>,
        baselineCelsius: Double = DEFAULT_BBT_BASELINE_C
    ): Boolean {
        val recent = bbtHistoryCelsius.filter { it > 0.0 }.takeLast(9)
        if (recent.size < 3) return false
        val lastThree = recent.takeLast(3)
        val priorSix = recent.dropLast(3).takeLast(6)
        return if (priorSix.size == 6) {
            val coverline = priorSix.max() + 0.05
            lastThree.all { it >= coverline }
        } else {
            lastThree.all { it >= baselineCelsius + 0.3 }
        }
    }

    /**
     * Generates a daily insight for a specific calendar targetDate.
     */
    fun getDailyInsight(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        averageLutealLength: Int = 14,
        targetDate: SimpleDate,
        typicalPeriodDuration: Int = 5,
        primaryGoal: CycleGoal = CycleGoal.UNDERSTANDING_BODY,
        onHormonalBirthControl: Boolean = false,
        loggedBbtCelsius: Double? = null,
        bbtBaselineCelsius: Double = DEFAULT_BBT_BASELINE_C,
        loggedCervicalFluid: CervicalFluidType? = null,
        bbtHistoryCelsius: List<Double> = emptyList()
    ): DailyInsight {
        val boundaries = computeBoundaries(
            averageCycleLength = averageCycleLength,
            averageLutealLength = averageLutealLength,
            typicalPeriodDuration = typicalPeriodDuration
        )
        val daysElapsed = lastPeriodStartDate.daysUntil(targetDate)
        val isOverdue = daysElapsed >= boundaries.cycleLength
        val daysLate = (daysElapsed - boundaries.cycleLength).coerceAtLeast(0)
        val displayDay = if (isOverdue) {
            daysElapsed + 1
        } else {
            calculateCycleDay(lastPeriodStartDate, boundaries.cycleLength, targetDate)
        }
        return getInsightForCycleDay(
            cycleDay = if (isOverdue) boundaries.cycleLength else displayDay,
            boundaries = boundaries,
            targetDate = targetDate,
            primaryGoal = primaryGoal,
            onHormonalBirthControl = onHormonalBirthControl,
            loggedBbtCelsius = loggedBbtCelsius,
            bbtBaselineCelsius = bbtBaselineCelsius,
            loggedCervicalFluid = loggedCervicalFluid,
            bbtHistoryCelsius = bbtHistoryCelsius,
            isOverdue = isOverdue,
            actualCycleDay = displayDay,
            daysLate = daysLate
        )
    }

    /**
     * Generates a daily insight directly for a given cycleDay (1..cycleLength).
     */
    fun getInsightForCycleDay(
        cycleDay: Int,
        config: CycleConfiguration,
        targetDate: SimpleDate = config.lastPeriodStartDate.plusDays(cycleDay - 1),
        loggedBbtCelsius: Double? = null,
        bbtBaselineCelsius: Double = DEFAULT_BBT_BASELINE_C,
        loggedCervicalFluid: CervicalFluidType? = null,
        bbtHistoryCelsius: List<Double> = emptyList()
    ): DailyInsight {
        val boundaries = computeBoundaries(
            averageCycleLength = config.averageCycleLength,
            averageLutealLength = config.averageLutealLength,
            typicalPeriodDuration = config.typicalPeriodDuration
        )
        return getInsightForCycleDay(
            cycleDay = cycleDay.coerceIn(1, boundaries.cycleLength),
            boundaries = boundaries,
            targetDate = targetDate,
            primaryGoal = config.primaryGoal,
            onHormonalBirthControl = config.onHormonalBirthControl,
            loggedBbtCelsius = loggedBbtCelsius,
            bbtBaselineCelsius = bbtBaselineCelsius,
            loggedCervicalFluid = loggedCervicalFluid,
            bbtHistoryCelsius = bbtHistoryCelsius
        )
    }

    fun getInsightForCycleDay(
        cycleDay: Int,
        boundaries: CyclePhaseBoundaries,
        targetDate: SimpleDate,
        primaryGoal: CycleGoal = CycleGoal.UNDERSTANDING_BODY,
        onHormonalBirthControl: Boolean = false,
        loggedBbtCelsius: Double? = null,
        bbtBaselineCelsius: Double = DEFAULT_BBT_BASELINE_C,
        loggedCervicalFluid: CervicalFluidType? = null,
        bbtHistoryCelsius: List<Double> = emptyList(),
        isOverdue: Boolean = false,
        actualCycleDay: Int = cycleDay,
        daysLate: Int = 0
    ): DailyInsight {
        val clampedDay = cycleDay.coerceIn(1, boundaries.cycleLength)
        val displayCycleDay = if (isOverdue) actualCycleDay.coerceAtLeast(boundaries.cycleLength + 1) else clampedDay
        val subPhaseId = if (isOverdue) SubPhaseId.LUTEAL_LATE_PMS else resolveSubPhase(clampedDay, boundaries)
        val phaseId = subPhaseId.parentPhase
        val phase = PhysiologyKnowledgeBase.getPhase(phaseId)
        val phaseRange = phaseRangeFor(phaseId, boundaries)
        val (normalized, clinical) = interpolateHormones(
            cycleDay = clampedDay,
            cycleLength = boundaries.cycleLength,
            predictedOvulationDay = boundaries.predictedOvulationDay,
            onHormonalBirthControl = onHormonalBirthControl
        )

        val expectedReactions = when {
            onHormonalBirthControl && isOverdue -> listOf(
                "Waiting for a withdrawal bleed — no bleed logged yet",
                "Steady suppressed hormone baseline until your next cycle starts"
            )
            onHormonalBirthControl -> if (clampedDay in boundaries.menstrualRange) {
                listOf(
                    "Withdrawal bleed & mild prostaglandin cramping",
                    "Consistent baseline hormone levels (no endogenous spike)"
                )
            } else {
                listOf(
                    "Ovulation suppressed by steady exogenous hormone support",
                    "Flattened estradiol & progesterone curve across active days",
                    "Predictable day-to-day baseline without natural LH surge"
                )
            }
            isOverdue -> listOf(
                "Period-like cramps, pelvic heaviness, or backache without bleeding yet",
                "Bloating, breast tenderness, fatigue, or mood shifts from late-cycle progesterone",
                "Ovulation may have been delayed — log your period once bleeding starts"
            )
            else -> buildExpectedReactions(
                subPhaseId = subPhaseId,
                defaultSymptoms = phase.commonSymptoms.map { it.symptom },
                cycleDay = clampedDay,
                predictedOvulationDay = boundaries.predictedOvulationDay
            )
        }

        val daysUntilNextPeriod = if (isOverdue) {
            0
        } else {
            (boundaries.cycleLength - clampedDay + 1).coerceAtLeast(1)
        }
        val fertileStart = (boundaries.predictedOvulationDay - 5).coerceAtLeast(boundaries.menstrualRange.last + 1)
        val fertileEnd = boundaries.predictedOvulationDay
        val isFertileWindow = !onHormonalBirthControl && (
            (!isOverdue && clampedDay in fertileStart..fertileEnd) ||
                loggedCervicalFluid == CervicalFluidType.EGG_WHITE
            )

        val span = (phaseRange.last - phaseRange.first).coerceAtLeast(1)
        val phaseProgress = if (isOverdue) {
            1f
        } else {
            ((clampedDay - phaseRange.first).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        val (headline, warmSummary) = when {
            onHormonalBirthControl && isOverdue -> {
                "Waiting for your next bleed" to
                    "The app stays in your current cycle instead of starting a new one automatically — log the date once bleeding begins."
            }
            onHormonalBirthControl -> PhysiologyKnowledgeBase.hormonalBcSummary(clampedDay, boundaries.periodDuration)
            isOverdue -> {
                "No period logged yet — still in late luteal" to
                    "Period-like symptoms without bleeding can happen when ovulation is delayed or bleeding is close. If pregnancy is possible, a home test is the simplest check."
            }
            else -> PhysiologyKnowledgeBase.headlineFor(
                subPhaseId = subPhaseId,
                cycleDay = clampedDay,
                predictedOvulationDay = boundaries.predictedOvulationDay
            ) to PhysiologyKnowledgeBase.warmSummaryFor(
                subPhaseId = subPhaseId,
                cycleDay = clampedDay,
                predictedOvulationDay = boundaries.predictedOvulationDay
            )
        }

        val goalFocusNote = PhysiologyKnowledgeBase.goalFocusNoteFor(
            goal = primaryGoal,
            subPhaseId = subPhaseId,
            cycleDay = clampedDay,
            onHormonalBirthControl = onHormonalBirthControl,
            predictedOvulationDay = boundaries.predictedOvulationDay
        )

        val bbtConfirmed = !onHormonalBirthControl &&
            isThermalShiftConfirmed(
                bbtHistoryCelsius.ifEmpty { listOfNotNull(loggedBbtCelsius) },
                bbtBaselineCelsius
            )

        val subPhaseLabel = when {
            onHormonalBirthControl && isOverdue -> "Hormonal BC · Waiting for bleed"
            onHormonalBirthControl -> {
                if (clampedDay in boundaries.menstrualRange) "Hormonal BC · Withdrawal Bleed Window"
                else "Hormonal BC · Steady Active Days"
            }
            isOverdue && daysLate <= 0 -> "Late Cycle · Period expected"
            isOverdue -> "Late Cycle · $daysLate ${if (daysLate == 1) "day" else "days"} past average"
            else -> subPhaseId.label
        }

        return DailyInsight(
            targetDate = targetDate,
            cycleDay = displayCycleDay,
            cycleLength = boundaries.cycleLength,
            periodDuration = boundaries.periodDuration,
            lutealLength = boundaries.lutealLength,
            predictedOvulationDay = boundaries.predictedOvulationDay,
            phase = phase,
            subPhaseId = subPhaseId,
            subPhaseLabel = subPhaseLabel,
            phaseDayRange = phaseRange,
            headline = headline,
            warmSummary = warmSummary,
            primaryGoal = primaryGoal,
            goalFocusNote = goalFocusNote,
            expectedReactions = expectedReactions,
            hormoneLevels = normalized,
            clinicalValues = clinical,
            careRecommendation = phase.careAndLifestyle,
            daysUntilNextPeriod = daysUntilNextPeriod,
            isFertileWindow = isFertileWindow,
            onHormonalBirthControl = onHormonalBirthControl,
            loggedBbtCelsius = loggedBbtCelsius,
            bbtConfirmedOvulation = bbtConfirmed,
            loggedCervicalFluid = loggedCervicalFluid,
            phaseProgress = phaseProgress,
            isOverdue = isOverdue,
            daysLate = daysLate,
            modelCycleDay = clampedDay
        )
    }

    /**
     * Generates the full curve dataset across Day 1..cycleLength for smooth Bezier graphing.
     */
    fun generateFullCycleCurve(
        averageCycleLength: Int,
        averageLutealLength: Int = 14,
        typicalPeriodDuration: Int = 5,
        onHormonalBirthControl: Boolean = false
    ): List<HormoneDataPoint> {
        val boundaries = computeBoundaries(
            averageCycleLength = averageCycleLength,
            averageLutealLength = averageLutealLength,
            typicalPeriodDuration = typicalPeriodDuration
        )
        return (1..boundaries.cycleLength).map { day ->
            val subPhase = resolveSubPhase(day, boundaries)
            val (norm, clin) = interpolateHormones(
                cycleDay = day,
                cycleLength = boundaries.cycleLength,
                predictedOvulationDay = boundaries.predictedOvulationDay,
                onHormonalBirthControl = onHormonalBirthControl
            )
            HormoneDataPoint(
                cycleDay = day,
                phaseId = subPhase.parentPhase,
                subPhaseId = subPhase,
                normalized = norm,
                clinical = clin
            )
        }
    }

    /**
     * Maps any cycle length onto the canonical 28-day clinical hormone timeline:
     *   - [1 .. predictedOvulationDay] -> [1.0 .. 14.0] (follicular scaling)
     *   - [predictedOvulationDay .. cycleLength] -> [14.0 .. 28.0] (luteal scaling)
     * When on hormonal birth control, returns flattened suppressed endogenous curves.
     */
    fun interpolateHormones(
        cycleDay: Int,
        cycleLength: Int,
        predictedOvulationDay: Int,
        onHormonalBirthControl: Boolean = false
    ): Pair<HormoneLevels, ClinicalHormoneValues> {
        if (onHormonalBirthControl) {
            return HormoneLevels(
                estrogen = 0.10f,
                progesterone = 0.05f,
                lh = 0.09f,
                fsh = 0.18f
            ) to ClinicalHormoneValues(
                estradiolPgMl = 35,
                progesteroneNgMl = 1.0,
                lhIuL = 6,
                fshIuL = 3
            )
        }

        val day = cycleDay.coerceIn(1, cycleLength)
        val t: Double = if (day <= predictedOvulationDay) {
            val preSpan = (predictedOvulationDay - 1).coerceAtLeast(1).toDouble()
            1.0 + ((day - 1).toDouble() / preSpan) * 13.0
        } else {
            val postSpan = (cycleLength - predictedOvulationDay).coerceAtLeast(1).toDouble()
            14.0 + ((day - predictedOvulationDay).toDouble() / postSpan) * 14.0
        }

        val estradiolPgMl = cosineInterpolate(t, ESTRADIOL_ANCHORS)
        val progesteroneNgMl = cosineInterpolate(t, PROGESTERONE_ANCHORS)
        val lhIuL = cosineInterpolate(t, LH_ANCHORS)
        val fshIuL = cosineInterpolate(t, FSH_ANCHORS)

        val normalized = HormoneLevels(
            estrogen = (estradiolPgMl / 350.0).toFloat().coerceIn(0f, 1f),
            progesterone = (progesteroneNgMl / 22.0).toFloat().coerceIn(0f, 1f),
            lh = (lhIuL / 65.0).toFloat().coerceIn(0f, 1f),
            fsh = (fshIuL / 16.0).toFloat().coerceIn(0f, 1f)
        )

        val clinical = ClinicalHormoneValues(
            estradiolPgMl = estradiolPgMl.roundToInt(),
            progesteroneNgMl = (progesteroneNgMl * 10.0).roundToInt() / 10.0,
            lhIuL = lhIuL.roundToInt(),
            fshIuL = fshIuL.roundToInt()
        )

        return normalized to clinical
    }

    private fun cosineInterpolate(t: Double, anchors: List<Pair<Double, Double>>): Double {
        if (t <= anchors.first().first) return anchors.first().second
        if (t >= anchors.last().first) return anchors.last().second

        for (i in 0 until anchors.size - 1) {
            val (t0, y0) = anchors[i]
            val (t1, y1) = anchors[i + 1]
            if (t in t0..t1) {
                val fraction = (t - t0) / (t1 - t0).coerceAtLeast(1e-6)
                val eased = (1.0 - cos(fraction * PI)) * 0.5
                return y0 + (y1 - y0) * eased
            }
        }
        return anchors.last().second
    }

    private fun buildExpectedReactions(
        subPhaseId: SubPhaseId,
        defaultSymptoms: List<String>,
        cycleDay: Int = 0,
        predictedOvulationDay: Int = 0
    ): List<String> {
        return when (subPhaseId) {
            SubPhaseId.MENSTRUAL_EARLY -> defaultSymptoms
            SubPhaseId.MENSTRUAL_LATE -> listOf(
                "Cramps & bowel changes gradually softening",
                "Gentle return of mental clarity as shedding winds down",
                "Lingering need for cozy rest & iron replenishment"
            )
            SubPhaseId.FOLLICULAR_EARLY -> listOf(
                "Steadier morning energy & clearer focus",
                "High insulin sensitivity supporting balanced energy",
                "Dry to light creamy cervical fluid"
            )
            SubPhaseId.FOLLICULAR_LATE -> defaultSymptoms
            SubPhaseId.OVULATORY_PEAK -> when {
                cycleDay in 1 until predictedOvulationDay -> listOf(
                    "LH surging upward ahead of egg release",
                    "Clear, slippery, stretchy cervical fluid peaking",
                    "Bright outward energy, sociability & verbal ease"
                )
                cycleDay > predictedOvulationDay && predictedOvulationDay > 0 -> listOf(
                    "Cervical fluid beginning to thicken after peak",
                    "Basal body temperature starting its slight upward shift",
                    "Energy settling from peak glow into steady focus"
                )
                else -> defaultSymptoms
            }
            SubPhaseId.LUTEAL_EARLY -> listOf(
                "Calmer, grounded mood from rising progesterone & GABA",
                "Basal body temperature rising +0.4°C",
                "Digestion beginning to slow slightly (mild fullness)"
            )
            SubPhaseId.LUTEAL_LATE_PMS -> defaultSymptoms
        }
    }

    private val ESTRADIOL_ANCHORS = listOf(
        1.0 to 35.0,
        5.0 to 45.0,
        9.0 to 115.0,
        12.5 to 315.0,
        13.2 to 340.0,
        15.0 to 135.0,
        17.5 to 150.0,
        21.0 to 185.0,
        24.5 to 115.0,
        28.0 to 42.0
    )

    private val PROGESTERONE_ANCHORS = listOf(
        1.0 to 0.7,
        13.0 to 0.9,
        14.0 to 1.4,
        15.5 to 3.8,
        18.0 to 12.5,
        21.0 to 20.5,
        24.0 to 12.5,
        26.5 to 4.5,
        28.0 to 1.4
    )

    private val LH_ANCHORS = listOf(
        1.0 to 7.0,
        11.5 to 8.0,
        12.8 to 24.0,
        13.6 to 58.0,
        14.1 to 62.0,
        15.2 to 16.0,
        16.5 to 8.0,
        28.0 to 7.0
    )

    private val FSH_ANCHORS = listOf(
        1.0 to 7.5,
        3.0 to 9.5,
        5.0 to 7.0,
        9.0 to 5.0,
        11.5 to 4.5,
        13.8 to 13.0,
        15.5 to 5.0,
        19.0 to 3.5,
        25.0 to 3.5,
        28.0 to 5.0
    )
}
