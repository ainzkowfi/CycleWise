package com.example.domain.engine

import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.domain.model.DailyInsight
import com.example.domain.model.PhaseId
import com.example.domain.model.SubPhaseId
import com.example.domain.model.SymptomEntry
import com.example.domain.model.SymptomMatchResult

data class NonMenstrualSymptomNotice(
    val headline: String,
    val explanation: String,
    val careAdvice: String
)

/**
 * Symptom-to-Cause Lookup & Reverse Matcher.
 * Matches a user-entered or tapped symptom against the physiological knowledge base
 * and flags non-menstrual symptoms (e.g., vomiting, fever) clearly.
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

    private val stopWords = setOf(
        "am", "an", "and", "are", "as", "at", "be", "by", "do", "for",
        "from", "have", "having", "i", "im", "in", "is", "it", "my",
        "of", "on", "or", "so", "that", "the", "to", "up", "with"
    )

    private val vomitingTerms = listOf(
        "vomit", "vomiting", "vomited", "throw up", "throwing up", "threw up", "puke", "puking"
    )

    private val generalNonMenstrualTerms = listOf(
        "fever", "chills", "chest pain", "shortness of breath", "trouble breathing",
        "faint", "fainting", "passing out", "dizzy", "dizziness", "vertigo",
        "food poisoning", "stomach flu", "rash", "hives", "cough", "coughing",
        "sore throat", "earache", "toothache", "burning urination", "uti"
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
            return PhysiologyKnowledgeBase.allSymptoms
                .sortedByDescending { if (currentPhase in it.primaryPhases) 1 else 0 }
                .map { entry -> buildResult(entry, subPhaseId, score = if (currentPhase in entry.primaryPhases) 10 else 1) }
        }

        // Explicitly ensure vomiting and non-menstrual clinical terms are never fuzzy-matched as period symptoms
        if (vomitingTerms.any { normalizedQuery.contains(it) } ||
            generalNonMenstrualTerms.any { normalizedQuery.contains(it) }
        ) {
            return emptyList()
        }

        val tokens = normalizedQuery
            .split(Regex("[\\s,/&]+"))
            .filter { it.length >= 2 && it !in stopWords }

        val scored = PhysiologyKnowledgeBase.allSymptoms.mapNotNull { entry ->
            var score = 0
            val titleLower = entry.symptom.lowercase()
            val causeLower = entry.cause.lowercase()

            if (titleLower.contains(normalizedQuery)) score += 45
            if (entry.keywords.any { it == normalizedQuery }) score += 50
            if (normalizedQuery.length >= 3 && entry.keywords.any { it.contains(normalizedQuery) || normalizedQuery.contains(it) }) {
                score += 30
            }

            for (token in tokens) {
                if (entry.keywords.any { it == token }) score += 25
                else if (token.length >= 3 && entry.keywords.any { it.contains(token) || token.contains(it) }) score += 15
                if (token.length >= 3 && titleLower.contains(token)) score += 12
                if (token.length >= 4 && causeLower.contains(token)) score += 8
            }

            if (score <= 0) return@mapNotNull null

            if (currentPhase in entry.primaryPhases) {
                score += 20
            }

            buildResult(entry, subPhaseId, score)
        }

        return scored.sortedByDescending { it.matchScore }
    }

    /**
     * Returns clear, empathetic guidance when a searched symptom is not part of normal menstruation.
     */
    fun nonMenstrualNoticeFor(query: String): NonMenstrualSymptomNotice {
        val normalized = query.trim().lowercase()
        val displayQuery = query.trim()

        return when {
            vomitingTerms.any { normalized.contains(it) } -> NonMenstrualSymptomNotice(
                headline = "Vomiting is not part of menstruation",
                explanation = "While mild queasiness can occasionally happen early in a period, actual vomiting is not a typical part of menstruation. It may be linked to a stomach virus, food poisoning, a migraine, severe pelvic pain, or another health issue.",
                careAdvice = "Sip small amounts of water or oral rehydration fluids, rest, and check in with a doctor—especially if vomiting lasts more than a day, you can't keep liquids down, or you have fever or severe abdominal pain."
            )
            normalized.contains("fever") || normalized.contains("chills") -> NonMenstrualSymptomNotice(
                headline = "Fever is not part of menstruation",
                explanation = "A noticeable fever or chills is not part of normal menstruation and can point to an infection or another illness happening at the same time as your cycle.",
                careAdvice = "Stay hydrated, monitor your temperature, and reach out to a healthcare provider—especially if you also have unusual discharge, heavy bleeding, or severe pain."
            )
            else -> NonMenstrualSymptomNotice(
                headline = "\"$displayQuery\" is not part of menstruation",
                explanation = "\"$displayQuery\" is not part of normal menstruation or typical menstrual cycle shifts in our physiology guide.",
                careAdvice = "Because this isn't an expected period symptom, pay close attention to how you feel and check in with a doctor or nurse if it feels sudden, severe, or keeps happening."
            )
        }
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
