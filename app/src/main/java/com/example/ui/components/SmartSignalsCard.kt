package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CervicalFluidType
import com.example.domain.model.DailyInsight
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartSignalsCard(
    insight: DailyInsight,
    hairline: Color,
    onLogBbt: (Double?) -> Unit,
    onLogCervicalFluid: (CervicalFluidType?) -> Unit,
    onToggleHormonalBc: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentBbt = insight.loggedBbtCelsius
    val currentFluid = insight.loggedCervicalFluid

    Surface(
        modifier = modifier.testTag("smart_signals_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, hairline)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "OPTIONAL SMART SIGNALS · DEEPER ACCURACY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Log extra cues whenever you want—none are required on Day 1.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Basal Body Temperature (BBT)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Thermostat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Morning BBT (Day ${insight.cycleDay})",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    if (currentBbt != null) {
                        TextButton(
                            onClick = { onLogBbt(null) },
                            modifier = Modifier.testTag("bbt_clear_button")
                        ) {
                            Text("Clear")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val base = currentBbt ?: CycleEngine.DEFAULT_BBT_BASELINE_C
                                val next = ((base - 0.1) * 10.0).roundToInt() / 10.0
                                onLogBbt(next.coerceIn(35.0, 38.5))
                            },
                            modifier = Modifier.testTag("bbt_minus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Decrease basal body temperature"
                            )
                        }

                        Text(
                            text = currentBbt?.let { String.format("%.1f°C", it) } ?: "Not logged",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("bbt_value_text")
                        )

                        IconButton(
                            onClick = {
                                val base = currentBbt ?: CycleEngine.DEFAULT_BBT_BASELINE_C
                                val next = ((base + 0.1) * 10.0).roundToInt() / 10.0
                                onLogBbt(next.coerceIn(35.0, 38.5))
                            },
                            modifier = Modifier.testTag("bbt_plus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Increase basal body temperature"
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onLogBbt(36.3) },
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.testTag("bbt_preset_low")
                        ) {
                            Text("36.3°", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { onLogBbt(36.7) },
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.testTag("bbt_preset_high")
                        ) {
                            Text("36.7°", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                AnimatedVisibility(visible = insight.bbtConfirmedOvulation) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bbt_confirmed_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Thermal shift (+0.3°C+) detected — confirms ovulation occurred.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (insight.onHormonalBirthControl) {
                    Text(
                        text = "Note: Hormonal birth control keeps temperature steady without a natural ovulatory shift.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            // 2. Cervical Fluid / Discharge (1-tap selector)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Opacity,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Cervical Fluid (1-Tap)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CervicalFluidType.entries.forEach { fluid ->
                        val selected = currentFluid == fluid
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onLogCervicalFluid(if (selected) null else fluid)
                            },
                            label = { Text(fluid.label) },
                            shape = RoundedCornerShape(50.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("fluid_chip_${fluid.name.lowercase()}")
                        )
                    }
                }

                AnimatedVisibility(visible = currentFluid != null) {
                    currentFluid?.let { fluid ->
                        Text(
                            text = if (insight.onHormonalBirthControl) {
                                "${fluid.label} logged · On hormonal BC, cervical mucus usually stays thickened rather than signaling ovulation."
                            } else {
                                "${fluid.label}: ${fluid.hormoneCue}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("fluid_cue_text")
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            // 3. Hormonal Birth Control Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Hormonal Birth Control",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Suppresses natural ovulation & flattens endogenous hormone surges so daily copy matches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Switch(
                    checked = insight.onHormonalBirthControl,
                    onCheckedChange = onToggleHormonalBc,
                    modifier = Modifier.testTag("hormonal_bc_switch")
                )
            }
        }
    }
}
