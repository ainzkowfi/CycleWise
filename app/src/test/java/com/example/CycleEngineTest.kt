package com.example

import com.example.domain.engine.CycleEngine
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate
import com.example.domain.model.SubPhaseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
