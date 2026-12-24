package com.example.domain.model

import java.util.Calendar

/**
 * Pure-Kotlin Gregorian calendar date compatible with all Android API levels (minSdk 24+)
 * without requiring core library desugaring.
 */
data class SimpleDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<SimpleDate> {

    init {
        require(month in 1..12) { "Month must be 1..12, got $month" }
        require(day in 1..31) { "Day must be 1..31, got $day" }
    }

    override fun compareTo(other: SimpleDate): Int {
        return when {
            year != other.year -> year.compareTo(other.year)
            month != other.month -> month.compareTo(other.month)
            else -> day.compareTo(other.day)
        }
    }

    /**
     * Converts to Julian Day Number using the proleptic Gregorian algorithm
     * for exact, timezone-free day difference calculations.
     */
    fun toEpochDay(): Long {
        val y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        val a = (14L - m) / 12L
        val yy = y + 4800L - a
        val mm = m + 12L * a - 3L
        val jdn = d + (153L * mm + 2L) / 5L + 365L * yy + yy / 4L - yy / 100L + yy / 400L - 32045L
        return jdn - 2440588L // Unix epoch 1970-01-01
    }

    fun daysUntil(other: SimpleDate): Int {
        return (other.toEpochDay() - this.toEpochDay()).toInt()
    }

    fun plusDays(days: Int): SimpleDate {
        return fromEpochDay(this.toEpochDay() + days)
    }

    /**
     * Returns 0 = Sunday .. 6 = Saturday for calendar grid rendering.
     */
    fun dayOfWeekIndex(): Int {
        // 1970-01-01 was Thursday (index 4)
        return Math.floorMod(toEpochDay() + 4L, 7L).toInt()
    }

    fun monthDisplayTitle(): String {
        val fullName = FULL_MONTH_NAMES.getOrElse(month - 1) { "January" }
        return "$fullName $year"
    }

    fun toIsoString(): String {
        val m = month.toString().padStart(2, '0')
        val d = day.toString().padStart(2, '0')
        return "$year-$m-$d"
    }

    fun toDisplayString(): String {
        val monthName = MONTH_NAMES.getOrElse(month - 1) { "Jan" }
        return "$monthName $day, $year"
    }

    fun toShortString(): String {
        val monthName = MONTH_NAMES.getOrElse(month - 1) { "Jan" }
        return "$monthName $day"
    }

    companion object {
        private val MONTH_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        private val FULL_MONTH_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )

        fun daysInMonth(year: Int, month: Int): Int {
            return when (month) {
                1, 3, 5, 7, 8, 10, 12 -> 31
                4, 6, 9, 11 -> 30
                2 -> {
                    val leap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
                    if (leap) 29 else 28
                }
                else -> 30
            }
        }

        fun today(): SimpleDate {
            val cal = Calendar.getInstance()
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseIso(iso: String): SimpleDate? {
            val parts = iso.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return runCatching { SimpleDate(y, m, d) }.getOrNull()
        }

        fun fromEpochDay(epochDay: Long): SimpleDate {
            val z = epochDay + 719468L
            val era = (if (z >= 0) z else z - 146096L) / 146097L
            val doe = z - era * 146097L
            val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = doy - (153L * mp + 2L) / 5L + 1L
            val m = mp + (if (mp < 10L) 3L else -9L)
            val finalYear = y + (if (m <= 2L) 1L else 0L)
            return SimpleDate(finalYear.toInt(), m.toInt(), d.toInt())
        }
    }
}

enum class PhaseId(
    val displayName: String,
    val shortLabel: String,
    val friendlyLabel: String
) {
    MENSTRUAL("Menstrual Phase", "Menstrual", "Rest & Reset"),
    FOLLICULAR("Follicular Phase", "Follicular", "Rising Energy"),
    OVULATORY("Ovulatory Phase", "Ovulatory", "Peak Glow"),
    LUTEAL("Luteal Phase", "Luteal", "Winding Down")
}

enum class QuickMoodChip(val label: String) {
    TIRED("Tired"),
    CRAMPS("Cramps"),
    BLOATED("Bloated"),
    SENSITIVE("Sensitive"),
    ENERGIZED("Energized")
}

enum class SubPhaseId(val label: String, val parentPhase: PhaseId) {
    MENSTRUAL_EARLY("Early Menstrual · Rest & Shedding", PhaseId.MENSTRUAL),
    MENSTRUAL_LATE("Late Menstrual · Gentle Renewal", PhaseId.MENSTRUAL),
    FOLLICULAR_EARLY("Early Follicular · Rising Clarity", PhaseId.FOLLICULAR),
    FOLLICULAR_LATE("Late Follicular · Estradiol Momentum", PhaseId.FOLLICULAR),
    OVULATORY_PEAK("Ovulatory Window · Peak Surge", PhaseId.OVULATORY),
    LUTEAL_EARLY("Early Luteal · Progesterone Calm", PhaseId.LUTEAL),
    LUTEAL_LATE_PMS("Late Luteal · PMS Sensitivity Window", PhaseId.LUTEAL)
}

enum class CycleGoal(
    val title: String,
    val subtitle: String,
    val badgeLabel: String
) {
    UNDERSTANDING_BODY(
        title = "Understanding my body",
        subtitle = "Balanced daily hormone insights & cycle literacy",
        badgeLabel = "Whole-Body Guide"
    ),
    MOOD_AND_ENERGY(
        title = "Mood & energy clarity",
        subtitle = "Focus on serotonin, dopamine, GABA & sleep shifts",
        badgeLabel = "Mood & Energy"
    ),
    CRAMPS_AND_PMS(
        title = "Tracking cramps & PMS",
        subtitle = "Prostaglandin relief, bloating & late-luteal care",
        badgeLabel = "Comfort & PMS"
    ),
    FITNESS_AND_NUTRITION(
        title = "Fitness & nutrition sync",
        subtitle = "Insulin sensitivity, metabolism & training pacing",
        badgeLabel = "Fuel & Movement"
    )
}

enum class CervicalFluidType(
    val label: String,
    val hormoneCue: String,
    val indicatesPeakEstrogen: Boolean
) {
    DRY("Dry", "Low baseline estrogen (post-period or late luteal)", false),
    STICKY("Sticky", "Early rising estrogen before fertile window", false),
    CREAMY("Creamy", "Estrogen rising steadily in follicular phase", false),
    EGG_WHITE("Egg-White", "Peak estradiol fertile fluid around ovulation", true)
}

enum class SymptomCategory(val label: String) {
    PAIN_PHYSICAL("Physical & Comfort"),
    DIGESTION("Digestion & Gut"),
    ENERGY_SLEEP("Energy & Sleep"),
    MOOD_COGNITION("Mood & Focus"),
    SKIN_FLUID("Skin & Cervical Fluid"),
    METABOLISM("Appetite & Cravings")
}

data class HormoneQualitativeProfile(
    val estrogen: String,
    val progesterone: String,
    val lh: String,
    val fsh: String,
    val prostaglandins: String? = null,
    val testosterone: String? = null
)

data class PhysiologicalState(
    val basalBodyTempShiftC: Double,
    val metabolismKcalShift: Int,
    val insulinSensitivity: String,
    val primaryNeurotransmitters: List<String>
)

data class SymptomEntry(
    val id: String,
    val symptom: String,
    val cause: String,
    val warmExplanation: String,
    val category: SymptomCategory,
    val primaryPhases: List<PhaseId>,
    val keywords: List<String>,
    val selfCareTip: String
)

data class CareRecommendation(
    val nutrition: List<String>,
    val movement: List<String>,
    val partnerTips: List<String>
)

data class CyclePhase(
    val id: PhaseId,
    val name: String,
    val hormones: HormoneQualitativeProfile,
    val physiologicalState: PhysiologicalState,
    val commonSymptoms: List<SymptomEntry>,
    val careAndLifestyle: CareRecommendation
)

data class HormoneLevels(
    val estrogen: Float,      // Estradiol (E2) normalized 0.0f..1.0f
    val progesterone: Float,  // Progesterone (P4) normalized 0.0f..1.0f
    val lh: Float,            // Luteinizing Hormone (LH) normalized 0.0f..1.0f
    val fsh: Float            // Follicle-Stimulating Hormone (FSH) normalized 0.0f..1.0f
)

data class ClinicalHormoneValues(
    val estradiolPgMl: Int,
    val progesteroneNgMl: Double,
    val lhIuL: Int,
    val fshIuL: Int
)

data class HormoneDataPoint(
    val cycleDay: Int,
    val phaseId: PhaseId,
    val subPhaseId: SubPhaseId,
    val normalized: HormoneLevels,
    val clinical: ClinicalHormoneValues
)

data class DailyInsight(
    val targetDate: SimpleDate,
    val cycleDay: Int,
    val cycleLength: Int,
    val periodDuration: Int,
    val lutealLength: Int,
    val predictedOvulationDay: Int,
    val phase: CyclePhase,
    val subPhaseId: SubPhaseId,
    val subPhaseLabel: String,
    val phaseDayRange: IntRange,
    val headline: String,
    val warmSummary: String,
    val primaryGoal: CycleGoal,
    val goalFocusNote: String,
    val expectedReactions: List<String>,
    val hormoneLevels: HormoneLevels,
    val clinicalValues: ClinicalHormoneValues,
    val careRecommendation: CareRecommendation,
    val daysUntilNextPeriod: Int,
    val isFertileWindow: Boolean,
    val onHormonalBirthControl: Boolean,
    val loggedBbtCelsius: Double? = null,
    val bbtConfirmedOvulation: Boolean = false,
    val loggedCervicalFluid: CervicalFluidType? = null,
    val phaseProgress: Float,
    /** True when targetDate is past lastPeriodStartDate + cycleLength with no new period logged. */
    val isOverdue: Boolean = false,
    /** Days past the expected period start (0 when on time or expected today). */
    val daysLate: Int = 0,
    /** Always clamped to 1..cycleLength for chart/bar/slider indexing. */
    val modelCycleDay: Int = cycleDay
)

data class SymptomMatchResult(
    val symptom: SymptomEntry,
    val matchedInCurrentPhase: Boolean,
    val currentPhaseId: PhaseId,
    val currentPhaseName: String,
    val tailoredExplanation: String,
    val biologicalMechanism: String,
    val actionableReliefTip: String,
    val matchScore: Int
)

data class CycleConfiguration(
    val lastPeriodStartDate: SimpleDate,
    val averageCycleLength: Int = 28,
    val typicalPeriodDuration: Int = 5,
    val averageLutealLength: Int = 14,
    val primaryGoal: CycleGoal = CycleGoal.UNDERSTANDING_BODY,
    val onHormonalBirthControl: Boolean = false,
    val userName: String = "",
    val hasCompletedOnboarding: Boolean = false,
    /**
     * Highest guided Welcome Setup version this install has seen. Installs
     * that completed the pre-guided setup have 0, so they can be offered the
     * new welcome flow once instead of silently skipping it forever.
     */
    val welcomeSetupSeenVersion: Int = 0,
    /** Past logged period starts (newest first), used for the calendar and learning. */
    val pastPeriodStarts: List<SimpleDate> = emptyList(),
    /** Observed cycle lengths from logged starts, newest first. */
    val recentCycleLengths: List<Int> = emptyList(),
    /** Logged end date of the most recent period (used to learn bleeding duration). */
    val lastPeriodEndDate: SimpleDate? = null,
    /** Observed period durations in days, newest first. */
    val recentPeriodDurations: List<Int> = emptyList(),
    /** Recorded ovulation dates (newest first), used to learn luteal phase length. */
    val ovulationDates: List<SimpleDate> = emptyList(),
    /** Observed luteal phase lengths in days, newest first. */
    val recentLutealLengths: List<Int> = emptyList()
) {
    /** Average of recent observed cycles, or null before the app has learned any. */
    val learnedCycleLength: Int?
        get() = com.example.domain.engine.CycleLearning.weightedAverage(
            com.example.domain.engine.CycleLearning.filterOutliers(recentCycleLengths)
        )

    /** Spread in days between recent cycles (e.g. 3 for a ±3-day range), or null. */
    val cycleLengthVariability: Int?
        get() = com.example.domain.engine.CycleLearning.variability(recentCycleLengths)

    /** Standard deviation of recent cycles in days, or null with fewer than two. */
    val cycleStdDevDays: Double?
        get() = com.example.domain.engine.CycleLearning.standardDeviation(
            com.example.domain.engine.CycleLearning.filterOutliers(recentCycleLengths)
        )

    /** How many days to widen the prediction by, given how irregular the cycles are. */
    val predictionMarginDays: Int
        get() = com.example.domain.engine.CycleLearning.predictionMarginDays(recentCycleLengths)

    /** Honest 0..100 confidence for the next prediction. */
    val cycleConfidence: Int
        get() = com.example.domain.engine.CycleLearning.confidence(recentCycleLengths)

    /** Average of recent observed period durations, or null before any are logged. */
    val learnedPeriodDuration: Int?
        get() = com.example.domain.engine.CycleLearning.averagePeriodDuration(recentPeriodDurations)

    /** Average of recent observed luteal phases, or null before any are paired with a period start. */
    val learnedLutealLength: Int?
        get() = com.example.domain.engine.CycleLearning.averageLutealLength(recentLutealLengths)

    /** True when the current period start has already had an end date logged. */
    val isCurrentPeriodEnded: Boolean
        get() = lastPeriodEndDate != null && lastPeriodEndDate >= lastPeriodStartDate

    /**
     * True when this install completed setup before ever seeing the guided
     * Welcome Setup (e.g. users from the first version): show the one-time
     * awareness card instead of silently skipping the new flow forever.
     */
    val needsWelcomeAwareness: Boolean
        get() = hasCompletedOnboarding && welcomeSetupSeenVersion < CURRENT_WELCOME_SETUP_VERSION
}

/** Bump when the guided Welcome Setup changes enough to re-announce it. */
const val CURRENT_WELCOME_SETUP_VERSION = 3
