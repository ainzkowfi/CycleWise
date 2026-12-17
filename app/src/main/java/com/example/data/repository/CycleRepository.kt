package com.example.data.repository

import com.example.data.local.CyclePreferencesRepository
import com.example.data.local.SymptomLogDao
import com.example.data.local.SymptomLogEntity
import com.example.domain.engine.CycleEngine
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.DailyInsight
import com.example.domain.model.HormoneDataPoint
import com.example.domain.model.SimpleDate
import com.example.domain.model.SymptomMatchResult
import kotlinx.coroutines.flow.Flow

class CycleRepository(
    private val prefsRepo: CyclePreferencesRepository,
    private val symptomLogDao: SymptomLogDao
) {
    val configurationFlow: Flow<CycleConfiguration> = prefsRepo.configurationFlow
    val symptomLogsFlow: Flow<List<SymptomLogEntity>> = symptomLogDao.observeAllLogs()

    suspend fun saveConfiguration(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        averageLutealLength: Int
    ) {
        prefsRepo.updateConfiguration(
            lastPeriodStartDate = lastPeriodStartDate,
            averageCycleLength = averageCycleLength,
            averageLutealLength = averageLutealLength
        )
    }

    fun calculateInsightForDate(
        config: CycleConfiguration,
        targetDate: SimpleDate
    ): DailyInsight {
        return CycleEngine.getDailyInsight(
            lastPeriodStartDate = config.lastPeriodStartDate,
            averageCycleLength = config.averageCycleLength,
            averageLutealLength = config.averageLutealLength,
            targetDate = targetDate
        )
    }

    fun calculateInsightForCycleDay(
        config: CycleConfiguration,
        cycleDay: Int
    ): DailyInsight {
        return CycleEngine.getInsightForCycleDay(
            cycleDay = cycleDay,
            config = config
        )
    }

    fun generateHormoneCurve(config: CycleConfiguration): List<HormoneDataPoint> {
        return CycleEngine.generateFullCycleCurve(
            averageCycleLength = config.averageCycleLength,
            averageLutealLength = config.averageLutealLength
        )
    }

    fun matchSymptoms(query: String, insight: DailyInsight): List<SymptomMatchResult> {
        return SymptomMatcher.matchSymptom(query, insight)
    }

    suspend fun logSymptom(
        insight: DailyInsight,
        query: String,
        match: SymptomMatchResult
    ) {
        symptomLogDao.insertLog(
            SymptomLogEntity(
                dateIso = insight.targetDate.toIsoString(),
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
}
