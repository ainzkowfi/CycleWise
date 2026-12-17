package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SymptomLogEntity
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.SymptomMatchResult
import com.example.ui.components.CycleMotion
import com.example.ui.components.pressScale
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.CycleUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomsScreen(
    uiState: CycleUiState,
    onQueryChange: (String) -> Unit,
    onLogSymptom: (SymptomMatchResult) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onAskDeepQuestion: (String) -> Unit,
    onDismissDeepAnswer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    var deepQuestionInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Symptom-to-Cause Guide",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tailored to Day ${insight.cycleDay} (${insight.subPhaseLabel}). Search or tap how you feel for a clear hormonal explanation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Pill Search Input + Quick Chips
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.symptomQuery,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("symptom_search_input"),
                    placeholder = { Text("Search how you feel (e.g., bloating, fatigue)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search symptoms"
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = uiState.symptomQuery.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("clear_symptom_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SymptomMatcher.quickSymptomChips.forEach { chipLabel ->
                        val isSelected = uiState.symptomQuery.equals(chipLabel, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) onQueryChange("") else onQueryChange(chipLabel)
                            },
                            label = { Text(chipLabel) },
                            shape = RoundedCornerShape(50.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = phaseColors.container,
                                selectedLabelColor = phaseColors.onContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = hairline
                            ),
                            modifier = Modifier.testTag("symptom_chip_${chipLabel.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        if (uiState.symptomMatches.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, hairline)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No exact match for \"${uiState.symptomQuery}\"",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Try simpler keywords like bloating, cramps, cravings, fatigue, anxiety, or dreams.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(
            items = uiState.symptomMatches,
            key = { it.symptom.id }
        ) { match ->
            SymptomMatchCard(
                match = match,
                hairline = hairline,
                onLog = { onLogSymptom(match) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        // Optional Deep Physiology Q&A (Placeholder when Firebase declined)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .testTag("deep_qa_card"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, hairline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Ask a Complex Physiology Question",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(15.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Cloud AI Q&A requires Firebase AI Logic (currently disabled). Questions return a sample local response from the offline knowledge base.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = deepQuestionInput,
                        onValueChange = { deepQuestionInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deep_qa_input"),
                        placeholder = { Text("Ask why two symptoms overlap on Day ${insight.cycleDay}...") },
                        minLines = 2,
                        shape = MaterialTheme.shapes.small
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { onAskDeepQuestion(deepQuestionInput) },
                            enabled = deepQuestionInput.isNotBlank() && !uiState.isAskingDeepQuestion,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.testTag("ask_deep_qa_button")
                        ) {
                            Text("Preview Sample Answer")
                        }
                    }

                    AnimatedVisibility(visible = uiState.deepAnswer != null) {
                        uiState.deepAnswer?.let { answer ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(thickness = 0.7.dp, color = hairline)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = answer.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    IconButton(onClick = onDismissDeepAnswer) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Dismiss sample answer"
                                        )
                                    }
                                }
                                Text(
                                    text = answer.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = answer.notice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.symptomLogs.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT ON-DEVICE SYMPTOM LOGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(top = 4.dp)
                )
            }

            items(
                items = uiState.symptomLogs,
                key = { it.id }
            ) { log ->
                SymptomLogHistoryCard(
                    log = log,
                    hairline = hairline,
                    onDelete = { onDeleteLog(log.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun SymptomMatchCard(
    match: SymptomMatchResult,
    hairline: Color,
    onLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColors = phaseColorsFor(match.currentPhaseId)
    var justLogged by remember(match.symptom.id) { mutableStateOf(false) }

    LaunchedEffect(justLogged) {
        if (justLogged) {
            delay(1800)
            justLogged = false
        }
    }

    Surface(
        modifier = modifier.testTag("symptom_card_${match.symptom.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, hairline)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (match.matchedInCurrentPhase) phaseColors.accent
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                    Text(
                        text = if (match.matchedInCurrentPhase) {
                            "Active in ${match.currentPhaseName}"
                        } else {
                            "Cross-Phase Context"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (match.matchedInCurrentPhase) phaseColors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = match.symptom.category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = match.symptom.symptom,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = match.tailoredExplanation,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "WHY IT HAPPENS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = match.biologicalMechanism,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(17.dp),
                    tint = phaseColors.accent
                )
                Text(
                    text = match.actionableReliefTip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            val logInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = {
                    justLogged = true
                    onLog()
                },
                interactionSource = logInteraction,
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .pressScale(logInteraction)
                    .testTag("log_symptom_${match.symptom.id}")
            ) {
                AnimatedContent(
                    targetState = justLogged,
                    transitionSpec = {
                        fadeIn(CycleMotion.snappyTween()) togetherWith
                            fadeOut(CycleMotion.quickTween())
                    },
                    label = "log_button_state"
                ) { logged ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (logged) Icons.Filled.Check else Icons.Filled.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (logged) "Logged for Today" else "Log for Today")
                    }
                }
            }
        }
    }
}

@Composable
private fun SymptomLogHistoryCard(
    log: SymptomLogEntity,
    hairline: Color,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Day ${log.cycleDay} · ${log.dateIso}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = log.matchedSymptomTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = log.subPhaseLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_log_${log.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete symptom log"
                )
            }
        }
    }
}
