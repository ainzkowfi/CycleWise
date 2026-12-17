package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.DeepPhysiologyAnswer
import com.example.data.ai.PhysiologyAiRepository
import com.example.data.ai.PlaceholderPhysiologyAiRepository
import com.example.data.local.CycleDatabase
import com.example.data.local.CyclePreferencesRepository
import com.example.data.local.SymptomLogEntity
import com.example.data.repository.CycleRepository
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CycleConfiguration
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

enum class AppDestination(val label: String) {
    TODAY("Today"),
    HORMONES("Hormones"),
    SYMPTOMS("Symptoms"),
    CARE("Care")
}

data class VisibleHormones(
    val estrogen: Boolean = true,
    val progesterone: Boolean = true,
    val lh: Boolean = true,
    val fsh: Boolean = true
)

data class CycleUiState(
    val isLoading: Boolean = true,
    val configuration: CycleConfiguration = CycleConfiguration(
        lastPeriodStartDate = SimpleDate.today().plusDays(-13),
        averageCycleLength = 29,
        averageLutealLength = 14
    ),
    val todayCycleDay: Int = 14,
    val selectedCycleDay: Int = 14,
    val isInspectingCustomDay: Boolean = false,
    val dailyInsight: DailyInsight? = null,
    val hormoneCurve: List<HormoneDataPoint> = emptyList(),
    val visibleHormones: VisibleHormones = VisibleHormones(),
    val symptomQuery: String = "",
    val symptomMatches: List<SymptomMatchResult> = emptyList(),
    val symptomLogs: List<SymptomLogEntity> = emptyList(),
    val deepAnswer: DeepPhysiologyAnswer? = null,
    val isAskingDeepQuestion: Boolean = false,
    val showSettingsSheet: Boolean = false
)

class CycleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CycleRepository = CycleRepository(
        prefsRepo = CyclePreferencesRepository(application),
        symptomLogDao = CycleDatabase.getInstance(application).symptomLogDao()
    )

    private val aiRepository: PhysiologyAiRepository = PlaceholderPhysiologyAiRepository()

    private val selectedDayOverride = MutableStateFlow<Int?>(null)
    private val symptomQueryFlow = MutableStateFlow("")
    private val visibleHormonesFlow = MutableStateFlow(VisibleHormones())
    private val deepAnswerFlow = MutableStateFlow<DeepPhysiologyAnswer?>(null)
    private val isAskingDeepFlow = MutableStateFlow(false)
    private val showSettingsFlow = MutableStateFlow(false)

    private val interactionStateFlow = combine(
        selectedDayOverride,
        symptomQueryFlow,
        visibleHormonesFlow,
        deepAnswerFlow,
        isAskingDeepFlow
    ) { dayOverride, query, visible, answer, asking ->
        InteractionSnapshot(dayOverride, query, visible, answer, asking)
    }

    val uiState: StateFlow<CycleUiState> = combine(
        repository.configurationFlow,
        repository.symptomLogsFlow,
        interactionStateFlow,
        showSettingsFlow
    ) { config, logs, interaction, showSettings ->
        val today = SimpleDate.today()
        val todayInsight = repository.calculateInsightForDate(config, today)
        val activeDay = (interaction.dayOverride ?: todayInsight.cycleDay)
            .coerceIn(1, config.averageCycleLength)
        val activeInsight = if (activeDay == todayInsight.cycleDay && interaction.dayOverride == null) {
            todayInsight
        } else {
            repository.calculateInsightForCycleDay(config, activeDay)
        }
        val curve = repository.generateHormoneCurve(config)
        val matches = repository.matchSymptoms(interaction.query, activeInsight)

        CycleUiState(
            isLoading = false,
            configuration = config,
            todayCycleDay = todayInsight.cycleDay,
            selectedCycleDay = activeDay,
            isInspectingCustomDay = interaction.dayOverride != null && interaction.dayOverride != todayInsight.cycleDay,
            dailyInsight = activeInsight,
            hormoneCurve = curve,
            visibleHormones = interaction.visible,
            symptomQuery = interaction.query,
            symptomMatches = matches,
            symptomLogs = logs,
            deepAnswer = interaction.answer,
            isAskingDeepQuestion = interaction.asking,
            showSettingsSheet = showSettings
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

    fun saveCycleConfiguration(
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        averageLutealLength: Int
    ) {
        viewModelScope.launch {
            val safeCycleLen = averageCycleLength.coerceIn(
                CycleEngine.MIN_CYCLE_LENGTH,
                CycleEngine.MAX_CYCLE_LENGTH
            )
            val safeLuteal = averageLutealLength.coerceIn(
                CycleEngine.MIN_LUTEAL_LENGTH,
                CycleEngine.MAX_LUTEAL_LENGTH
            )
            repository.saveConfiguration(lastPeriodStartDate, safeCycleLen, safeLuteal)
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

    fun askDeepQuestion(question: String) {
        val insight = uiState.value.dailyInsight ?: return
        if (question.isBlank()) return
        viewModelScope.launch {
            isAskingDeepFlow.value = true
            deepAnswerFlow.value = aiRepository.askDeepPhysiologyQuestion(question.trim(), insight)
            isAskingDeepFlow.value = false
        }
    }

    fun dismissDeepAnswer() {
        deepAnswerFlow.value = null
    }

    private data class InteractionSnapshot(
        val dayOverride: Int?,
        val query: String,
        val visible: VisibleHormones,
        val answer: DeepPhysiologyAnswer?,
        val asking: Boolean
    )
}
