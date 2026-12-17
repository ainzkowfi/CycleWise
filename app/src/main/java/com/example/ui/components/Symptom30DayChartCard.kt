package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.Symptom30DaySummary
import com.example.domain.model.PhaseId
import com.example.ui.theme.phaseColorsFor

@Composable
fun Symptom30DayChartCard(
    summary: Symptom30DaySummary,
    activePhaseId: PhaseId,
    hairline: Color,
    modifier: Modifier = Modifier
) {
    val activePhaseColors = phaseColorsFor(activePhaseId)
    val menstrualColor = phaseColorsFor(PhaseId.MENSTRUAL).accent
    val follicularColor = phaseColorsFor(PhaseId.FOLLICULAR).accent
    val ovulatoryColor = phaseColorsFor(PhaseId.OVULATORY).accent
    val lutealColor = phaseColorsFor(PhaseId.LUTEAL).accent
    val emptySlotColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Surface(
        modifier = modifier.testTag("symptom_30_day_chart_card"),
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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "LAST 30 DAYS · SYMPTOM PATTERN",
                        style = MaterialTheme.typography.labelSmall,
                        color = activePhaseColors.accent
                    )
                    Text(
                        text = if (summary.totalLoggedCount == 0) {
                            "No symptoms logged yet"
                        } else {
                            val dayWord = if (summary.activeDaysCount == 1) "day" else "days"
                            "${summary.totalLoggedCount} logged across ${summary.activeDaysCount} $dayWord"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 30-day bar timeline Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .testTag("symptom_30_day_canvas")
            ) {
                val buckets = summary.dailyBuckets
                if (buckets.isEmpty()) return@Canvas

                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val slotWidth = size.width / buckets.size.toFloat()
                val barWidth = (slotWidth * 0.58f).coerceAtLeast(3.dp.toPx())
                val corner = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)

                // Baseline hairline
                drawLine(
                    color = gridColor,
                    start = Offset(0f, topPad + plotHeight),
                    end = Offset(size.width, topPad + plotHeight),
                    strokeWidth = 0.8.dp.toPx()
                )

                // Midline guide when data exists
                if (summary.totalLoggedCount > 0) {
                    drawLine(
                        color = gridColor.copy(alpha = 0.35f),
                        start = Offset(0f, topPad + plotHeight * 0.5f),
                        end = Offset(size.width, topPad + plotHeight * 0.5f),
                        strokeWidth = 0.6.dp.toPx()
                    )
                }

                buckets.forEachIndexed { index, bucket ->
                    val xLeft = index * slotWidth + (slotWidth - barWidth) * 0.5f
                    if (bucket.count == 0) {
                        val stubHeight = 4.dp.toPx()
                        drawRoundRect(
                            color = emptySlotColor,
                            topLeft = Offset(xLeft, topPad + plotHeight - stubHeight),
                            size = Size(barWidth, stubHeight),
                            cornerRadius = corner
                        )
                    } else {
                        val fraction = (bucket.count.toFloat() / summary.maxDailyCount.toFloat())
                            .coerceIn(0.24f, 1f)
                        val barHeight = (plotHeight * fraction).coerceAtLeast(10.dp.toPx())
                        val barColor = when (bucket.dominantPhaseId) {
                            PhaseId.MENSTRUAL -> menstrualColor
                            PhaseId.FOLLICULAR -> follicularColor
                            PhaseId.OVULATORY -> ovulatoryColor
                            PhaseId.LUTEAL -> lutealColor
                            null -> activePhaseColors.accent
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(xLeft, topPad + plotHeight - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = summary.startDate.toShortString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "15d ago",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelSmall,
                    color = activePhaseColors.accent
                )
            }

            if (summary.topSymptoms.isNotEmpty()) {
                HorizontalDivider(thickness = 0.7.dp, color = hairline)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TOP LOGGED SYMPTOMS (30D)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val maxItemCount = summary.topSymptoms.maxOf { it.count }.coerceAtLeast(1)
                    summary.topSymptoms.forEach { item ->
                        val barColor = phaseColorsFor(item.primaryPhaseId).accent
                        val ratio = (item.count.toFloat() / maxItemCount.toFloat()).coerceIn(0.12f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(barColor)
                                    )
                                    Text(
                                        text = item.symptomTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "${item.count}×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(emptySlotColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Tap \"Log for Today\" on any symptom above to track patterns across the last 30 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
