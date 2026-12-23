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
}
