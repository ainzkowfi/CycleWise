package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.engine.CycleEngine
import com.example.domain.engine.CycleLearning
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.SimpleDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cycleDataStore: DataStore<Preferences> by preferencesDataStore(name = "cyclewise_prefs")

data class DailyReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 9,
    val minute: Int = 0
)

class CyclePreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_PERIOD_START_ISO = stringPreferencesKey("last_period_start_iso")
        val AVERAGE_CYCLE_LENGTH = intPreferencesKey("average_cycle_length")
        val TYPICAL_PERIOD_DURATION = intPreferencesKey("typical_period_duration")
        val AVERAGE_LUTEAL_LENGTH = intPreferencesKey("average_luteal_length")
        val PRIMARY_GOAL = stringPreferencesKey("primary_goal")
        val ON_HORMONAL_BC = booleanPreferencesKey("on_hormonal_bc")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val SHOW_CHARTS = booleanPreferencesKey("show_charts")
        val USER_NAME = stringPreferencesKey("user_name")
        val WELCOME_SETUP_SEEN_VERSION = intPreferencesKey("welcome_setup_seen_version")
        val PERIOD_START_HISTORY = stringPreferencesKey("period_start_history_iso")
    }

    private val defaultLastPeriodStart: SimpleDate
        get() = SimpleDate.today().plusDays(-13)

    val configurationFlow: Flow<CycleConfiguration> = context.cycleDataStore.data.map { prefs ->
        val savedDate = prefs[Keys.LAST_PERIOD_START_ISO]?.let { SimpleDate.parseIso(it) }
            ?: defaultLastPeriodStart
        val cycleLen = (prefs[Keys.AVERAGE_CYCLE_LENGTH] ?: 28)
            .coerceIn(CycleEngine.MIN_CYCLE_LENGTH, CycleEngine.MAX_CYCLE_LENGTH)
        val periodDur = (prefs[Keys.TYPICAL_PERIOD_DURATION] ?: 5)
            .coerceIn(CycleEngine.MIN_PERIOD_DURATION, CycleEngine.MAX_PERIOD_DURATION)
        val lutealLen = (prefs[Keys.AVERAGE_LUTEAL_LENGTH] ?: 14)
            .coerceIn(CycleEngine.MIN_LUTEAL_LENGTH, CycleEngine.MAX_LUTEAL_LENGTH)
        val goal = prefs[Keys.PRIMARY_GOAL]?.let { name ->
            CycleGoal.entries.firstOrNull { it.name == name }
        } ?: CycleGoal.UNDERSTANDING_BODY
        val hormonalBc = prefs[Keys.ON_HORMONAL_BC] ?: false
        val completedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        val userName = prefs[Keys.USER_NAME] ?: ""
        val welcomeSetupSeenVersion = prefs[Keys.WELCOME_SETUP_SEEN_VERSION] ?: 0
        val historyIso = prefs[Keys.PERIOD_START_HISTORY]
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val intervals = CycleLearning.intervals(
            anchorIso = savedDate.toIsoString(),
            historyNewestFirst = historyIso
        )

        CycleConfiguration(
            lastPeriodStartDate = savedDate,
            averageCycleLength = cycleLen,
            typicalPeriodDuration = periodDur,
            averageLutealLength = lutealLen,
            primaryGoal = goal,
            onHormonalBirthControl = hormonalBc,
            userName = userName,
            hasCompletedOnboarding = completedOnboarding,
            welcomeSetupSeenVersion = welcomeSetupSeenVersion,
            pastPeriodStarts = historyIso.mapNotNull(SimpleDate::parseIso),
            recentCycleLengths = intervals
        )
    }

    suspend fun updateConfiguration(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        typicalPeriodDuration: Int,
        averageLutealLength: Int,
        primaryGoal: CycleGoal,
        onHormonalBirthControl: Boolean,
        markOnboardingComplete: Boolean = true
    ) {
        context.cycleDataStore.edit { prefs ->
            // Learn from the real rhythm: when the start date actually moves,
            // the previous start joins the history and the average cycle
            // length follows the observed intervals. A save that keeps the
            // date (slider edits) still respects the manual value.
            val previousStartIso = prefs[Keys.LAST_PERIOD_START_ISO]
            val newStartIso = lastPeriodStartDate.toIsoString()
            var learnedCycleLength: Int? = null
            // Only a forward move is a new cycle. Moving backward is a
            // correction, so the later (mistaken) date must not enter history.
            if (previousStartIso != null && previousStartIso < newStartIso) {
                val history = CycleLearning.withNewStart(
                    historyNewestFirst = prefs[Keys.PERIOD_START_HISTORY]
                        ?.split(',')
                        ?.filter { it.isNotBlank() }
                        ?: emptyList(),
                    previousStartIso = previousStartIso
                )
                prefs[Keys.PERIOD_START_HISTORY] = history.joinToString(",")
                learnedCycleLength = CycleLearning.average(
                    CycleLearning.intervals(anchorIso = newStartIso, historyNewestFirst = history)
                )
            }
            prefs[Keys.LAST_PERIOD_START_ISO] = newStartIso
            prefs[Keys.AVERAGE_CYCLE_LENGTH] = (learnedCycleLength ?: averageCycleLength).coerceIn(
                CycleEngine.MIN_CYCLE_LENGTH,
                CycleEngine.MAX_CYCLE_LENGTH
            )
            prefs[Keys.TYPICAL_PERIOD_DURATION] = typicalPeriodDuration.coerceIn(
                CycleEngine.MIN_PERIOD_DURATION,
                CycleEngine.MAX_PERIOD_DURATION
            )
            prefs[Keys.AVERAGE_LUTEAL_LENGTH] = averageLutealLength.coerceIn(
                CycleEngine.MIN_LUTEAL_LENGTH,
                CycleEngine.MAX_LUTEAL_LENGTH
            )
            prefs[Keys.PRIMARY_GOAL] = primaryGoal.name
            prefs[Keys.ON_HORMONAL_BC] = onHormonalBirthControl
            if (markOnboardingComplete) {
                prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            }
        }
    }

    suspend fun setHormonalBirthControl(enabled: Boolean) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.ON_HORMONAL_BC] = enabled
        }
    }

    suspend fun setOnboardingComplete(completed: Boolean) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun setWelcomeSetupSeenVersion(version: Int) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.WELCOME_SETUP_SEEN_VERSION] = version
        }
    }

    val dailyReminderFlow: Flow<DailyReminderSettings> = context.cycleDataStore.data.map { prefs ->
        DailyReminderSettings(
            enabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
            hour = (prefs[Keys.DAILY_REMINDER_HOUR] ?: 9).coerceIn(0, 23),
            minute = (prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0).coerceIn(0, 59)
        )
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int = 9, minute: Int = 0) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_ENABLED] = enabled
            prefs[Keys.DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    val showChartsFlow: Flow<Boolean> = context.cycleDataStore.data.map { prefs ->
        prefs[Keys.SHOW_CHARTS] ?: false
    }

    suspend fun setShowCharts(enabled: Boolean) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.SHOW_CHARTS] = enabled
        }
    }

    suspend fun updateUserName(name: String) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim()
        }
    }
}
