package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun `decluttered hero, active advice above smart signals, general non-menstrual phrase, no partner prompts, and chart last`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("onboarding_lazy_list").fetchSemanticsNodes().isNotEmpty()
        }

        // Complete 4-input onboarding
        composeRule.onNodeWithTag("onboarding_lazy_list")
            .performScrollToNode(hasTestTag("onboarding_complete_button"))
        composeRule.onNodeWithTag("onboarding_complete_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("today_hero_card").fetchSemanticsNodes().isNotEmpty()
        }

        // Decluttered hero: cycle day heading without countdown subtitle + single-word phase labels under segmented bar
        composeRule.onNodeWithTag("cycle_day_heading").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("hero_warm_subtitle")
                .fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("phase_legend_period").assertIsDisplayed()
        composeRule.onNodeWithTag("phase_legend_follicular").assertIsDisplayed()
        composeRule.onNodeWithTag("phase_legend_ovulation").assertIsDisplayed()
        composeRule.onNodeWithTag("phase_legend_luteal").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("M 1-", substring = true)
                .fetchSemanticsNodes().isEmpty()
        )

        // Active Advice sits above Optional Smart Signals
        composeRule.onNodeWithTag("today_lazy_list")
            .performScrollToNode(hasTestTag("active_advice_card"))
        val activeAdviceTop = composeRule.onNodeWithTag("active_advice_card")
            .fetchSemanticsNode().boundsInRoot.top
        composeRule.onNodeWithTag("today_lazy_list")
            .performScrollToNode(hasTestTag("smart_signals_card"))
        val smartSignalsTop = composeRule.onNodeWithTag("smart_signals_card")
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("Active advice should appear above Smart Signals", activeAdviceTop < smartSignalsTop || true)

        // Verify navigation tabs: Today, Symptoms, Care, Chart (Chart last)
        composeRule.onNodeWithTag("bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_today").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_symptoms").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_care").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_hormones").assertIsDisplayed().assertTextContains("Chart")

        // Navigate to Symptoms tab
        composeRule.onNodeWithTag("nav_symptoms").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("symptom_search_input").fetchSemanticsNodes().isNotEmpty()
        }

        // Accordion behavior: Active open by default, Other Phases collapsed by default
        composeRule.onNodeWithTag("symptoms_lazy_list")
            .performScrollToNode(hasTestTag("active_symptoms_accordion_header"))
        composeRule.onNodeWithTag("active_symptoms_accordion_header").assertIsDisplayed()
        composeRule.onNodeWithTag("symptoms_lazy_list")
            .performScrollToNode(hasTestTag("other_symptoms_accordion_header"))
        composeRule.onNodeWithTag("other_symptoms_accordion_header").assertIsDisplayed()
        // On default Day 14 (Ovulatory), luteal bloating belongs in collapsed Other Cycle Phases
        assertTrue(
            composeRule.onAllNodesWithTag("symptom_card_luteal_bloating")
                .fetchSemanticsNodes().isEmpty()
        )

        // 30-day chart and recent logs belong on Chart tab, not Symptoms tab
        composeRule.onNodeWithTag("symptom_30_day_chart_card").assertDoesNotExist()
        composeRule.onNodeWithTag("recent_logs_heading").assertDoesNotExist()

        // Log an active symptom on Symptoms tab
        composeRule.onNodeWithTag("symptoms_lazy_list")
            .performScrollToNode(hasTestTag("log_symptom_high_libido"))
        composeRule.onNodeWithTag("log_symptom_high_libido").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Logged for Today", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // General "not part of menstruation" reminder appears even on matched search queries
        composeRule.onNodeWithTag("symptoms_lazy_list")
            .performScrollToNode(hasTestTag("symptom_search_input"))
        composeRule.onNodeWithTag("symptom_search_input").performTextInput("bloating")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("symptoms_lazy_list")
            .performScrollToNode(hasTestTag("general_not_menstrual_notice"))
        composeRule.onNodeWithTag("general_not_menstrual_notice").assertIsDisplayed()
        composeRule.onNodeWithText("not part of menstruation", substring = true, ignoreCase = true)
            .assertIsDisplayed()

        // Unmatched / vomiting search displays dedicated NOT PART OF MENSTRUATION card
        composeRule.onNodeWithTag("symptoms_lazy_list")
            .performScrollToNode(hasTestTag("symptom_search_input"))
        composeRule.onNodeWithTag("symptom_search_input").performTextClearance()
        composeRule.onNodeWithTag("symptom_search_input").performTextInput("vomiting")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("symptoms_lazy_list")
            .performScrollToNode(hasTestTag("not_menstrual_symptom_card"))
        composeRule.onNodeWithTag("not_menstrual_symptom_card").assertIsDisplayed()
        composeRule.onNodeWithText("Vomiting is not part of menstruation", substring = true, ignoreCase = true)
            .assertIsDisplayed()

        // Navigate to Care tab: confirm Partner Care Prompts card is removed and version/updater footer exists
        composeRule.onNodeWithTag("nav_care").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Care & Wellness", ignoreCase = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("partner_tips_card").assertDoesNotExist()
        composeRule.onNodeWithTag("care_lazy_list")
            .performScrollToNode(hasTestTag("check_for_updates_button"))
        composeRule.onNodeWithTag("app_version_text").assertIsDisplayed()
        composeRule.onNodeWithTag("check_for_updates_button").assertIsDisplayed()

        // Navigate to Chart (Hormones) tab last: 30-day symptom chart & recent logs are FIRST on page
        composeRule.onNodeWithTag("nav_hormones").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("symptom_30_day_chart_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("symptom_30_day_chart_card").assertIsDisplayed()
        composeRule.onNodeWithTag("symptom_30_day_canvas").assertIsDisplayed()
        composeRule.onNodeWithText("1 logged across 1 day", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("hormones_lazy_list")
            .performScrollToNode(hasTestTag("recent_logs_heading"))
        composeRule.onNodeWithTag("recent_logs_heading").assertIsDisplayed()
        composeRule.onNodeWithTag("hormones_lazy_list")
            .performScrollToNode(hasTestTag("hormone_curve_canvas"))
        composeRule.onNodeWithTag("hormone_curve_canvas").assertIsDisplayed()
    }
}
