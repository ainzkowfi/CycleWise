package com.example.domain.engine

import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.domain.model.DailyInsight
import com.example.domain.model.PhaseId
import com.example.domain.model.SubPhaseId
import com.example.domain.model.SymptomEntry
import com.example.domain.model.SymptomMatchResult

/**
 * Offline-first Symptom-to-Cause Lookup & Reverse Matcher.
 * Matches a user-entered or tapped symptom against the physiological knowledge base
 * and returns a phase-tailored hormonal explanation for her exact cycle phase.
 */
object SymptomMatcher {

    val quickSymptomChips: List<String> = listOf(
        "Bloating",
        "Cramps",
        "Cravings",
        "Fatigue",
        "Irritability / Anxiety",
        "Vivid Dreams",
        "Breast Tenderness",
        "High Focus",
        "Cervical Fluid",
        "Pelvic Twinge",
        "Loose Bowels",
        "Headache"
    )

    fun matchSymptom(
        query: String,
        insight: DailyInsight
    ): List<SymptomMatchResult> {
        return matchSymptom(
            query = query,
            subPhaseId = insight.subPhaseId
        )
    }

    fun matchSymptom(
        query: String,
        subPhaseId: SubPhaseId
    ): List<SymptomMatchResult> {
        val normalizedQuery = query.trim().lowercase()
        val currentPhase = subPhaseId.parentPhase

        if (normalizedQuery.isEmpty()) {
            // Return symptoms ordered with current phase first
            return PhysiologyKnowledgeBase.allSymptoms
                .sortedByDescending { if (currentPhase in it.primaryPhases) 1 else 0 }
                .map { entry -> buildResult(entry, subPhaseId, score = if (currentPhase in entry.primaryPhases) 10 else 1) }
        }

        val tokens = normalizedQuery
            .split(Regex("[\\s,/&]+"))
            .filter { it.length >= 2 }

        val scored = PhysiologyKnowledgeBase.allSymptoms.mapNotNull { entry ->
            var score = 0
            val titleLower = entry.symptom.lowercase()
            val causeLower = entry.cause.lowercase()

            // Direct phrase hit on keywords or symptom title
            if (titleLower.contains(normalizedQuery)) score += 45
            if (entry.keywords.any { it == normalizedQuery }) score += 50
            if (entry.keywords.any { it.contains(normalizedQuery) || normalizedQuery.contains(it) }) score += 30

            // Token-level matches
            for (token in tokens) {
                if (entry.keywords.any { it == token }) score += 25
                else if (entry.keywords.any { it.contains(token) || token.contains(it) }) score += 15
                if (titleLower.contains(token)) score += 12
                if (causeLower.contains(token)) score += 8
            }

            if (score <= 0) return@mapNotNull null

            // Boost score when the symptom naturally aligns with her current phase
            if (currentPhase in entry.primaryPhases) {
                score += 20
            }

            buildResult(entry, subPhaseId, score)
        }

        return scored.sortedByDescending { it.matchScore }
    }

    private fun buildResult(
        entry: SymptomEntry,
        subPhaseId: SubPhaseId,
        score: Int
    ): SymptomMatchResult {
        val currentPhase = subPhaseId.parentPhase
        val isCurrentPhase = currentPhase in entry.primaryPhases
        val tailoredExplanation = PhysiologyKnowledgeBase.contextualizeSymptom(entry, subPhaseId)
        val mechanism = when {
            isCurrentPhase -> entry.cause
            else -> "${entry.cause} (In your ${currentPhase.displayName}, this also interacts with your current hormone backdrop.)"
        }

        return SymptomMatchResult(
            symptom = entry,
            matchedInCurrentPhase = isCurrentPhase,
            currentPhaseId = currentPhase,
            currentPhaseName = currentPhase.displayName,
            tailoredExplanation = tailoredExplanation,
            biologicalMechanism = mechanism,
            actionableReliefTip = entry.selfCareTip,
            matchScore = score
        )
    }

    fun symptomsForPhase(phaseId: PhaseId): List<SymptomEntry> {
        return PhysiologyKnowledgeBase.allSymptoms.filter { phaseId in it.primaryPhases }
    }
}
