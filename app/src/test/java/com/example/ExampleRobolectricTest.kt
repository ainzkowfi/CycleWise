package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches CycleWise`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("CycleWise", context.getString(R.string.app_name))
    }

    @Test
    fun `launch displays daily insight and allows inspecting Day 25 and switching tabs`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_hero_card").assertIsDisplayed()

        // Scroll LazyColumn to Daily Insight Card
        composeRule.onNodeWithTag("today_lazy_list")
            .performScrollToNode(hasTestTag("daily_insight_card"))
        composeRule.onNodeWithTag("daily_insight_card").assertIsDisplayed()

        // Scroll to benchmark Day 25 (Late Luteal / PMS Sensitivity Window) and tap it
        composeRule.onNodeWithTag("today_lazy_list")
            .performScrollToNode(hasTestTag("benchmark_day_25"))
        composeRule.onNodeWithTag("benchmark_day_25").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("today_lazy_list")
            .performScrollToNode(hasTestTag("today_hero_card"))
        composeRule.onNodeWithTag("cycle_day_heading").assertTextEquals("Day 25")
        composeRule.onNodeWithText("Luteal Phase").assertIsDisplayed()

        // Navigate to Hormones tab and verify interactive curve canvas renders
        composeRule.onNodeWithTag("nav_hormones").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hormones_lazy_list")
            .performScrollToNode(hasTestTag("hormone_curve_canvas"))
        composeRule.onNodeWithTag("hormone_curve_canvas").assertIsDisplayed()

        // Navigate to Symptoms tab and verify search input renders
        composeRule.onNodeWithTag("nav_symptoms").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("symptom_search_input").assertIsDisplayed()
    }
}
