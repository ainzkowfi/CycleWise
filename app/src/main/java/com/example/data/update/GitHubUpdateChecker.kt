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

object GitHubUpdateChecker {

    private const val RELEASES_LATEST_URL =
        "https://api.github.com/repos/ainzkowfi/CycleWise/releases/latest"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    /**
     * Checks GitHub Releases for a newer CycleWise APK.
     * Fails silently (returns null) when offline, rate-limited, or if no release matches.
     */
    suspend fun checkForUpdate(
        currentVersionName: String,
        endpointUrl: String = RELEASES_LATEST_URL
    ): AppReleaseInfo? = withContext(Dispatchers.IO) {
        runCatching {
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
                    return@runCatching null
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val release = parseLatestReleaseJson(body) ?: return@runCatching null
                if (isNewerVersion(currentVersionName, release.versionName)) {
                    release
                } else {
                    null
                }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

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
