package com.example

import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.data.update.GitHubUpdateChecker
import com.example.data.update.UpdateCheckOutcome
import com.example.domain.model.PhaseId
import com.example.domain.model.QuickMoodChip
import com.example.domain.model.SubPhaseId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GitHubUpdateCheckerTest {

    @Test
    fun `semantic version comparison handles leading v and multi-digit patches`() {
        assertEquals("1.0.2", GitHubUpdateChecker.stripLeadingV("v1.0.2"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("1.0", "v1.0.1"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("1.0.2", "v1.0.10"))
        assertTrue(GitHubUpdateChecker.isNewerVersion("1.0.9", "v1.1.0"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("1.0.2", "v1.0.2"))
        assertFalse(GitHubUpdateChecker.isNewerVersion("1.1.0", "v1.0.9"))
    }

    @Test
    fun `unreachable endpoint reports Failed instead of pretending to be up to date`() = runBlocking {
        val outcome = GitHubUpdateChecker.checkForUpdateOutcome(
            currentVersionName = "1.0",
            endpointUrl = "http://127.0.0.1:1/releases/latest"
        )
        assertTrue(outcome is UpdateCheckOutcome.Failed)
    }

    @Test
    fun `parseLatestReleaseJson extracts first apk asset and skips non-apk or draft releases`() {
        val validJson = """
            {
              "tag_name": "v1.0.2",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://example.com/checksums.txt"
                },
                {
                  "name": "CycleWise-v1.0.2-release.apk",
                  "browser_download_url": "https://github.com/ainzkowfi/CycleWise/releases/download/v1.0.2/CycleWise-v1.0.2-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubUpdateChecker.parseLatestReleaseJson(validJson)
        assertNotNull(parsed)
        assertEquals("1.0.2", parsed?.versionName)
        assertEquals("v1.0.2", parsed?.tagName)
        assertTrue(parsed?.apkDownloadUrl?.endsWith(".apk") == true)

        val draftJson = """
            {
              "tag_name": "v1.0.3",
              "draft": true,
              "prerelease": false,
              "assets": [
                {
                  "name": "CycleWise-v1.0.3.apk",
                  "browser_download_url": "https://example.com/app.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(GitHubUpdateChecker.parseLatestReleaseJson(draftJson))
        assertNull(GitHubUpdateChecker.parseLatestReleaseJson("{bad json"))
    }

    @Test
    fun `minimalist friend summaries and mood explanations avoid jargon and stay concise`() {
        SubPhaseId.entries.forEach { subPhase ->
            val summary = PhysiologyKnowledgeBase.friendSummaryFor(
                subPhaseId = subPhase,
                periodDuration = 5,
                cycleDay = 10,
                onHormonalBirthControl = false
            )
            assertTrue(summary.isNotBlank())
            assertFalse(summary.contains("pg/mL", ignoreCase = true))
            assertFalse(summary.contains("prostaglandin", ignoreCase = true))
            assertFalse(summary.contains("estradiol", ignoreCase = true))
        }

        QuickMoodChip.entries.forEach { chip ->
            PhaseId.entries.forEach { phase ->
                val note = PhysiologyKnowledgeBase.reassuringMoodExplanation(
                    chip = chip,
                    phaseId = phase,
                    onHormonalBirthControl = false
                )
                assertTrue(note.isNotBlank())
                assertFalse(note.contains("pg/mL", ignoreCase = true))
            }
        }
    }

    @Test
    fun `update preferences caches discovered release and throttles seamless background checks`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = com.example.data.update.UpdatePreferences(context)
        prefs.clearCachedUpdate()

        assertTrue(prefs.isCheckDue(nowMs = 10_000L))

        val release = com.example.data.update.AppReleaseInfo(
            versionName = "9.9.9",
            tagName = "v9.9.9",
            apkDownloadUrl = "https://example.com/CycleWise-v9.9.9.apk"
        )
        prefs.saveCheckResult(release, nowMs = 1_000_000L)

        // Immediately after checking, another background check is not due
        assertFalse(prefs.isCheckDue(nowMs = 1_000_000L + 60_000L))
        // After 6+ hours, background check becomes due again
        assertTrue(prefs.isCheckDue(nowMs = 1_000_000L + com.example.data.update.UpdatePreferences.CHECK_INTERVAL_MS))

        val cached = prefs.getCachedAvailableUpdate(currentVersionName = "1.0")
        assertEquals("9.9.9", cached?.versionName)

        // If already on same or newer version, cached update is cleared automatically
        assertNull(prefs.getCachedAvailableUpdate(currentVersionName = "9.9.9"))
    }
}
