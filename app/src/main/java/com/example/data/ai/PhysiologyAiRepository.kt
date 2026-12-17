package com.example.data.ai

import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.DailyInsight

/**
 * Abstraction for optional deep physiology Q&A.
 * Because Firebase setup was declined, this interface is backed by a transparent
 * offline placeholder implementation that requires zero network calls.
 */
interface PhysiologyAiRepository {
    val isCloudAiEnabled: Boolean
    suspend fun askDeepPhysiologyQuestion(
        question: String,
        insight: DailyInsight
    ): DeepPhysiologyAnswer
}

data class DeepPhysiologyAnswer(
    val title: String,
    val body: String,
    val isPlaceholder: Boolean,
    val notice: String
)

class PlaceholderPhysiologyAiRepository : PhysiologyAiRepository {
    override val isCloudAiEnabled: Boolean = false

    override suspend fun askDeepPhysiologyQuestion(
        question: String,
        insight: DailyInsight
    ): DeepPhysiologyAnswer {
        val localMatches = SymptomMatcher.matchSymptom(question, insight)
        val topMatch = localMatches.firstOrNull()

        val offlineContext = if (topMatch != null) {
            "Sample Local Match (${topMatch.symptom.symptom}): ${topMatch.tailoredExplanation}\n\n" +
                "Mechanism: ${topMatch.biologicalMechanism}\n\n" +
                "Gentle Relief: ${topMatch.actionableReliefTip}"
        } else {
            "Sample Cycle Guidance for Day ${insight.cycleDay} (${insight.subPhaseLabel}):\n" +
                "${insight.warmSummary}\n\n" +
                "Today's hormones sit around Estradiol ~${insight.clinicalValues.estradiolPgMl} pg/mL, " +
                "Progesterone ~${insight.clinicalValues.progesteroneNgMl} ng/mL, and LH ~${insight.clinicalValues.lhIuL} IU/L."
        }

        return DeepPhysiologyAnswer(
            title = "Sample Offline Physiology Response",
            body = offlineContext,
            isPlaceholder = true,
            notice = "Deep cloud AI Q&A requires Firebase AI Logic. Enable Firebase to ask open-ended questions with Gemini; all cycle calculations and symptom lookups above continue running 100% offline."
        )
    }
}
