package com.example.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionName: String,
    val tagName: String,
    val apkDownloadUrl: String
)

/**
 * Result of an update check. A failure (offline, rate-limited, timeout) is
 * deliberately distinct from "already up to date" so the UI never tells the
 * user they are on the latest version when the check simply did not complete.
 */
sealed interface UpdateCheckOutcome {
    data class Newer(val release: AppReleaseInfo) : UpdateCheckOutcome
    data object UpToDate : UpdateCheckOutcome
    data class Failed(val reason: String) : UpdateCheckOutcome
}

object GitHubUpdateChecker {

    private const val RELEASES_LATEST_URL =
        "https://api.github.com/repos/ainzkowfi/CycleWise/releases/latest"
    // Generous timeouts for slow mobile networks; the previous 8s values made
    // manual checks fail on imperfect connections.
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 15_000

    /**
     * Checks GitHub Releases for a newer CycleWise APK, reporting *why* a
     * check failed instead of collapsing every failure into null.
     */
    suspend fun checkForUpdateOutcome(
        currentVersionName: String,
        endpointUrl: String = RELEASES_LATEST_URL
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CycleWise-Android")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckOutcome.Failed("HTTP $code")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val release = parseLatestReleaseJson(body)
                    ?: return@withContext UpdateCheckOutcome.Failed("Unexpected response")
                if (isNewerVersion(currentVersionName, release.versionName)) {
                    UpdateCheckOutcome.Newer(release)
                } else {
                    UpdateCheckOutcome.UpToDate
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            UpdateCheckOutcome.Failed(e.javaClass.simpleName)
        }
    }

    /** Convenience wrapper for callers that only care about a newer release. */
    suspend fun checkForUpdate(
        currentVersionName: String,
        endpointUrl: String = RELEASES_LATEST_URL
    ): AppReleaseInfo? =
        (checkForUpdateOutcome(currentVersionName, endpointUrl) as? UpdateCheckOutcome.Newer)?.release

    internal fun parseLatestReleaseJson(jsonText: String): AppReleaseInfo? {
        if (jsonText.isBlank()) return null
        return runCatching {
            val root = JSONObject(jsonText)
            if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
                return null
            }
            val rawTag = root.optString("tag_name", "").trim()
            if (rawTag.isBlank()) return null
            val normalizedVersion = stripLeadingV(rawTag)
            if (normalizedVersion.isBlank()) return null

            val assets = root.optJSONArray("assets") ?: return null
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                if (downloadUrl.isNotBlank() &&
                    (name.endsWith(".apk", ignoreCase = true) ||
                        downloadUrl.endsWith(".apk", ignoreCase = true))
                ) {
                    apkUrl = downloadUrl
                    break
                }
            }
            val finalUrl = apkUrl ?: return null
            AppReleaseInfo(
                versionName = normalizedVersion,
                tagName = rawTag,
                apkDownloadUrl = finalUrl
            )
        }.getOrNull()
    }

    fun stripLeadingV(version: String): String {
        return version.trim().removePrefix("v").removePrefix("V").trim()
    }

    /**
     * Semantic version comparison (e.g., "1.0" vs "v1.0.2" -> true, "1.0.2" vs "1.0.10" -> true).
     */
    fun isNewerVersion(currentVersion: String, latestVersion: String): Boolean {
        val currentParts = parseNumericParts(currentVersion)
        val latestParts = parseNumericParts(latestVersion)
        if (currentParts.isEmpty() || latestParts.isEmpty()) return false

        val maxLen = maxOf(currentParts.size, latestParts.size)
        for (i in 0 until maxLen) {
            val c = currentParts.getOrElse(i) { 0 }
            val l = latestParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    private fun parseNumericParts(version: String): List<Int> {
        val clean = stripLeadingV(version)
            .substringBefore("-")
            .substringBefore("+")
        if (clean.isBlank()) return emptyList()
        return clean.split(".")
            .mapNotNull { segment ->
                segment.takeWhile { it.isDigit() }.toIntOrNull()
            }
    }
}
