package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.CycleDatabase
import com.example.data.local.CyclePreferencesRepository
import com.example.data.local.DailyReminderSettings
import com.example.data.local.DailySignalEntity
import com.example.data.local.SymptomLogEntity
import com.example.data.reminder.DailyReminderScheduler
import com.example.data.repository.CycleRepository
import com.example.data.update.ApkUpdateManager
import com.example.data.update.AppReleaseInfo
import com.example.data.update.BackgroundUpdateScheduler
import com.example.data.update.GitHubUpdateChecker
import com.example.data.update.UpdateCheckOutcome
import com.example.data.update.UpdatePreferences
import com.example.domain.engine.PersonalPhaseSymptomPatterns
import com.example.domain.engine.SymptomHistoryStats
import com.example.domain.engine.SymptomTimingPattern
import com.example.domain.model.CervicalFluidType
import com.example.domain.model.CURRENT_WELCOME_SETUP_VERSION
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.DailyInsight
import com.example.domain.model.HormoneDataPoint
import com.example.domain.model.SimpleDate
import com.example.domain.model.SymptomMatchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class AppDestination(val label: String) {
    TODAY("Today"),
    SYMPTOMS("Symptoms"),
    CARE("Care"),
    HORMONES("Chart")
}

data class VisibleHormones(
    val estrogen: Boolean = true,
    val progesterone: Boolean = true,
    val lh: Boolean = true,
    val fsh: Boolean = true
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    /** The check did not complete (offline, timeout, rate limit). NOT the same as up to date. */
    data object Failed : UpdateState
    data class Available(val release: AppReleaseInfo, val dismissedFromHome: Boolean = false) : UpdateState
    data class Downloading(val release: AppReleaseInfo, val progressPercent: Int) : UpdateState
    data class NeedsInstallPermission(val release: AppReleaseInfo, val apkFile: File) : UpdateState
}

data class CycleUiState(
    val isLoading: Boolean = true,
    val configuration: CycleConfiguration = CycleConfiguration(
        lastPeriodStartDate = SimpleDate.today().plusDays(-13),
        averageCycleLength = 28,
        typicalPeriodDuration = 5,
        averageLutealLength = 14,
        primaryGoal = CycleGoal.UNDERSTANDING_BODY,
        onHormonalBirthControl = false,
        hasCompletedOnboarding = false
    ),
    val todayCycleDay: Int = 14,
    val selectedCycleDay: Int = 14,
    val isInspectingCustomDay: Boolean = false,
    val dailyInsight: DailyInsight? = null,
    val inspectedInsight: DailyInsight? = null,
    val hormoneCurve: List<HormoneDataPoint> = emptyList(),
    val visibleHormones: VisibleHormones = VisibleHormones(),
    val symptomQuery: String = "",
    val symptomMatches: List<SymptomMatchResult> = emptyList(),
    val symptomLogs: List<SymptomLogEntity> = emptyList(),
    val personalSymptomPatterns: PersonalPhaseSymptomPatterns = PersonalPhaseSymptomPatterns(),
    val timingPatterns: List<SymptomTimingPattern> = emptyList(),
    val dailySignals: List<DailySignalEntity> = emptyList(),
    val showSettingsSheet: Boolean = false,
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val updateState: UpdateState = UpdateState.Idle,
    val dailyReminder: DailyReminderSettings = DailyReminderSettings(),
    val showCharts: Boolean = true,
    /** Days past the expected period start with no new period logged (0 = on time). */
    val daysLate: Int = 0,
    /**
     * True for installs that finished the pre-guided setup (or otherwise
     * completed onboarding before ever seeing the guided Welcome Setup):
     * show the one-time awareness card on Today.
     */
    val showWelcomeAwareness: Boolean = false
)

class CycleViewModel(application: Application) : AndroidViewModel(application) {

    private val db = CycleDatabase.getInstance(application)

    private val repository: CycleRepository = CycleRepository(
        prefsRepo = CyclePreferencesRepository(application),
        symptomLogDao = db.symptomLogDao(),
        dailySignalDao = db.dailySignalDao()
    )

    private val apkUpdateManager = ApkUpdateManager(application)
    private val updatePrefs = UpdatePreferences(application)

    private val selectedDayOverride = MutableStateFlow<Int?>(null)
    private val symptomQueryFlow = MutableStateFlow("")
    private val visibleHormonesFlow = MutableStateFlow(VisibleHormones())
    private val showSettingsFlow = MutableStateFlow(false)
    private val updateStateFlow = MutableStateFlow<UpdateState>(UpdateState.Idle)

    // Foreground checks: on every open, and the loop in the UI re-checks
    // every few minutes. The guard only debounces rapid resume flips.
    private val foregroundCheckGuardMs = 60_000L

    init {
        updatePrefs.getCachedAvailableUpdate(BuildConfig.VERSION_NAME)?.let { cached ->
            updateStateFlow.value = UpdateState.Available(cached, dismissedFromHome = false)
        }
        BackgroundUpdateScheduler.schedulePeriodicChecks(application)
        checkForUpdatesIfDue()
    }

    private val interactionStateFlow = combine(
        selectedDayOverride,
        symptomQueryFlow,
        visibleHormonesFlow
    ) { dayOverride, query, visible ->
        InteractionSnapshot(dayOverride, query, visible)
    }

    private data class MetaSnapshot(
        val showSettings: Boolean,
        val updateState: UpdateState,
        val reminder: DailyReminderSettings,
        val showCharts: Boolean
    )

    private val metaStateFlow = combine(
        showSettingsFlow,
        updateStateFlow,
        repository.dailyReminderFlow,
        repository.showChartsFlow
    ) { showSettings, updateState, reminder, showCharts ->
        MetaSnapshot(showSettings, updateState, reminder, showCharts)
    }

    val uiState: StateFlow<CycleUiState> = combine(
        repository.configurationFlow,
        repository.symptomLogsFlow,
        repository.dailySignalsFlow,
        interactionStateFlow,
        metaStateFlow
    ) { config, logs, signals, interaction, meta ->
        val (showSettings, updateState, reminder, showCharts) = meta
        val today = SimpleDate.today()
        val marginDays = config.predictionMarginDays.coerceAtLeast(2)
        val daysLateNow =
            (config.lastPeriodStartDate.daysUntil(today) - config.averageCycleLength - marginDays)
                .coerceAtLeast(0)
        val todayInsight = repository.calculateInsightForDate(config, today, signals)
        val activeDay = (interaction.dayOverride ?: todayInsight.modelCycleDay)
            .coerceIn(1, config.averageCycleLength)
        val inspectedInsight = if (interaction.dayOverride == null) {
            todayInsight
        } else {
            repository.calculateInsightForCycleDay(config, activeDay, signals)
        }
        val curve = repository.generateHormoneCurve(config)
        val matches = repository.matchSymptoms(interaction.query, todayInsight)
        val patterns = SymptomHistoryStats.computePhasePatterns(logs)
        val timingPatterns = SymptomHistoryStats.computeTimingPatterns(
            logs = logs,
            periodStarts = config.pastPeriodStarts + config.lastPeriodStartDate,
            cycleLength = config.averageCycleLength
        )

        CycleUiState(
            isLoading = false,
            configuration = config,
            todayCycleDay = todayInsight.cycleDay,
            selectedCycleDay = activeDay,
            isInspectingCustomDay = interaction.dayOverride != null && interaction.dayOverride != todayInsight.modelCycleDay,
            dailyInsight = todayInsight,
            inspectedInsight = inspectedInsight,
            hormoneCurve = curve,
            visibleHormones = interaction.visible,
            symptomQuery = interaction.query,
            symptomMatches = matches,
            symptomLogs = logs,
            personalSymptomPatterns = patterns,
            timingPatterns = timingPatterns,
            dailySignals = signals,
            showSettingsSheet = showSettings,
            appVersionName = BuildConfig.VERSION_NAME,
            updateState = updateState,
            dailyReminder = reminder,
            showCharts = showCharts,
            // Only call it late once the period is past the expected window,
            // which is wider when the user's cycles vary.
            daysLate = daysLateNow,
            showWelcomeAwareness = config.needsWelcomeAwareness
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CycleUiState()
    )

    fun selectCycleDay(day: Int) {
        val cycleLen = uiState.value.configuration.averageCycleLength
        selectedDayOverride.value = day.coerceIn(1, cycleLen)
    }

    fun stepCycleDay(delta: Int) {
        val current = uiState.value.selectedCycleDay
        val cycleLen = uiState.value.configuration.averageCycleLength
        val next = ((current - 1 + delta + cycleLen) % cycleLen) + 1
        selectedDayOverride.value = next
    }

    fun resetToToday() {
        selectedDayOverride.value = null
    }

    fun updateSymptomQuery(query: String) {
        symptomQueryFlow.value = query
    }

    fun toggleHormoneVisibility(
        estrogen: Boolean? = null,
        progesterone: Boolean? = null,
        lh: Boolean? = null,
        fsh: Boolean? = null
    ) {
        val cur = visibleHormonesFlow.value
        visibleHormonesFlow.value = cur.copy(
            estrogen = estrogen ?: cur.estrogen,
            progesterone = progesterone ?: cur.progesterone,
            lh = lh ?: cur.lh,
            fsh = fsh ?: cur.fsh
        )
    }

    fun logDailyBbt(bbtCelsius: Double?) {
        val insight = uiState.value.dailyInsight ?: return
        viewModelScope.launch {
            repository.upsertDailySignal(
                cycleDay = insight.cycleDay,
                dateIso = insight.targetDate.toIsoString(),
                bbtCelsius = bbtCelsius,
                cervicalFluid = insight.loggedCervicalFluid
            )
        }
    }

    fun logCervicalFluid(fluid: CervicalFluidType?) {
        val insight = uiState.value.dailyInsight ?: return
        viewModelScope.launch {
            repository.upsertDailySignal(
                cycleDay = insight.cycleDay,
                dateIso = insight.targetDate.toIsoString(),
                bbtCelsius = insight.loggedBbtCelsius,
                cervicalFluid = fluid
            )
        }
    }

    fun toggleHormonalBirthControl(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHormonalBirthControl(enabled)
        }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        val appContext = getApplication<Application>()
        val reminder = uiState.value.dailyReminder
        viewModelScope.launch {
            repository.setDailyReminder(enabled, reminder.hour, reminder.minute)
            if (enabled) {
                DailyReminderScheduler.schedule(appContext, reminder.hour, reminder.minute)
            } else {
                DailyReminderScheduler.cancel(appContext)
            }
        }
    }

    fun setDailyReminderTime(hour: Int, minute: Int) {
        val appContext = getApplication<Application>()
        val reminder = uiState.value.dailyReminder
        viewModelScope.launch {
            repository.setDailyReminder(reminder.enabled, hour, minute)
            if (reminder.enabled) {
                DailyReminderScheduler.schedule(appContext, hour, minute)
            }
        }
    }

    fun setShowChartsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowCharts(enabled)
        }
    }

    fun logSymptom(match: SymptomMatchResult) {
        val insight = uiState.value.dailyInsight ?: return
        val query = uiState.value.symptomQuery
        viewModelScope.launch {
            repository.logSymptom(insight, query, match)
        }
    }

    fun deleteSymptomLog(id: Long) {
        viewModelScope.launch {
            repository.deleteSymptomLog(id)
        }
    }

    /**
     * Foreground update check: runs whenever the app opens and on a short
     * periodic loop while in use. The one-minute guard only prevents
     * duplicate checks from rapid resume flips, not normal use.
     */
    fun checkForUpdatesIfDue() {
        if (updatePrefs.isCheckDue(intervalMs = foregroundCheckGuardMs)) {
            checkForUpdates(isManual = false)
        } else if (updateStateFlow.value is UpdateState.Idle) {
            updatePrefs.getCachedAvailableUpdate(BuildConfig.VERSION_NAME)?.let { cached ->
                updateStateFlow.value = UpdateState.Available(cached, dismissedFromHome = false)
            }
        }
    }

    fun checkForUpdates(isManual: Boolean = true) {
        val currentState = updateStateFlow.value
        if (currentState is UpdateState.Downloading || currentState is UpdateState.Checking) return
        viewModelScope.launch {
            if (isManual) {
                updateStateFlow.value = UpdateState.Checking
            }
            when (val outcome = GitHubUpdateChecker.checkForUpdateOutcome(BuildConfig.VERSION_NAME)) {
                is UpdateCheckOutcome.Newer -> {
                    updatePrefs.saveCheckResult(outcome.release)
                    updateStateFlow.value = UpdateState.Available(outcome.release, dismissedFromHome = false)
                }
                UpdateCheckOutcome.UpToDate -> {
                    updatePrefs.saveCheckResult(null)
                    updateStateFlow.value = if (isManual) UpdateState.UpToDate else UpdateState.Idle
                }
                is UpdateCheckOutcome.Failed -> {
                    // A failed check must not clear a cached update, must not
                    // claim "up to date", and must not throttle the next attempt.
                    if (isManual) {
                        updateStateFlow.value = UpdateState.Failed
                    } else {
                        val cached = updatePrefs.getCachedAvailableUpdate(BuildConfig.VERSION_NAME)
                        updateStateFlow.value = if (cached != null) {
                            UpdateState.Available(cached, dismissedFromHome = false)
                        } else {
                            UpdateState.Idle
                        }
                    }
                }
            }
        }
    }

    fun dismissUpdateFromHome() {
        val current = updateStateFlow.value
        if (current is UpdateState.Available) {
            updateStateFlow.value = current.copy(dismissedFromHome = true)
        }
    }

    fun startUpdateDownload(onRequestInstallPermission: (Intent) -> Unit) {
        val release = when (val current = updateStateFlow.value) {
            is UpdateState.Available -> current.release
            is UpdateState.NeedsInstallPermission -> {
                if (apkUpdateManager.canRequestPackageInstalls()) {
                    apkUpdateManager.launchInstaller(current.apkFile)
                    updateStateFlow.value = UpdateState.Available(current.release, dismissedFromHome = true)
                } else {
                    onRequestInstallPermission(apkUpdateManager.buildUnknownSourcesSettingsIntent())
                }
                return
            }
            else -> return
        }

        viewModelScope.launch {
            updateStateFlow.value = UpdateState.Downloading(release, progressPercent = 0)
            val apkFile = apkUpdateManager.downloadApk(release.apkDownloadUrl) { percent ->
                updateStateFlow.value = UpdateState.Downloading(release, progressPercent = percent)
            }
            if (apkFile == null) {
                updateStateFlow.value = UpdateState.Available(release, dismissedFromHome = false)
                return@launch
            }

            if (apkUpdateManager.canRequestPackageInstalls()) {
                apkUpdateManager.launchInstaller(apkFile)
                updateStateFlow.value = UpdateState.Available(release, dismissedFromHome = true)
            } else {
                updateStateFlow.value = UpdateState.NeedsInstallPermission(release, apkFile)
                onRequestInstallPermission(apkUpdateManager.buildUnknownSourcesSettingsIntent())
            }
        }
    }

    fun onInstallPermissionReturned() {
        val current = updateStateFlow.value
        if (current is UpdateState.NeedsInstallPermission && apkUpdateManager.canRequestPackageInstalls()) {
            apkUpdateManager.launchInstaller(current.apkFile)
            updateStateFlow.value = UpdateState.Available(current.release, dismissedFromHome = true)
        }
    }

    fun completeOnboarding(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        typicalPeriodDuration: Int,
        primaryGoal: CycleGoal,
        userName: String = "",
        dailyReminderEnabled: Boolean? = null,
        dailyReminderHour: Int? = null,
        dailyReminderMinute: Int? = null
    ) {
        val appContext = getApplication<Application>()
        viewModelScope.launch {
            val current = uiState.value.configuration
            repository.saveConfiguration(
                lastPeriodStartDate = lastPeriodStartDate,
                averageCycleLength = averageCycleLength,
                typicalPeriodDuration = typicalPeriodDuration,
                averageLutealLength = current.averageLutealLength,
                primaryGoal = primaryGoal,
                onHormonalBirthControl = current.onHormonalBirthControl,
                markOnboardingComplete = true
            )
            repository.updateUserName(userName)
            if (dailyReminderEnabled != null) {
                val existing = uiState.value.dailyReminder
                val hour = dailyReminderHour ?: existing.hour
                val minute = dailyReminderMinute ?: existing.minute
                repository.setDailyReminder(dailyReminderEnabled, hour, minute)
                if (dailyReminderEnabled) {
                    DailyReminderScheduler.schedule(appContext, hour, minute)
                } else {
                    DailyReminderScheduler.cancel(appContext)
                }
            }
            repository.markWelcomeSetupSeen()
            selectedDayOverride.value = null
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            repository.updateUserName(name)
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingComplete(true)
            repository.markWelcomeSetupSeen()
        }
    }

    /**
     * Legacy installs (set up before the guided Welcome Setup existed) get a
     * one-time awareness card on Today instead of silently missing it.
     */
    fun dismissWelcomeAwareness() {
        viewModelScope.launch {
            repository.markWelcomeSetupSeen()
        }
    }

    fun startWelcomeSetupFromAwareness() {
        viewModelScope.launch {
            repository.markWelcomeSetupSeen()
            repository.setOnboardingComplete(false)
        }
    }

    private data class PeriodUndoSnapshot(
        val previousStartDate: SimpleDate,
        val previousCycleLength: Int,
        val previousHistoryIso: List<String>,
        val previousPeriodEndDate: SimpleDate?,
        val previousPeriodDurations: List<Int>,
        val previousLutealLength: Int
    )

    private var lastPeriodUndoSnapshot: PeriodUndoSnapshot? = null

    /**
     * Re-anchors the cycle on a real period start. Predictions wrap forward
     * silently otherwise, which makes phases drift from reality when a
     * period is late.
     */
    fun markPeriodStartedToday() {
        viewModelScope.launch {
            val current = uiState.value.configuration
            val today = SimpleDate.today()
            if (current.lastPeriodStartDate != today) {
                lastPeriodUndoSnapshot = PeriodUndoSnapshot(
                    previousStartDate = current.lastPeriodStartDate,
                    previousCycleLength = current.averageCycleLength,
                    previousHistoryIso = current.pastPeriodStarts.map { it.toIsoString() },
                    previousPeriodEndDate = current.lastPeriodEndDate,
                    previousPeriodDurations = current.recentPeriodDurations,
                    previousLutealLength = current.averageLutealLength
                )
            }
            repository.saveConfiguration(
                lastPeriodStartDate = today,
                averageCycleLength = current.averageCycleLength,
                typicalPeriodDuration = current.typicalPeriodDuration,
                averageLutealLength = current.averageLutealLength,
                primaryGoal = current.primaryGoal,
                onHormonalBirthControl = current.onHormonalBirthControl,
                markOnboardingComplete = true
            )
            selectedDayOverride.value = null
        }
    }

    fun undoMarkPeriodStartedToday() {
        val snapshot = lastPeriodUndoSnapshot ?: return
        lastPeriodUndoSnapshot = null
        viewModelScope.launch {
            repository.restorePeriodStart(
                previousStartDate = snapshot.previousStartDate,
                previousCycleLength = snapshot.previousCycleLength,
                previousHistoryIso = snapshot.previousHistoryIso,
                previousPeriodEndDate = snapshot.previousPeriodEndDate,
                previousPeriodDurations = snapshot.previousPeriodDurations,
                previousLutealLength = snapshot.previousLutealLength
            )
            selectedDayOverride.value = null
        }
    }

    fun markPeriodEndedToday() {
        viewModelScope.launch {
            repository.recordPeriodEnd(SimpleDate.today())
        }
    }

    fun addOvulationDate(date: SimpleDate) {
        viewModelScope.launch {
            repository.addOvulationDate(date)
        }
    }

    fun removeOvulationDate(date: SimpleDate) {
        viewModelScope.launch {
            repository.removeOvulationDate(date)
        }
    }

    fun addPastPeriodStart(date: SimpleDate) {
        viewModelScope.launch {
            repository.addPastPeriodStart(date)
        }
    }

    fun removePastPeriodStart(date: SimpleDate) {
        viewModelScope.launch {
            repository.removePastPeriodStart(date)
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            showSettingsFlow.value = false
            repository.setOnboardingComplete(false)
        }
    }

    fun saveCycleConfiguration(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        typicalPeriodDuration: Int,
        averageLutealLength: Int,
        primaryGoal: CycleGoal,
        onHormonalBirthControl: Boolean
    ) {
        viewModelScope.launch {
            repository.saveConfiguration(
                lastPeriodStartDate = lastPeriodStartDate,
                averageCycleLength = averageCycleLength,
                typicalPeriodDuration = typicalPeriodDuration,
                averageLutealLength = averageLutealLength,
                primaryGoal = primaryGoal,
                onHormonalBirthControl = onHormonalBirthControl,
                markOnboardingComplete = true
            )
            selectedDayOverride.value = null
            showSettingsFlow.value = false
        }
    }

    fun openSettings() {
        showSettingsFlow.value = true
    }

    fun closeSettings() {
        showSettingsFlow.value = false
    }

    private data class InteractionSnapshot(
        val dayOverride: Int?,
        val query: String,
        val visible: VisibleHormones
    )
}
