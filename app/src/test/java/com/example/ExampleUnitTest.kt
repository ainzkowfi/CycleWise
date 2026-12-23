package com.example

import com.example.domain.model.CURRENT_WELCOME_SETUP_VERSION
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.SimpleDate
import com.example.data.knowledge.ReproductiveHealthConditions
import com.example.domain.engine.CycleLearning
import com.example.domain.search.FuzzySearch
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun `legacy users who completed the pre-guided setup need welcome awareness`() {
    val legacy = CycleConfiguration(
      lastPeriodStartDate = SimpleDate.parseIso("2026-11-17")!!,
      hasCompletedOnboarding = true,
      welcomeSetupSeenVersion = 0
    )
    assertTrue(legacy.needsWelcomeAwareness)
  }

  @Test
  fun `users who already saw the guided welcome do not need awareness`() {
    val returning = CycleConfiguration(
      lastPeriodStartDate = SimpleDate.parseIso("2026-11-17")!!,
      hasCompletedOnboarding = true,
      welcomeSetupSeenVersion = CURRENT_WELCOME_SETUP_VERSION
    )
    assertFalse(returning.needsWelcomeAwareness)
  }

  @Test
  fun `users still in onboarding do not need awareness`() {
    val fresh = CycleConfiguration(
      lastPeriodStartDate = SimpleDate.parseIso("2026-11-17")!!,
      hasCompletedOnboarding = false,
      welcomeSetupSeenVersion = 0
    )
    assertFalse(fresh.needsWelcomeAwareness)
  }

  @Test
  fun `reproductive health library is complete and readable`() {
    val groups = ReproductiveHealthConditions.groups
    assertTrue(groups.isNotEmpty())
    val ids = groups.map { it.id }
    assertEquals(ids.size, ids.toSet().size)
    groups.forEach { group ->
      assertTrue("group ${group.id} needs a title", group.title.isNotBlank())
      assertTrue("group ${group.id} needs entries", group.topics.isNotEmpty())
      group.topics.forEach { topic ->
        assertTrue(topic.heading.isNotBlank())
        assertTrue(topic.body.length >= 40)
      }
    }
    val allHeadings = groups.flatMap { it.topics }.map { it.heading }
    assertEquals(allHeadings.size, allHeadings.toSet().size)
  }

  @Test
  fun `fuzzy search forgives typos but rejects nonsense`() {
    // Typo tolerance
    assertTrue(FuzzySearch.matches("endometrosis", "Endometriosis"))
    assertTrue(FuzzySearch.matches("chalydia", "Chlamydia and gonorrhea"))
    // Prefixes and substrings
    assertTrue(FuzzySearch.matches("estro", "Estrogen"))
    assertTrue(FuzzySearch.matches("endomet", "Endometriosis"))
    // Acronyms via subsequence fallback
    assertTrue(FuzzySearch.matches("pcos", "PCOS (polycystic ovary syndrome)"))
    // Multi-word queries
    assertTrue(FuzzySearch.matches("yeast infection", "Yeast infection (Candida)"))
    // No false positives on nonsense
    assertFalse(FuzzySearch.matches("zzz", "Estrogen"))
    assertFalse(FuzzySearch.matches("qqqq", "Progesterone"))
    // Exact matches outrank fuzzier ones
    val exact = FuzzySearch.score("progesterone", "Progesterone")!!
    val fuzzy = FuzzySearch.score("progesterone", "Prostaglandins") ?: Int.MIN_VALUE
    assertTrue(exact > fuzzy)
  }

  @Test
  fun `condition library also feeds the cycle wiki as glossary terms`() {
    val terms = ReproductiveHealthConditions.glossaryTerms
    val topicCount = ReproductiveHealthConditions.groups.sumOf { it.topics.size }
    assertEquals(topicCount, terms.size)
    assertEquals(terms.size, terms.map { it.id }.toSet().size)
    terms.forEach { term ->
      assertEquals("Condition", term.category)
      assertTrue(term.simpleDefinition.isNotBlank())
      assertTrue(term.cycleConnection.isNotBlank())
    }
    // The parenthetical part of a heading becomes a searchable alias.
    val pcos = terms.first { it.term.startsWith("PCOS") }
    assertTrue(pcos.aliases.any { it.contains("polycystic", ignoreCase = true) })
  }

  @Test
  fun `cycle learning keeps recent history and averages plausible intervals`() {
    // A new start moves the previous anchor into history, deduped, newest first.
    val history = CycleLearning.withNewStart(
      historyNewestFirst = listOf("2026-10-20", "2026-09-22"),
      previousStartIso = "2026-11-17"
    )
    assertEquals(listOf("2026-11-17", "2026-10-20", "2026-09-22"), history)

    // Intervals from the anchor to each past start, newest first.
    val intervals = CycleLearning.intervals(
      anchorIso = "2026-12-17",
      historyNewestFirst = history
    )
    assertEquals(listOf(30, 28, 28), intervals)

    // Learned average is the rounded mean of the recent window.
    assertEquals(29, CycleLearning.average(intervals))
    assertEquals(2, CycleLearning.variability(intervals))

    // Same-day taps and impossible dates do not pollute the average.
    val noisy = CycleLearning.intervals(
      anchorIso = "2026-12-17",
      historyNewestFirst = listOf("2026-12-16", "2026-11-17", "2024-02-30")
    )
    assertEquals(listOf(29), noisy)

    // Nothing to learn from an empty history.
    assertNull(CycleLearning.average(emptyList()))
    assertNull(CycleLearning.variability(listOf(28)))
  }

  @Test
  fun `outlier filtering drops one-off anomalies`() {
    // A 52-day stress cycle must not skew the usual ~29-day rhythm.
    assertEquals(listOf(29, 28, 30), CycleLearning.filterOutliers(listOf(29, 28, 30, 52)))
    // Consistent values all survive.
    assertEquals(listOf(28, 28, 29), CycleLearning.filterOutliers(listOf(28, 28, 29)))
    // Short histories pass through untouched.
    assertEquals(listOf(29, 52), CycleLearning.filterOutliers(listOf(29, 52)))
  }

  @Test
  fun `ewma weighs recent cycles more than old ones`() {
    // A sudden shift up: EWMA lands near the recent end,
    // while the flat average lags behind it.
    val shifting = listOf(33, 32, 31, 28, 28, 28) // newest first
    val ewma = CycleLearning.weightedAverage(shifting)!!
    val flat = CycleLearning.average(shifting)!!
    assertTrue("EWMA ($ewma) should lean newer than flat ($flat)", ewma > flat)
    assertTrue(ewma in 30..32)
    // One value is its own average.
    assertEquals(30, CycleLearning.weightedAverage(listOf(30)))
  }

  @Test
  fun `standard deviation, margin and confidence react to irregularity`() {
    val regular = listOf(28, 28, 29, 29)
    val irregular = listOf(24, 33, 27, 36)
    assertEquals(0.5, CycleLearning.standardDeviation(regular)!!, 0.001)
    assertTrue(CycleLearning.standardDeviation(irregular)!! > 4.0)
    assertTrue(CycleLearning.predictionMarginDays(irregular) > CycleLearning.predictionMarginDays(regular))
    assertTrue(CycleLearning.confidence(regular) > CycleLearning.confidence(irregular))
    assertTrue(CycleLearning.confidence(regular) in 0..100)
    assertEquals("low confidence", CycleLearning.confidenceLabel(30))
    assertEquals("high confidence", CycleLearning.confidenceLabel(80))
    assertNull(CycleLearning.standardDeviation(listOf(28)))
  }

  @Test
  fun `timing patterns find symptoms repeating at the same cycle point`() {
    val start = "2026-11-01"
    fun log(symptom: String, dateIso: String) = com.example.data.local.SymptomLogEntity(
      dateIso = dateIso,
      cycleDay = 0,
      phaseId = "LUTEAL",
      subPhaseLabel = "",
      symptomQuery = symptom,
      matchedSymptomTitle = symptom,
      tailoredExplanation = ""
    )
    val logs = listOf(
      // Headache on cycle day 26 in two cycles (Nov 26 / Dec 24)
      log("Headache", "2026-11-26"),
      log("Headache", "2026-12-24"),
      // Bloating scattered: day 2 and day 20 - not a pattern
      log("Bloating", "2026-11-02"),
      log("Bloating", "2026-11-21")
    )
    val patterns = com.example.domain.engine.SymptomHistoryStats.computeTimingPatterns(
      logs = logs,
      periodStarts = listOf(com.example.domain.model.SimpleDate.parseIso("2026-11-01")!!, com.example.domain.model.SimpleDate.parseIso("2026-11-29")!!),
      cycleLength = 28,
      minOccurrences = 2
    )
    val headache = patterns.firstOrNull { it.symptomTitle == "Headache" }
    assertNotNull(headache)
    assertEquals(26, headache!!.typicalCycleDay)
    assertEquals(2, headache.distinctCycles)
    assertEquals(3, headache.daysBeforePeriod)
    assertNull(patterns.firstOrNull { it.symptomTitle == "Bloating" })
  }
}
