package com.example.domain.engine

import com.example.data.local.SymptomLogEntity
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate

data class DailySymptomBucket(
    val date: SimpleDate,
    val count: Int,
    val dominantPhaseId: PhaseId?
)

data class SymptomFrequencyItem(
    val symptomTitle: String,
    val count: Int,
    val primaryPhaseId: PhaseId
)

data class Symptom30DaySummary(
    val startDate: SimpleDate,
    val endDate: SimpleDate,
    val totalLoggedCount: Int,
    val activeDaysCount: Int,
    val maxDailyCount: Int,
    val dailyBuckets: List<DailySymptomBucket>,
    val topSymptoms: List<SymptomFrequencyItem>
)

data class PersonalPhaseSymptomPatterns(
    val byPhase: Map<PhaseId, List<SymptomFrequencyItem>> = emptyMap()
) {
    fun forPhase(phaseId: PhaseId): List<SymptomFrequencyItem> = byPhase[phaseId].orEmpty()

    fun countFor(phaseId: PhaseId, symptomTitle: String): Int {
        return byPhase[phaseId]
            ?.firstOrNull { it.symptomTitle == symptomTitle }
            ?.count ?: 0
    }

    fun recurringForPhase(phaseId: PhaseId, minCount: Int = 2): List<SymptomFrequencyItem> {
        return forPhase(phaseId).filter { it.count >= minCount }
    }
}

object SymptomHistoryStats {

    const val WINDOW_DAYS = 30

    fun computeLast30Days(
        logs: List<SymptomLogEntity>,
        today: SimpleDate = SimpleDate.today()
    ): Symptom30DaySummary {
        val startDate = today.plusDays(-(WINDOW_DAYS - 1))
        val startEpoch = startDate.toEpochDay()
        val endEpoch = today.toEpochDay()

        val logsInWindow = logs.mapNotNull { log ->
            val parsedDate = SimpleDate.parseIso(log.dateIso) ?: return@mapNotNull null
            val epoch = parsedDate.toEpochDay()
            if (epoch in startEpoch..endEpoch) parsedDate to log else null
        }

        val logsByEpoch = logsInWindow.groupBy { it.first.toEpochDay() }
        val dailyBuckets = (0 until WINDOW_DAYS).map { offset ->
            val dayDate = startDate.plusDays(offset)
            val entries = logsByEpoch[dayDate.toEpochDay()].orEmpty().map { it.second }
            val dominantPhase = entries
                .groupingBy { parsePhase(it.phaseId) }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
            DailySymptomBucket(
                date = dayDate,
                count = entries.size,
                dominantPhaseId = dominantPhase
            )
        }

        val topSymptoms = logsInWindow
            .map { it.second }
            .groupBy { it.matchedSymptomTitle }
            .map { (title, entries) ->
                val primaryPhase = entries
                    .groupingBy { parsePhase(it.phaseId) }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: PhaseId.MENSTRUAL
                SymptomFrequencyItem(
                    symptomTitle = title,
                    count = entries.size,
                    primaryPhaseId = primaryPhase
                )
            }
            .sortedWith(compareByDescending<SymptomFrequencyItem> { it.count }.thenBy { it.symptomTitle })
            .take(5)

        val maxDaily = dailyBuckets.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
        val activeDays = dailyBuckets.count { it.count > 0 }

        return Symptom30DaySummary(
            startDate = startDate,
            endDate = today,
            totalLoggedCount = logsInWindow.size,
            activeDaysCount = activeDays,
            maxDailyCount = maxDaily,
            dailyBuckets = dailyBuckets,
            topSymptoms = topSymptoms
        )
    }

    /**
     * Groups all logged symptoms by cycle phase so recurring personal patterns
     * can be surfaced directly in each phase.
     */
    fun computePhasePatterns(logs: List<SymptomLogEntity>): PersonalPhaseSymptomPatterns {
        if (logs.isEmpty()) return PersonalPhaseSymptomPatterns()
        val grouped = logs
            .groupBy { parsePhase(it.phaseId) }
            .mapValues { (phaseId, phaseLogs) ->
                phaseLogs
                    .groupBy { it.matchedSymptomTitle }
                    .map { (title, entries) ->
                        SymptomFrequencyItem(
                            symptomTitle = title,
                            count = entries.size,
                            primaryPhaseId = phaseId
                        )
                    }
                    .sortedWith(compareByDescending<SymptomFrequencyItem> { it.count }.thenBy { it.symptomTitle })
            }
        return PersonalPhaseSymptomPatterns(byPhase = grouped)
    }

    private fun parsePhase(raw: String): PhaseId {
        return PhaseId.entries.firstOrNull { it.name == raw } ?: PhaseId.MENSTRUAL
    }
}
