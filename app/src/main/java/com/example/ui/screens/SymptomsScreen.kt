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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.SymptomCategory
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.knowledge.GlossaryTerm
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.SymptomMatchResult
import com.example.ui.components.CycleMotion
import com.example.ui.components.GlossaryText
import com.example.ui.components.pressScale
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.CycleUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymptomsScreen(
    uiState: CycleUiState,
    onQueryChange: (String) -> Unit = {},
    onLogSymptom: (SymptomMatchResult) -> Unit = {},
    onDeleteLog: (Long) -> Unit = {},
    onTermClick: (GlossaryTerm) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val targetDateIso = insight.targetDate.toIsoString()
    val loggedTodayByTitle = remember(uiState.symptomLogs, targetDateIso) {
        uiState.symptomLogs
            .filter { it.dateIso == targetDateIso }
            .associateBy { it.matchedSymptomTitle }
    }

    val currentPhasePatterns = remember(uiState.personalSymptomPatterns, insight.phase.id) {
        uiState.personalSymptomPatterns.forPhase(insight.phase.id)
    }
    val activeMatches = remember(uiState.symptomMatches, uiState.personalSymptomPatterns, uiState.symptomQuery, insight.phase.id) {
        val list = uiState.symptomMatches.filter { it.matchedInCurrentPhase }
        if (uiState.symptomQuery.isBlank()) {
            list.sortedByDescending { uiState.personalSymptomPatterns.countFor(insight.phase.id, it.symptom.symptom) }
        } else {
            list
        }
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Symptom-to-Cause Guide",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = uiState.symptomQuery,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("symptom_search_input"),
                    placeholder = { Text("Search cramps, vomiting, fatigue…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search symptoms"
                        )
                    },
                    trailingIcon = {
                        if (uiState.symptomQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("symptom_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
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
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f))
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
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Not part of menstruation",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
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
                        color = AmberSoft.copy(alpha = 0.68f),
                        border = BorderStroke(0.8.dp, AmberGold.copy(alpha = 0.32f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.art_empty_journal),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = "Not everything you feel is caused by your cycle. If \"${uiState.symptomQuery.trim()}\" feels sudden, severe, or not part of menstruation as you know it, trust your body and check with a doctor.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Clear hint when searched symptoms match CycleWise entries, but NOT for the user's current phase
        if (uiState.symptomQuery.isNotBlank() && activeMatches.isEmpty() && otherMatches.isNotEmpty()) {
            val typicalPhaseNames = otherMatches
                .flatMap { it.symptom.primaryPhases }
                .distinct()
                .joinToString(", ") { it.shortLabel }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("not_current_phase_hint_card")
                        .staggeredEntrance(2),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.62f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.36f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Not typical in ${insight.phase.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "\"${uiState.symptomQuery.trim()}\" isn't usually linked to your current ${insight.phase.name}. Below, it's typically associated with $typicalPhaseNames. If you're experiencing it right now, it may also come from something outside your cycle.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Personal symptom patterns learned from this user's own logs in the current phase
        if (uiState.symptomQuery.isBlank() && currentPhasePatterns.isNotEmpty()) {
            val hasRecurring = currentPhasePatterns.any { it.count >= 2 }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("personal_patterns_card")
                        .staggeredEntrance(2),
                    shape = MaterialTheme.shapes.medium,
                    color = phaseColors.container.copy(alpha = 0.52f),
                    border = BorderStroke(0.8.dp, phaseColors.accent.copy(alpha = 0.28f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.art_motif_leaf_sprig),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(phaseColors.accent),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(78.dp)
                                .alpha(0.22f)
                        )
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (hasRecurring) {
                                        "Your patterns in ${insight.phase.name}"
                                    } else {
                                        "Logged by you in ${insight.phase.name}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = phaseColors.onContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (hasRecurring) {
                                        "Symptoms you've logged repeatedly during this phase."
                                    } else {
                                        "Keep logging across cycles — recurring entries will appear here as personal patterns."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                currentPhasePatterns.take(6).forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = if (item.count >= 2) {
                                            phaseColors.accent.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                        },
                                        border = BorderStroke(
                                            0.7.dp,
                                            phaseColors.accent.copy(alpha = if (item.count >= 2) 0.4f else 0.2f)
                                        )
                                    ) {
                                        Text(
                                            text = "${item.symptomTitle} · ${item.count}×",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (item.count >= 2) phaseColors.onContainer else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (item.count >= 2) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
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
                        val existingLog = loggedTodayByTitle[match.symptom.symptom]
                        val userPhaseCount = uiState.personalSymptomPatterns.countFor(
                            insight.phase.id,
                            match.symptom.symptom
                        )
                        SymptomMatchCard(
                            match = match,
                            hairline = hairline,
                            onTermClick = onTermClick,
                            loggedToday = existingLog != null,
                            userCountInCurrentPhase = userPhaseCount,
                            isTodaySelected = !uiState.isInspectingCustomDay,
                            onToggleLog = {
                                if (existingLog != null) {
                                    onDeleteLog(existingLog.id)
                                } else {
                                    onLogSymptom(match)
                                }
                            },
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
                    subtitle = if (uiState.symptomQuery.isNotBlank()) {
                        "Not typical in ${insight.phase.name} · Linked to other phases"
                    } else {
                        "Cross-phase symptom guides"
                    },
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
                        val existingLog = loggedTodayByTitle[match.symptom.symptom]
                        val userPhaseCount = uiState.personalSymptomPatterns.countFor(
                            insight.phase.id,
                            match.symptom.symptom
                        )
                        SymptomMatchCard(
                            match = match,
                            hairline = hairline,
                            onTermClick = onTermClick,
                            loggedToday = existingLog != null,
                            userCountInCurrentPhase = userPhaseCount,
                            isTodaySelected = !uiState.isInspectingCustomDay,
                            onToggleLog = {
                                if (existingLog != null) {
                                    onDeleteLog(existingLog.id)
                                } else {
                                    onLogSymptom(match)
                                }
                            },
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

        item { Spacer(modifier = Modifier.height(10.dp + com.example.ui.LocalFloatingBottomBarPadding.current)) }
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
    loggedToday: Boolean = false,
    userCountInCurrentPhase: Int = 0,
    isTodaySelected: Boolean = true,
    onToggleLog: () -> Unit = {},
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
                    val typicalPhasesText = remember(match.symptom.primaryPhases) {
                        match.symptom.primaryPhases.joinToString(" & ") { it.shortLabel }
                    }
                    Text(
                        text = if (match.matchedInCurrentPhase) {
                            "Active in ${match.currentPhaseName}"
                        } else {
                            "Not typical in ${match.currentPhaseName} · Usually $typicalPhasesText"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (match.matchedInCurrentPhase) phaseColors.accent else MaterialTheme.colorScheme.tertiary,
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
                    if (userCountInCurrentPhase >= 1) {
                        Text(
                            text = if (userCountInCurrentPhase >= 2) {
                                "Your pattern · logged ${userCountInCurrentPhase}× in this phase"
                            } else {
                                "Logged by you 1× in this phase"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = phaseColors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (loggedToday) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = phaseColors.container
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Logged",
                                tint = phaseColors.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Logged",
                                style = MaterialTheme.typography.labelSmall,
                                color = phaseColors.onContainer
                            )
                        }
                    }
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

            OutlinedButton(
                onClick = onToggleLog,
                shape = RoundedCornerShape(50.dp),
                colors = if (loggedToday) {
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = phaseColors.container.copy(alpha = 0.65f),
                        contentColor = phaseColors.onContainer
                    )
                } else {
                    ButtonDefaults.outlinedButtonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 6.dp)
                    .testTag("log_symptom_${match.symptom.id}")
            ) {
                Icon(
                    imageVector = if (loggedToday) Icons.Filled.Check else Icons.Filled.AddCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        loggedToday && isTodaySelected -> "Logged for Today · Tap to undo"
                        loggedToday -> "Logged · Tap to undo"
                        isTodaySelected -> "Log for Today"
                        else -> "Log for This Day"
                    }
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
