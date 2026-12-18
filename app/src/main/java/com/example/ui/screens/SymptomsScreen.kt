package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.SymptomCategory
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.knowledge.GlossaryTerm
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.SymptomMatchResult
import com.example.ui.components.CycleMotion
import com.example.ui.components.GlossaryText
import com.example.ui.components.pressScale
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.CycleUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomsScreen(
    uiState: CycleUiState,
    onTermClick: (GlossaryTerm) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    val activeMatches = remember(uiState.symptomMatches) {
        uiState.symptomMatches.filter { it.matchedInCurrentPhase }
    }
    val otherMatches = remember(uiState.symptomMatches) {
        uiState.symptomMatches.filterNot { it.matchedInCurrentPhase }
    }

    var activeExpanded by rememberSaveable { mutableStateOf(true) }
    var otherExpanded by rememberSaveable { mutableStateOf(false) }
    // One symptom open at a time; the first current-phase symptom starts open.
    var expandedSymptomId by remember(insight.phase.id, uiState.symptomQuery) {
        mutableStateOf(activeMatches.firstOrNull()?.symptom?.id)
    }

    // Keep only Active Symptoms revealed by default; auto-reveal matching sections while searching
    LaunchedEffect(uiState.symptomQuery, activeMatches.size, otherMatches.size) {
        if (uiState.symptomQuery.isBlank()) {
            activeExpanded = true
            otherExpanded = false
        } else {
            activeExpanded = activeMatches.isNotEmpty()
            otherExpanded = otherMatches.isNotEmpty()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("symptoms_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(0),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Symptom-to-Cause Guide",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Clear guidance when a searched symptom is NOT part of normal menstruation (e.g., vomiting)
        if (uiState.symptomMatches.isEmpty() && uiState.symptomQuery.isNotBlank()) {
            val notice = SymptomMatcher.nonMenstrualNoticeFor(uiState.symptomQuery)
            if (notice != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .testTag("not_menstrual_symptom_card")
                        .staggeredEntrance(2),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Not part of menstruation",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Text(
                                text = notice.headline,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = notice.explanation,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            HorizontalDivider(thickness = 0.7.dp, color = hairline)

                            Text(
                                text = notice.careAdvice,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Softer general note when the guide has no specific guidance for the search.
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .testTag("general_not_menstrual_notice")
                        .staggeredEntrance(2),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.8.dp, hairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp),
                                tint = phaseColors.accent
                            )
                            Text(
                                text = "Not everything you feel is caused by your cycle. If \"${uiState.symptomQuery.trim()}\" feels sudden, severe, or not part of menstruation as you know it, trust your body and check with a doctor.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Accordion 1: Active Phase Symptoms (Expanded by default)
        if (activeMatches.isNotEmpty()) {
            item {
                SymptomAccordion(
                    title = "Active in ${insight.phase.name}",
                    subtitle = "Common during your current phase",
                    count = activeMatches.size,
                    expanded = activeExpanded,
                    accentColor = phaseColors.accent,
                    hairline = hairline,
                    onToggle = { activeExpanded = !activeExpanded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("active_symptoms_accordion_header")
                        .staggeredEntrance(3)
                ) {
                    activeMatches.forEachIndexed { index, match ->
                        if (index > 0) {
                            HorizontalDivider(thickness = 0.7.dp, color = hairline)
                        }
                        SymptomMatchCard(
                            match = match,
                            hairline = hairline,
                            onTermClick = onTermClick,
                            nested = true,
                            expanded = expandedSymptomId == match.symptom.id,
                            onToggle = {
                                expandedSymptomId =
                                    if (expandedSymptomId == match.symptom.id) null else match.symptom.id
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Accordion 2: Other Cycle Phases (Collapsed by default so logs & chart stay easy to reach)
        if (otherMatches.isNotEmpty()) {
            item {
                SymptomAccordion(
                    title = "Other Cycle Phases",
                    subtitle = "Cross-phase symptom guides",
                    count = otherMatches.size,
                    expanded = otherExpanded,
                    accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    hairline = hairline,
                    onToggle = { otherExpanded = !otherExpanded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("other_symptoms_accordion_header")
                        .staggeredEntrance(4)
                ) {
                    otherMatches.forEachIndexed { index, match ->
                        if (index > 0) {
                            HorizontalDivider(thickness = 0.7.dp, color = hairline)
                        }
                        SymptomMatchCard(
                            match = match,
                            hairline = hairline,
                            onTermClick = onTermClick,
                            nested = true,
                            expanded = expandedSymptomId == match.symptom.id,
                            onToggle = {
                                expandedSymptomId =
                                    if (expandedSymptomId == match.symptom.id) null else match.symptom.id
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun SymptomAccordion(
    title: String,
    subtitle: String,
    count: Int,
    expanded: Boolean,
    accentColor: Color,
    hairline: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(bounded = true),
                        onClick = onToggle
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SymptomMatchCard(
    match: SymptomMatchResult,
    hairline: Color,
    onTermClick: (GlossaryTerm) -> Unit,
    nested: Boolean = false,
    expanded: Boolean = false,
    onToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val phaseColors = phaseColorsFor(match.currentPhaseId)

    Surface(
        modifier = modifier.testTag("symptom_card_${match.symptom.id}"),
        shape = if (nested) RoundedCornerShape(0.dp) else MaterialTheme.shapes.medium,
        color = if (nested) Color.Transparent else MaterialTheme.colorScheme.surface,
        border = if (nested) null else BorderStroke(0.8.dp, hairline)
    ) {
        Column(
            modifier = if (nested) Modifier.padding(vertical = 6.dp) else Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("symptom_card_toggle_${match.symptom.id}"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(phaseColors.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForSymptomCategory(match.symptom.category),
                        contentDescription = null,
                        tint = phaseColors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (match.matchedInCurrentPhase) {
                            "Active in ${match.currentPhaseName}"
                        } else {
                            "Cross-Phase Context"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (match.matchedInCurrentPhase) phaseColors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = match.symptom.symptom,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = match.symptom.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) {
                        "Hide details for ${match.symptom.symptom}"
                    } else {
                        "Show details for ${match.symptom.symptom}"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

            GlossaryText(
                text = match.tailoredExplanation,
                onTermClick = onTermClick,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Why it happens",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                GlossaryText(
                    text = match.biologicalMechanism,
                    onTermClick = onTermClick,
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
                GlossaryText(
                    text = match.actionableReliefTip,
                    onTermClick = onTermClick,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
                }
            }
        }
    }
}

private fun iconForSymptomCategory(category: SymptomCategory): ImageVector = when (category) {
    SymptomCategory.PAIN_PHYSICAL -> Icons.Filled.Healing
    SymptomCategory.DIGESTION -> Icons.Filled.Restaurant
    SymptomCategory.ENERGY_SLEEP -> Icons.Filled.Bedtime
    SymptomCategory.MOOD_COGNITION -> Icons.Filled.Psychology
    SymptomCategory.SKIN_FLUID -> Icons.Filled.Opacity
    SymptomCategory.METABOLISM -> Icons.Filled.Fastfood
}
