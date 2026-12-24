package com.example.data.repository

import com.example.data.local.CyclePreferencesRepository
import com.example.data.local.DailyReminderSettings
import com.example.data.local.DailySignalDao
import com.example.data.local.DailySignalEntity
import com.example.data.local.SymptomLogDao
import com.example.data.local.SymptomLogEntity
import com.example.domain.engine.CycleEngine
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.CervicalFluidType
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CURRENT_WELCOME_SETUP_VERSION
import com.example.domain.model.CycleGoal
import com.example.domain.model.DailyInsight
import com.example.domain.model.HormoneDataPoint
import com.example.domain.model.SimpleDate
import com.example.domain.model.SymptomMatchResult
import kotlinx.coroutines.flow.Flow

class CycleRepository(
    private val prefsRepo: CyclePreferencesRepository,
    private val symptomLogDao: SymptomLogDao,
    private val dailySignalDao: DailySignalDao
) {
    val configurationFlow: Flow<CycleConfiguration> = prefsRepo.configurationFlow
    val dailyReminderFlow: Flow<DailyReminderSettings> = prefsRepo.dailyReminderFlow
    val showChartsFlow: Flow<Boolean> = prefsRepo.showChartsFlow
    val symptomLogsFlow: Flow<List<SymptomLogEntity>> = symptomLogDao.observeAllLogs()
    val dailySignalsFlow: Flow<List<DailySignalEntity>> = dailySignalDao.observeAllSignals()

    suspend fun saveConfiguration(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        typicalPeriodDuration: Int,
        averageLutealLength: Int,
        primaryGoal: CycleGoal,
        onHormonalBirthControl: Boolean,
        markOnboardingComplete: Boolean = true
    ) {
        prefsRepo.updateConfiguration(
            lastPeriodStartDate = lastPeriodStartDate,
            averageCycleLength = averageCycleLength,
            typicalPeriodDuration = typicalPeriodDuration,
            averageLutealLength = averageLutealLength,
            primaryGoal = primaryGoal,
            onHormonalBirthControl = onHormonalBirthControl,
            markOnboardingComplete = markOnboardingComplete
        )
    }

    suspend fun setHormonalBirthControl(enabled: Boolean) {
        prefsRepo.setHormonalBirthControl(enabled)
    }

    suspend fun setOnboardingComplete(completed: Boolean) {
        prefsRepo.setOnboardingComplete(completed)
    }

    /** Records that this install has seen the current guided Welcome Setup. */
    suspend fun markWelcomeSetupSeen() {
        prefsRepo.setWelcomeSetupSeenVersion(CURRENT_WELCOME_SETUP_VERSION)
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        prefsRepo.setDailyReminder(enabled = enabled, hour = hour, minute = minute)
    }

    suspend fun setShowCharts(enabled: Boolean) {
        prefsRepo.setShowCharts(enabled)
    }

    suspend fun updateUserName(name: String) {
        prefsRepo.updateUserName(name)
    }

    suspend fun addPastPeriodStart(date: SimpleDate) {
        prefsRepo.addPastPeriodStart(date)
    }

    suspend fun removePastPeriodStart(date: SimpleDate) {
        prefsRepo.removePastPeriodStart(date)
    }

    suspend fun recordPeriodEnd(endDate: SimpleDate) {
        prefsRepo.recordPeriodEnd(endDate)
    }

    suspend fun addOvulationDate(date: SimpleDate) {
        prefsRepo.addOvulationDate(date)
    }

    suspend fun removeOvulationDate(date: SimpleDate) {
        prefsRepo.removeOvulationDate(date)
    }

    suspend fun restorePeriodStart(
        previousStartDate: SimpleDate,
        previousCycleLength: Int,
        previousHistoryIso: List<String>,
        previousPeriodEndDate: SimpleDate? = null,
        previousPeriodDurations: List<Int> = emptyList(),
        previousLutealLength: Int? = null
    ) {
        prefsRepo.restorePeriodStart(
            previousStartDate = previousStartDate,
            previousCycleLength = previousCycleLength,
            previousHistoryIso = previousHistoryIso,
            previousPeriodEndDate = previousPeriodEndDate,
            previousPeriodDurations = previousPeriodDurations,
            previousLutealLength = previousLutealLength
        )
    }

    fun calculateInsightForDate(
        config: CycleConfiguration,
        targetDate: SimpleDate,
        signals: List<DailySignalEntity> = emptyList()
    ): DailyInsight {
        val cycleDay = CycleEngine.calculateActualCycleDay(
            lastPeriodStartDate = config.lastPeriodStartDate,
            averageCycleLength = config.averageCycleLength,
            targetDate = targetDate
        )
        val (bbt, baseline, fluid) = extractSignalsForDay(cycleDay, targetDate, signals)
        return CycleEngine.getDailyInsight(
            lastPeriodStartDate = config.lastPeriodStartDate,
            averageCycleLength = config.averageCycleLength,
            averageLutealLength = config.averageLutealLength,
            targetDate = targetDate,
            typicalPeriodDuration = config.typicalPeriodDuration,
            primaryGoal = config.primaryGoal,
            onHormonalBirthControl = config.onHormonalBirthControl,
            loggedBbtCelsius = bbt,
            bbtBaselineCelsius = baseline,
            loggedCervicalFluid = fluid,
            bbtHistoryCelsius = bbtHistoryUpTo(targetDate, signals)
        )
    }

    fun calculateInsightForCycleDay(
        config: CycleConfiguration,
        cycleDay: Int,
        signals: List<DailySignalEntity> = emptyList()
    ): DailyInsight {
        val targetDate = config.lastPeriodStartDate.plusDays(cycleDay - 1)
        val (bbt, baseline, fluid) = extractSignalsForDay(cycleDay, targetDate, signals)
        return CycleEngine.getInsightForCycleDay(
            cycleDay = cycleDay,
            config = config,
            loggedBbtCelsius = bbt,
            bbtBaselineCelsius = baseline,
            loggedCervicalFluid = fluid,
            bbtHistoryCelsius = bbtHistoryUpTo(targetDate, signals)
        )
    }

    private fun extractSignalsForDay(
        cycleDay: Int,
        targetDate: SimpleDate,
        signals: List<DailySignalEntity>
    ): Triple<Double?, Double, CervicalFluidType?> {
        val targetIso = targetDate.toIsoString()
        val daySignal = signals.firstOrNull { it.dateIso == targetIso }
        val bbt = daySignal?.bbtCelsius
        val fluid = daySignal?.cervicalFluidName?.let { name ->
            CervicalFluidType.entries.firstOrNull { it.name == name }
        }
        val cycleStartIso = targetDate.plusDays(-(cycleDay - 1)).toIsoString()
        val earlyTemps = signals
            .filter { it.bbtCelsius != null && it.dateIso in cycleStartIso..targetIso }
            .sortedBy { it.dateIso }
            .take(10)
            .mapNotNull { it.bbtCelsius }
        val baseline = if (earlyTemps.isNotEmpty()) earlyTemps.average() else CycleEngine.DEFAULT_BBT_BASELINE_C
        return Triple(bbt, baseline, fluid)
    }

    /** Up to nine most recent BBT readings on or before [targetDate], oldest first. */
    private fun bbtHistoryUpTo(targetDate: SimpleDate, signals: List<DailySignalEntity>): List<Double> {
        val targetIso = targetDate.toIsoString()
        return signals
            .filter { it.bbtCelsius != null && it.dateIso <= targetIso }
            .sortedBy { it.dateIso }
            .distinctBy { it.dateIso }
            .mapNotNull { it.bbtCelsius }
            .takeLast(9)
    }

    fun generateHormoneCurve(config: CycleConfiguration): List<HormoneDataPoint> {
        return CycleEngine.generateFullCycleCurve(
            averageCycleLength = config.averageCycleLength,
            averageLutealLength = config.averageLutealLength,
            typicalPeriodDuration = config.typicalPeriodDuration,
            onHormonalBirthControl = config.onHormonalBirthControl
        )
    }

    fun matchSymptoms(query: String, insight: DailyInsight): List<SymptomMatchResult> {
        return SymptomMatcher.matchSymptom(query, insight)
    }

    suspend fun upsertDailySignal(
        cycleDay: Int,
        dateIso: String,
        bbtCelsius: Double?,
        cervicalFluid: CervicalFluidType?
    ) {
        val key = dateIso
        if (bbtCelsius == null && cervicalFluid == null) {
            dailySignalDao.deleteSignalsForDate(dateIso)
        } else {
            dailySignalDao.replaceSignal(
                DailySignalEntity(
                    cycleDayKey = key,
                    dateIso = dateIso,
                    cycleDay = cycleDay,
                    bbtCelsius = bbtCelsius,
                    cervicalFluidName = cervicalFluid?.name
                )
            )
        }
    }

    suspend fun logSymptom(
        insight: DailyInsight,
        query: String,
        match: SymptomMatchResult
    ) {
        val dateIso = insight.targetDate.toIsoString()
        // Guard against double-logging the same symptom on the same day
        // (e.g. widget quick-log and the app both logging it).
        if (symptomLogDao.logsForDateAndTitle(dateIso, match.symptom.symptom).isNotEmpty()) {
            return
        }
        symptomLogDao.insertLog(
            SymptomLogEntity(
                dateIso = dateIso,
                cycleDay = insight.cycleDay,
                phaseId = insight.phase.id.name,
                subPhaseLabel = insight.subPhaseLabel,
                symptomQuery = query.ifBlank { match.symptom.symptom },
                matchedSymptomTitle = match.symptom.symptom,
                tailoredExplanation = match.tailoredExplanation
            )
        )
    }

    suspend fun deleteSymptomLog(id: Long) {
        symptomLogDao.deleteLogById(id)
    }

    /** Logs (if any) already recorded for [insight]'s date and symptom title. */
    suspend fun symptomLogsForDateAndTitle(insight: DailyInsight, symptomTitle: String): List<SymptomLogEntity> =
        symptomLogDao.logsForDateAndTitle(insight.targetDate.toIsoString(), symptomTitle)

    /**
     * Toggles one symptom for [insight]'s date: removes today's rows when the
     * symptom is already logged, otherwise inserts one. Returns true when the
     * symptom is logged after the call.
     */
    suspend fun toggleSymptomLog(
        insight: DailyInsight,
        query: String,
        match: SymptomMatchResult
    ): Boolean {
        val dateIso = insight.targetDate.toIsoString()
        val existing = symptomLogDao.logsForDateAndTitle(dateIso, match.symptom.symptom)
        return if (existing.isNotEmpty()) {
            symptomLogDao.deleteLogsForDateAndTitle(dateIso, match.symptom.symptom)
            false
        } else {
            logSymptom(insight, query, match)
            true
        }
    }
}
