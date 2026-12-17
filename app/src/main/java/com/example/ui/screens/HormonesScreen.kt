package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.HormoneCurveCanvas
import com.example.ui.theme.HormoneEstradiolColor
import com.example.ui.theme.HormoneFshColor
import com.example.ui.theme.HormoneLhColor
import com.example.ui.theme.HormoneProgesteroneColor
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.CycleUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HormonesScreen(
    uiState: CycleUiState,
    onSelectDay: (Int) -> Unit,
    onToggleHormone: (estrogen: Boolean?, progesterone: Boolean?, lh: Boolean?, fsh: Boolean?) -> Unit,
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val visible = uiState.visibleHormones
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("hormones_lazy_list"),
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
                    text = "Dynamic Hormone Curves",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Scaled to your ${insight.cycleLength}-day cycle with ovulation ~Day ${insight.predictedOvulationDay}. Drag across the chart to inspect any day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Interactive Chart Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, hairline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Day ${insight.cycleDay} · ${insight.phase.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = insight.subPhaseLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = phaseColors.accent
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HormoneToggleChip(
                            label = "E2",
                            color = HormoneEstradiolColor,
                            selected = visible.estrogen,
                            onClick = { onToggleHormone(!visible.estrogen, null, null, null) },
                            tag = "toggle_estrogen_chip"
                        )
                        HormoneToggleChip(
                            label = "P4",
                            color = HormoneProgesteroneColor,
                            selected = visible.progesterone,
                            onClick = { onToggleHormone(null, !visible.progesterone, null, null) },
                            tag = "toggle_progesterone_chip"
                        )
                        HormoneToggleChip(
                            label = "LH",
                            color = HormoneLhColor,
                            selected = visible.lh,
                            onClick = { onToggleHormone(null, null, !visible.lh, null) },
                            tag = "toggle_lh_chip"
                        )
                        HormoneToggleChip(
                            label = "FSH",
                            color = HormoneFshColor,
                            selected = visible.fsh,
                            onClick = { onToggleHormone(null, null, null, !visible.fsh) },
                            tag = "toggle_fsh_chip"
                        )
                    }

                    HormoneCurveCanvas(
                        curve = uiState.hormoneCurve,
                        selectedCycleDay = insight.cycleDay,
                        predictedOvulationDay = insight.predictedOvulationDay,
                        visibleHormones = visible,
                        onSelectCycleDay = onSelectDay
                    )

                    Slider(
                        value = insight.cycleDay.toFloat(),
                        onValueChange = { onSelectDay(it.roundToInt()) },
                        valueRange = 1f..insight.cycleLength.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = phaseColors.accent,
                            activeTrackColor = phaseColors.accent
                        ),
                        modifier = Modifier.testTag("cycle_day_slider")
                    )
                }
            }
        }

        // Clinical Readout Grid (Hairline editorial separation instead of nested gray boxes)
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "ESTIMATED SERUM & PHASE STATE · DAY ${insight.cycleDay}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HormoneReadoutStat(
                            name = "Estradiol (E2)",
                            clinicalValue = "~${insight.clinicalValues.estradiolPgMl} pg/mL",
                            status = insight.phase.hormones.estrogen,
                            normalized = insight.hormoneLevels.estrogen,
                            accent = HormoneEstradiolColor,
                            modifier = Modifier.weight(1f)
                        )
                        HormoneReadoutStat(
                            name = "Progesterone (P4)",
                            clinicalValue = "~${insight.clinicalValues.progesteroneNgMl} ng/mL",
                            status = insight.phase.hormones.progesterone,
                            normalized = insight.hormoneLevels.progesterone,
                            accent = HormoneProgesteroneColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(thickness = 0.7.dp, color = hairline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HormoneReadoutStat(
                            name = "Luteinizing (LH)",
                            clinicalValue = "~${insight.clinicalValues.lhIuL} IU/L",
                            status = insight.phase.hormones.lh,
                            normalized = insight.hormoneLevels.lh,
                            accent = HormoneLhColor,
                            modifier = Modifier.weight(1f)
                        )
                        HormoneReadoutStat(
                            name = "Follicle-Stim. (FSH)",
                            clinicalValue = "~${insight.clinicalValues.fshIuL} IU/L",
                            status = insight.phase.hormones.fsh,
                            normalized = insight.hormoneLevels.fsh,
                            accent = HormoneFshColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    insight.phase.hormones.prostaglandins?.let { pg ->
                        HorizontalDivider(thickness = 0.7.dp, color = hairline)
                        Text(
                            text = "Local Tissue Messengers: Prostaglandins ($pg)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    insight.phase.hormones.testosterone?.let { t ->
                        HorizontalDivider(thickness = 0.7.dp, color = hairline)
                        Text(
                            text = "Androgen Note: Testosterone ($t)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun HormoneToggleChip(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(50.dp),
        leadingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = color
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.45f))
                )
            }
        },
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color.copy(alpha = 0.14f),
            selectedLabelColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun HormoneReadoutStat(
    name: String,
    clinicalValue: String,
    status: String,
    normalized: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = clinicalValue,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${(normalized * 100).roundToInt()}% relative",
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}
