package com.example

import com.example.domain.model.CURRENT_WELCOME_SETUP_VERSION
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.SimpleDate
import com.example.data.knowledge.ReproductiveHealthConditions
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
}
