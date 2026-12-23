package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CycleEngine
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate
import com.example.ui.theme.phaseColorsFor

/**
 * Month calendar where every date is a filled circle in its phase color,
 * like the calendar in built-in menstrual apps but in CycleWise's palette.
 * Tapping a date inspects that cycle day; past and future dates are all
 * modeled from the current rhythm.
 */
@Composable
fun PhaseCalendarCard(
    lastPeriodStartDate: SimpleDate,
    boundaries: CycleEngine.CyclePhaseBoundaries,
    selectedCycleDay: Int,
    isInspectingCustomDay: Boolean,
    onSelectDay: (Int) -> Unit,
    onResetToToday: () -> Unit,
    modifier: Modifier = Modifier,
    today: SimpleDate = SimpleDate.today()
) {
    // Saved as year*100+month because SimpleDate isn't Bundle-storable.
    var displayMonthKey by rememberSaveable { mutableIntStateOf(today.year * 100 + today.month) }
    val displayMonth = SimpleDate(displayMonthKey / 100, displayMonthKey % 100, 1)

    Surface(
        modifier = modifier.testTag("phase_calendar"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayMonth.monthDisplayTitle(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (isInspectingCustomDay) {
                    TextButton(
                        onClick = onResetToToday,
                        modifier = Modifier.testTag("calendar_back_to_today")
                    ) {
                        Text("Back to today")
                    }
                }
                IconButton(
                    onClick = {
                        val previous = SimpleDate(displayMonth.year, displayMonth.month, 1).plusDays(-1)
                        displayMonthKey = previous.year * 100 + previous.month
                    },
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        val next = SimpleDate(displayMonth.year, displayMonth.month, 1).plusDays(32)
                        displayMonthKey = next.year * 100 + next.month
                    },
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                WEEKDAY_LABELS.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val firstOfMonth = SimpleDate(displayMonth.year, displayMonth.month, 1)
            val leadingBlanks = firstOfMonth.dayOfWeekIndex()
            val daysInMonth = SimpleDate.daysInMonth(displayMonth.year, displayMonth.month)
            val cells = leadingBlanks + daysInMonth
            val rows = (cells + 6) / 7

            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (column in 0 until 7) {
                        val index = row * 7 + column
                        val day = index - leadingBlanks + 1
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day in 1..daysInMonth) {
                                val date = SimpleDate(displayMonth.year, displayMonth.month, day)
                                CalendarDayCircle(
                                    date = date,
                                    cycleDay = CycleEngine.calculateCycleDay(
                                        lastPeriodStartDate = lastPeriodStartDate,
                                        averageCycleLength = boundaries.cycleLength,
                                        targetDate = date
                                    ),
                                    boundaries = boundaries,
                                    isToday = date == today,
                                    isSelected = CycleEngine.calculateCycleDay(
                                        lastPeriodStartDate = lastPeriodStartDate,
                                        averageCycleLength = boundaries.cycleLength,
                                        targetDate = date
                                    ) == selectedCycleDay,
                                    onClick = {
                                        onSelectDay(
                                            CycleEngine.calculateCycleDay(
                                                lastPeriodStartDate = lastPeriodStartDate,
                                                averageCycleLength = boundaries.cycleLength,
                                                targetDate = date
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhaseId.entries.forEach { phase ->
                    val colors = phaseColorsFor(phase)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                        Text(
                            text = phase.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCircle(
    date: SimpleDate,
    cycleDay: Int,
    boundaries: CycleEngine.CyclePhaseBoundaries,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val phaseId = when (cycleDay) {
        in boundaries.menstrualRange -> PhaseId.MENSTRUAL
        in boundaries.follicularRange -> PhaseId.FOLLICULAR
        in boundaries.ovulatoryRange -> PhaseId.OVULATORY
        else -> PhaseId.LUTEAL
    }
    val colors = phaseColorsFor(phaseId)
    val isEventDay = phaseId == PhaseId.MENSTRUAL || phaseId == PhaseId.OVULATORY
    val fill: Color = if (isEventDay) colors.accent else colors.container
    val textColor: Color = if (isEventDay) Color.White else colors.onContainer

    Box(
        modifier = Modifier
            .padding(vertical = 3.dp)
            .size(36.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isToday) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .border(1.5.dp, colors.accent, CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(fill)
                .clickable(onClick = onClick)
                .testTag("calendar_day_${date.toIsoString()}"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.day.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

private val WEEKDAY_LABELS = listOf("S", "M", "T", "W", "T", "F", "S")
