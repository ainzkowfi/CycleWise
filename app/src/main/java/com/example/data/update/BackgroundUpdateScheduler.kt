package com.example.data.update

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Stores update-check timestamps and cached release metadata discovered during silent
 * foreground or background checks so updates surface seamlessly without extra network hits.
 */
class UpdatePreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun lastCheckEpochMs(): Long = prefs.getLong(KEY_LAST_CHECK_MS, 0L)

    fun isCheckDue(
        nowMs: Long = System.currentTimeMillis(),
        intervalMs: Long = CHECK_INTERVAL_MS
    ): Boolean {
        val last = lastCheckEpochMs()
        if (last <= 0L) return true
        return (nowMs - last) >= intervalMs
    }

    fun getCachedAvailableUpdate(currentVersionName: String): AppReleaseInfo? {
        val version = prefs.getString(KEY_CACHED_VERSION, null) ?: return null
        val tag = prefs.getString(KEY_CACHED_TAG, null) ?: return null
        val url = prefs.getString(KEY_CACHED_URL, null) ?: return null
        if (!GitHubUpdateChecker.isNewerVersion(currentVersionName, version)) {
            clearCachedUpdate()
            return null
        }
        return AppReleaseInfo(
            versionName = version,
            tagName = tag,
            apkDownloadUrl = url
        )
    }

    fun saveCheckResult(release: AppReleaseInfo?, nowMs: Long = System.currentTimeMillis()) {
        val editor = prefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs)
        if (release != null) {
            editor.putString(KEY_CACHED_VERSION, release.versionName)
                .putString(KEY_CACHED_TAG, release.tagName)
                .putString(KEY_CACHED_URL, release.apkDownloadUrl)
        } else {
            editor.remove(KEY_CACHED_VERSION)
                .remove(KEY_CACHED_TAG)
                .remove(KEY_CACHED_URL)
        }
        editor.apply()
    }

    fun clearCachedUpdate() {
        prefs.edit()
            .remove(KEY_CACHED_VERSION)
            .remove(KEY_CACHED_TAG)
            .remove(KEY_CACHED_URL)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cyclewise_update_prefs"
        private const val KEY_LAST_CHECK_MS = "last_check_epoch_ms"
        private const val KEY_CACHED_VERSION = "cached_version_name"
        private const val KEY_CACHED_TAG = "cached_tag_name"
        private const val KEY_CACHED_URL = "cached_apk_url"
        const val CHECK_INTERVAL_MS: Long = 6L * 60L * 60L * 1000L // 6 hours
    }
}

object BackgroundUpdateScheduler {

    private const val UPDATE_CHECK_JOB_ID = 4072

    fun schedulePeriodicChecks(context: Context) {
        runCatching {
            val appContext = context.applicationContext
            val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return
            if (scheduler.getPendingJob(UPDATE_CHECK_JOB_ID) != null) return

            val component = ComponentName(appContext, UpdateCheckJobService::class.java)
            val jobInfo = JobInfo.Builder(UPDATE_CHECK_JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(UpdatePreferences.CHECK_INTERVAL_MS)
                .setPersisted(false)
                .build()
            scheduler.schedule(jobInfo)
        }
    }
}

class UpdateCheckJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob = serviceScope.launch {
            var shouldReschedule = false
            try {
                // Only persist completed checks. A failed check leaves any
                // previously cached update and the last-check time untouched.
                when (val outcome = GitHubUpdateChecker.checkForUpdateOutcome(BuildConfig.VERSION_NAME)) {
                    is UpdateCheckOutcome.Newer ->
                        UpdatePreferences(applicationContext).saveCheckResult(outcome.release)
                    UpdateCheckOutcome.UpToDate ->
                        UpdatePreferences(applicationContext).saveCheckResult(null)
                    is UpdateCheckOutcome.Failed -> Unit
                }
            } catch (_: Exception) {
                shouldReschedule = false
            } finally {
                jobFinished(params, shouldReschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
