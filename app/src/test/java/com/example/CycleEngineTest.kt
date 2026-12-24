package com.example

import com.example.domain.engine.CycleEngine
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate
import com.example.domain.model.SubPhaseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic unit tests for CycleEngine & SymptomMatcher covering:
 *  - 29-day cycle benchmark outputs for Day 2, Day 10, Day 14, and Day 25
 *  - Dynamic phase scaling across non-28 cycle lengths (24-day and 35-day)
 *  - Normalized [0.0..1.0] hormone curve integrity
 *  - Phase-tailored Symptom-to-Cause reverse matching
 */
class CycleEngineTest {

    private val cycleStart = SimpleDate(2026, 12, 1)

    @Test
    fun `28 day cycle with default settings matches the standard 14 day luteal model`() {
        val boundaries = CycleEngine.computeBoundaries(averageCycleLength = 28)
        // Ovulation on day 14 = 14 days before the next period, the classic model.
        assertEquals(14, boundaries.predictedOvulationDay)
        assertEquals(1..5, boundaries.menstrualRange)
        assertEquals(6..12, boundaries.follicularRange)
        assertEquals(13..15, boundaries.ovulatoryRange)
        assertEquals(16..28, boundaries.lutealRange)
    }

    @Test
    fun `29 day cycle with 14 day luteal predicts ovulation on Day 15 and dynamic boundaries`() {
        val boundaries = CycleEngine.computeBoundaries(
            averageCycleLength = 29,
            averageLutealLength = 14
        )
        assertEquals(15, boundaries.predictedOvulationDay)
        assertEquals(1..5, boundaries.menstrualRange)
        assertEquals(6..13, boundaries.follicularRange)
        assertEquals(14..16, boundaries.ovulatoryRange)
        assertEquals(17..29, boundaries.lutealRange)
    }

    @Test
    fun `29 day cycle sample outputs for Day 2, Day 10, Day 14, and Day 25`() {
        // Day 2 -> Early Menstrual
        val day2 = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 29,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(1)
        )
        assertEquals(2, day2.cycleDay)
        assertEquals(PhaseId.MENSTRUAL, day2.phase.id)
        assertEquals(SubPhaseId.MENSTRUAL_EARLY, day2.subPhaseId)
        assertTrue(day2.hormoneLevels.estrogen < 0.20f)
        assertTrue(day2.hormoneLevels.progesterone < 0.10f)
        assertFalse(day2.isFertileWindow)
        assertTrue(day2.careRecommendation.partnerTips.isNotEmpty())

        // Day 10 -> Late Follicular (rising estradiol, high insulin sensitivity)
        val day10 = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 29,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(9)
        )
        assertEquals(10, day10.cycleDay)
        assertEquals(PhaseId.FOLLICULAR, day10.phase.id)
        assertEquals(SubPhaseId.FOLLICULAR_LATE, day10.subPhaseId)
        assertTrue(day10.hormoneLevels.estrogen > day2.hormoneLevels.estrogen)
        assertTrue(day10.hormoneLevels.progesterone < 0.10f)
        assertEquals("High", day10.phase.physiologicalState.insulinSensitivity)

        // Day 14 -> Ovulatory Window (predicted ovulation Day 15 -> 3-day window 14..16)
        val day14 = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 29,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(13)
        )
        assertEquals(14, day14.cycleDay)
        assertEquals(PhaseId.OVULATORY, day14.phase.id)
        assertEquals(SubPhaseId.OVULATORY_PEAK, day14.subPhaseId)
        assertTrue(day14.isFertileWindow)
        assertTrue(day14.hormoneLevels.estrogen > 0.70f)
        assertTrue(day14.hormoneLevels.lh > 0.30f)

        // Day 25 -> Late Luteal / PMS Sensitivity Window
        val day25 = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 29,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(24)
        )
        assertEquals(25, day25.cycleDay)
        assertEquals(PhaseId.LUTEAL, day25.phase.id)
        assertEquals(SubPhaseId.LUTEAL_LATE_PMS, day25.subPhaseId)
        assertEquals(200, day25.phase.physiologicalState.metabolismKcalShift)
        assertEquals(0.4, day25.phase.physiologicalState.basalBodyTempShiftC, 0.01)
        assertTrue(day25.hormoneLevels.progesterone > 0.25f)
        assertFalse(day25.isFertileWindow)
    }

    @Test
    fun `35 day cycle scales follicular phase while keeping 3 day ovulatory window and 14 day luteal`() {
        val boundaries = CycleEngine.computeBoundaries(
            averageCycleLength = 35,
            averageLutealLength = 14
        )
        assertEquals(21, boundaries.predictedOvulationDay)
        assertEquals(6..19, boundaries.follicularRange)
        assertEquals(20..22, boundaries.ovulatoryRange)
        assertEquals(23..35, boundaries.lutealRange)

        val day14 = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 35,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(13)
        )
        // On a 35-day cycle, Day 14 is still Follicular—NOT hardcoded Ovulation!
        assertEquals(PhaseId.FOLLICULAR, day14.phase.id)
    }

    @Test
    fun `24 day cycle scales ovulation earlier to Day 11 with 13 day luteal`() {
        val boundaries = CycleEngine.computeBoundaries(
            averageCycleLength = 24,
            averageLutealLength = 13
        )
        assertEquals(11, boundaries.predictedOvulationDay)
        assertEquals(10..12, boundaries.ovulatoryRange)
        assertEquals(13..24, boundaries.lutealRange)
    }

    @Test
    fun `all curve points across cycle stay normalized in 0f to 1f`() {
        val curve = CycleEngine.generateFullCycleCurve(averageCycleLength = 29, averageLutealLength = 14)
        assertEquals(29, curve.size)
        curve.forEach { pt ->
            assertTrue(pt.normalized.estrogen in 0f..1f)
            assertTrue(pt.normalized.progesterone in 0f..1f)
            assertTrue(pt.normalized.lh in 0f..1f)
            assertTrue(pt.normalized.fsh in 0f..1f)
        }
        // LH peak occurs right at predicted ovulation day 15
        val maxLhDay = curve.maxBy { it.normalized.lh }.cycleDay
        assertEquals(15, maxLhDay)
    }

    @Test
    fun `symptom reverse matcher returns phase tailored explanations`() {
        val day2 = CycleEngine.getDailyInsight(cycleStart, 29, 14, cycleStart.plusDays(1))
        val day25 = CycleEngine.getDailyInsight(cycleStart, 29, 14, cycleStart.plusDays(24))

        val bloatingDay25 = SymptomMatcher.matchSymptom("bloating", day25).first()
        assertEquals("luteal_bloating", bloatingDay25.symptom.id)
        assertTrue(bloatingDay25.matchedInCurrentPhase)
        assertTrue(bloatingDay25.tailoredExplanation.contains("progesterone", ignoreCase = true))

        val fatigueDay2 = SymptomMatcher.matchSymptom("fatigue", day2).first()
        assertEquals("menstrual_fatigue", fatigueDay2.symptom.id)
        assertTrue(fatigueDay2.matchedInCurrentPhase)

        val fatigueDay25 = SymptomMatcher.matchSymptom("fatigue", day25).first()
        assertFalse(fatigueDay25.matchedInCurrentPhase)
        assertTrue(fatigueDay25.tailoredExplanation.contains("REM sleep", ignoreCase = true))

        val cravingsDay25 = SymptomMatcher.matchSymptom("cravings", day25).first()
        assertEquals("cravings_hunger", cravingsDay25.symptom.id)
        assertTrue(cravingsDay25.tailoredExplanation.contains("100–300", ignoreCase = true))
    }

    @Test
    fun `custom period duration scales menstrual and follicular phases dynamically`() {
        val shortPeriod = CycleEngine.computeBoundaries(
            averageCycleLength = 28,
            averageLutealLength = 14,
            typicalPeriodDuration = 3
        )
        assertEquals(1..3, shortPeriod.menstrualRange)
        assertEquals(4..12, shortPeriod.follicularRange)

        val longerPeriod = CycleEngine.computeBoundaries(
            averageCycleLength = 28,
            averageLutealLength = 14,
            typicalPeriodDuration = 7
        )
        assertEquals(1..7, longerPeriod.menstrualRange)
        assertEquals(8..12, longerPeriod.follicularRange)
    }

    @Test
    fun `bbt thermal shift and egg white fluid enrich daily insight signals`() {
        val elevatedHistory = listOf(36.2, 36.25, 36.2, 36.3, 36.25, 36.2, 36.62, 36.6, 36.65)
        assertTrue(CycleEngine.isThermalShiftConfirmed(bbtHistoryCelsius = elevatedHistory, baselineCelsius = 36.3))
        val noisyHistory = listOf(36.2, 36.25, 36.2, 36.3, 36.25, 36.2, 36.62, 36.3, 36.65)
        assertFalse(CycleEngine.isThermalShiftConfirmed(bbtHistoryCelsius = noisyHistory, baselineCelsius = 36.3))
        assertFalse(CycleEngine.isThermalShiftConfirmed(bbtHistoryCelsius = listOf(36.6), baselineCelsius = 36.3))

        val day10EggWhite = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 29,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(9),
            loggedCervicalFluid = com.example.domain.model.CervicalFluidType.EGG_WHITE
        )
        assertTrue(day10EggWhite.isFertileWindow)

        val day18HighBbt = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 29,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(17),
            loggedBbtCelsius = 36.7,
            bbtBaselineCelsius = 36.3,
            bbtHistoryCelsius = listOf(36.2, 36.25, 36.2, 36.3, 36.25, 36.2, 36.6, 36.65, 36.7)
        )
        assertTrue(day18HighBbt.bbtConfirmedOvulation)
    }

    @Test
    fun `hormonal birth control mode flattens hormone curves and suppresses fertile window`() {
        val curve = CycleEngine.generateFullCycleCurve(
            averageCycleLength = 28,
            averageLutealLength = 14,
            typicalPeriodDuration = 5,
            onHormonalBirthControl = true
        )
        assertEquals(28, curve.size)
        curve.forEach { pt ->
            assertEquals(0.10f, pt.normalized.estrogen, 0.001f)
            assertEquals(0.05f, pt.normalized.progesterone, 0.001f)
            assertEquals(0.09f, pt.normalized.lh, 0.001f)
        }

        val day14Bc = CycleEngine.getDailyInsight(
            lastPeriodStartDate = cycleStart,
            averageCycleLength = 28,
            averageLutealLength = 14,
            targetDate = cycleStart.plusDays(13),
            onHormonalBirthControl = true,
            loggedBbtCelsius = 36.8,
            loggedCervicalFluid = com.example.domain.model.CervicalFluidType.EGG_WHITE
        )
        assertFalse(day14Bc.isFertileWindow)
        assertFalse(day14Bc.bbtConfirmedOvulation)
        assertTrue(day14Bc.headline.contains("Hormonal", ignoreCase = true) || day14Bc.warmSummary.contains("ovulation", ignoreCase = true))
    }

    @Test
    fun `primary goals personalize goal focus notes cleanly`() {
        val notes = com.example.domain.model.CycleGoal.entries.map { goal ->
            CycleEngine.getDailyInsight(
                lastPeriodStartDate = cycleStart,
                averageCycleLength = 28,
                averageLutealLength = 14,
                targetDate = cycleStart.plusDays(9),
                primaryGoal = goal
            ).goalFocusNote
        }
        assertEquals(4, notes.distinct().size)
        assertTrue(notes.all { it.isNotBlank() })
    }

    @Test
    fun `vomiting and unrelated symptoms return no cycle match and provide non-menstrual notice`() {
        val day2 = CycleEngine.getDailyInsight(cycleStart, 29, 14, cycleStart.plusDays(1))

        listOf("vomiting", "throwing up", "puking", "fever").forEach { query ->
            val matches = SymptomMatcher.matchSymptom(query, day2)
            assertTrue("Expected no menstrual match for '$query'", matches.isEmpty())

            val notice = SymptomMatcher.nonMenstrualNoticeFor(query)
            assertTrue(notice?.headline?.contains("not part of menstruation", ignoreCase = true) == true)
        }
        // Terms without a dedicated card fall back to the softer general note.
        assertNull(SymptomMatcher.nonMenstrualNoticeFor("chest pain"))

        val sprainMatches = SymptomMatcher.matchSymptom("ankle sprain", day2)
        assertTrue(sprainMatches.isEmpty())
        assertNull(SymptomMatcher.nonMenstrualNoticeFor("ankle sprain"))
    }

    @Test
    fun `30 day symptom history stats filters window, counts active days, and ranks top symptoms`() {
        val today = SimpleDate(2026, 12, 17)
        val logs = listOf(
            com.example.data.local.SymptomLogEntity(
                id = 1,
                dateIso = today.toIsoString(),
                cycleDay = 14,
                phaseId = PhaseId.OVULATORY.name,
                subPhaseLabel = "Ovulatory",
                symptomQuery = "twinge",
                matchedSymptomTitle = "Mild one-sided lower pelvic twinge",
                tailoredExplanation = "Ovulation",
                createdAtMillis = 100L
            ),
            com.example.data.local.SymptomLogEntity(
                id = 2,
                dateIso = today.plusDays(-5).toIsoString(),
                cycleDay = 9,
                phaseId = PhaseId.FOLLICULAR.name,
                subPhaseLabel = "Follicular",
                symptomQuery = "focus",
                matchedSymptomTitle = "Higher energy, optimism & mental sharpness",
                tailoredExplanation = "Follicular",
                createdAtMillis = 90L
            ),
            com.example.data.local.SymptomLogEntity(
                id = 3,
                dateIso = today.plusDays(-5).toIsoString(),
                cycleDay = 9,
                phaseId = PhaseId.OVULATORY.name,
                subPhaseLabel = "Ovulatory",
                symptomQuery = "twinge",
                matchedSymptomTitle = "Mild one-sided lower pelvic twinge",
                tailoredExplanation = "Ovulation",
                createdAtMillis = 80L
            ),
            // 31 days ago -> outside 30-day window
            com.example.data.local.SymptomLogEntity(
                id = 4,
                dateIso = today.plusDays(-30).toIsoString(),
                cycleDay = 12,
                phaseId = PhaseId.MENSTRUAL.name,
                subPhaseLabel = "Menstrual",
                symptomQuery = "cramps",
                matchedSymptomTitle = "Uterine cramps & lower back ache",
                tailoredExplanation = "Menstrual",
                createdAtMillis = 70L
            )
        )

        val summary = com.example.domain.engine.SymptomHistoryStats.computeLast30Days(logs, today)
        assertEquals(30, summary.dailyBuckets.size)
        assertEquals(3, summary.totalLoggedCount)
        assertEquals(2, summary.activeDaysCount)
        assertEquals(2, summary.maxDailyCount)
        assertEquals("Mild one-sided lower pelvic twinge", summary.topSymptoms.first().symptomTitle)
        assertEquals(2, summary.topSymptoms.first().count)
    }

    @Test
    fun `overdue unlogged cycle stays in late luteal with no fake fertile window`() {
        val lastStart = SimpleDate(2026, 11, 17)
        val today = SimpleDate(2026, 12, 23)
        val insight = CycleEngine.getDailyInsight(
            lastPeriodStartDate = lastStart,
            averageCycleLength = 28,
            averageLutealLength = 14,
            targetDate = today
        )

        assertTrue(insight.isOverdue)
        assertEquals(37, insight.cycleDay)
        assertEquals(28, insight.modelCycleDay)
        assertEquals(8, insight.daysLate)
        assertEquals(PhaseId.LUTEAL, insight.phase.id)
        assertEquals(SubPhaseId.LUTEAL_LATE_PMS, insight.subPhaseId)
        assertFalse(insight.isFertileWindow)
        assertEquals(0, insight.daysUntilNextPeriod)
        assertTrue(insight.subPhaseLabel.contains("8 days past average"))

        // Expected start day (Dec 15) is Day 29 with 0 daysLate.
        val expectedStart = lastStart.plusDays(28)
        val expectedInsight = CycleEngine.getDailyInsight(
            lastPeriodStartDate = lastStart,
            averageCycleLength = 28,
            averageLutealLength = 14,
            targetDate = expectedStart
        )
        assertTrue(expectedInsight.isOverdue)
        assertEquals(29, expectedInsight.cycleDay)
        assertEquals(0, expectedInsight.daysLate)
        assertFalse(expectedInsight.isFertileWindow)
    }
}

