package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.CycleEngine
import com.example.domain.model.DailyInsight
import com.example.ui.components.CycleMotion
import com.example.ui.components.PhaseProportionBar
import com.example.ui.components.pressScale
import com.example.ui.theme.HormoneEstradiolColor
import com.example.ui.theme.HormoneLhColor
import com.example.ui.theme.HormoneProgesteroneColor
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.CycleUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    uiState: CycleUiState,
    onSelectDay: (Int) -> Unit,
    onStepDay: (Int) -> Unit,
    onResetToToday: () -> Unit,
    onNavigateToHormones: () -> Unit,
    onNavigateToSymptoms: (String?) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val boundaries = CycleEngine.computeBoundaries(
        averageCycleLength = insight.cycleLength,
        averageLutealLength = insight.lutealLength
    )
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("today_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Editorial Botanical Hero Card with integrated Day Stepper
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .testTag("today_hero_card"),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, hairline)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cycle_botanical_banner),
                        contentDescription = "Botanical cycle phase illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.28f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.48f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = phaseColors.container,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = insight.phase.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = phaseColors.onContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "On-device private calculation",
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "On-Device",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnimatedContent(
                                    targetState = insight.cycleDay,
                                    transitionSpec = {
                                        fadeIn(CycleMotion.snappyTween()) togetherWith
                                            fadeOut(CycleMotion.quickTween())
                                    },
                                    label = "cycle_day_transition"
                                ) { day ->
                                    Text(
                                        text = "Day $day",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("cycle_day_heading")
                                    )
                                }
                                Text(
                                    text = "/ ${insight.cycleLength}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onStepDay(-1) },
                                    modifier = Modifier.testTag("prev_day_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous cycle day"
                                    )
                                }
                                IconButton(
                                    onClick = { onStepDay(1) },
                                    modifier = Modifier.testTag("next_day_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next cycle day"
                                    )
                                }
                            }
                        }

                        Text(
                            text = insight.subPhaseLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = phaseColors.accent
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricPill(
                                icon = Icons.Filled.CalendarMonth,
                                text = "Ovulation ~Day ${insight.predictedOvulationDay}"
                            )
                            MetricPill(
                                icon = Icons.Outlined.Spa,
                                text = "${insight.daysUntilNextPeriod}d to next period"
                            )
                            if (insight.isFertileWindow) {
                                Surface(
                                    color = phaseColors.container,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = phaseColors.onContainer
                                        )
                                        Text(
                                            text = "Fertile Window",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = phaseColors.onContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        PhaseProportionBar(
                            boundaries = boundaries,
                            selectedCycleDay = insight.cycleDay
                        )
                    }
                }
            }
        }

        // 2. Clean Horizontal Benchmark Strip (no heavy outer box)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.isInspectingCustomDay) {
                    AssistChip(
                        onClick = onResetToToday,
                        label = { Text("Today (D${uiState.todayCycleDay})") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.testTag("reset_today_chip")
                    )
                }

                val benchmarkDays = listOf(2, 10, 14, 25).filter { it <= insight.cycleLength }
                benchmarkDays.forEach { day ->
                    val selected = insight.cycleDay == day
                    val chipInteraction = remember { MutableInteractionSource() }
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDay(day) },
                        label = { Text("Day $day") },
                        interactionSource = chipInteraction,
                        shape = RoundedCornerShape(50.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = phaseColors.container,
                            selectedLabelColor = phaseColors.onContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = hairline
                        ),
                        modifier = Modifier
                            .pressScale(chipInteraction)
                            .testTag("benchmark_day_$day")
                    )
                }

                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("adjust_cycle_button")
                ) {
                    Text("${insight.cycleLength}d / ${insight.lutealLength}d")
                }
            }
        }

        // 3. Daily Insight Card
        item {
            DailyInsightCard(
                insight = insight,
                hairline = hairline,
                onNavigateToHormones = onNavigateToHormones,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        // 4. Physiology Snapshot Card
        item {
            PhysiologySnapshotCard(
                insight = insight,
                hairline = hairline,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        // 5. Expected Bodily Reactions Card
        item {
            ExpectedReactionsCard(
                insight = insight,
                hairline = hairline,
                onInspectSymptom = onNavigateToSymptoms,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun MetricPill(icon: ImageVector, text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(50.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DailyInsightCard(
    insight: DailyInsight,
    hairline: Color,
    onNavigateToHormones: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColors = phaseColorsFor(insight.phase.id)

    Surface(
        modifier = modifier.testTag("daily_insight_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, hairline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DAILY INSIGHT",
                    style = MaterialTheme.typography.labelSmall,
                    color = phaseColors.accent
                )
                Text(
                    text = "Days ${insight.phaseDayRange.first}–${insight.phaseDayRange.last}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedContent(
                targetState = insight.headline to insight.warmSummary,
                transitionSpec = {
                    fadeIn(CycleMotion.snappyTween()) togetherWith
                        fadeOut(CycleMotion.quickTween())
                },
                label = "daily_insight_copy"
            ) { (headline, summary) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimatedHormoneBar(
                    label = "Estradiol (E2)",
                    targetValue = insight.hormoneLevels.estrogen,
                    clinicalText = "${insight.clinicalValues.estradiolPgMl} pg/mL",
                    barColor = HormoneEstradiolColor
                )
                AnimatedHormoneBar(
                    label = "Progesterone (P4)",
                    targetValue = insight.hormoneLevels.progesterone,
                    clinicalText = "${insight.clinicalValues.progesteroneNgMl} ng/mL",
                    barColor = HormoneProgesteroneColor
                )
                AnimatedHormoneBar(
                    label = "LH Surge",
                    targetValue = insight.hormoneLevels.lh,
                    clinicalText = "${insight.clinicalValues.lhIuL} IU/L",
                    barColor = HormoneLhColor
                )
            }

            TextButton(
                onClick = onNavigateToHormones,
                modifier = Modifier.testTag("view_hormone_curves_button")
            ) {
                Text("Explore Full Interactive Hormone Curves")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AnimatedHormoneBar(
    label: String,
    targetValue: Float,
    clinicalText: String,
    barColor: Color
) {
    val animatedFraction by animateFloatAsState(
        targetValue = targetValue.coerceIn(0.04f, 1f),
        animationSpec = CycleMotion.barTween(),
        label = label
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = clinicalText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun PhysiologySnapshotCard(
    insight: DailyInsight,
    hairline: Color,
    modifier: Modifier = Modifier
) {
    val state = insight.phase.physiologicalState
    val bbtFormatted = if (state.basalBodyTempShiftC > 0) "+${state.basalBodyTempShiftC}°C" else "${state.basalBodyTempShiftC}°C"
    val kcalFormatted = if (state.metabolismKcalShift > 0) "+${state.metabolismKcalShift} kcal/day" else "Baseline"

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, hairline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "PHYSIOLOGY & NEUROCHEMISTRY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PhysiologyStat(
                    icon = Icons.Filled.Thermostat,
                    label = "Basal Temp",
                    value = bbtFormatted,
                    modifier = Modifier.weight(1f)
                )
                PhysiologyStat(
                    icon = Icons.Filled.Bolt,
                    label = "Metabolism",
                    value = kcalFormatted,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PhysiologyStat(
                    icon = Icons.Filled.Favorite,
                    label = "Insulin Sensitivity",
                    value = state.insulinSensitivity,
                    modifier = Modifier.weight(1f)
                )
                PhysiologyStat(
                    icon = Icons.Filled.Psychology,
                    label = "Brain Messengers",
                    value = state.primaryNeurotransmitters.joinToString(" · "),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PhysiologyStat(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ExpectedReactionsCard(
    insight: DailyInsight,
    hairline: Color,
    onInspectSymptom: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColors = phaseColorsFor(insight.phase.id)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, hairline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "WHAT YOUR BODY MAY BE DOING",
                style = MaterialTheme.typography.labelSmall,
                color = phaseColors.accent
            )

            insight.expectedReactions.forEach { reaction ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(phaseColors.accent)
                    )
                    Text(
                        text = reaction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            AnimatedVisibility(visible = insight.phase.commonSymptoms.isNotEmpty()) {
                TextButton(
                    onClick = { onInspectSymptom(null) },
                    modifier = Modifier.testTag("why_feeling_this_button")
                ) {
                    Text("Noticing a symptom? Check why it happens")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
