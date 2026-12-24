package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
 * Tapping a date focuses its phase occurrence; it never changes the day shown
 * elsewhere. Past and future dates are all modeled from the current rhythm.
 */
@Composable
fun PhaseCalendarCard(
    lastPeriodStartDate: SimpleDate,
    boundaries: CycleEngine.CyclePhaseBoundaries,
    selectedCycleDay: Int,
    isInspectingCustomDay: Boolean,
    onResetToToday: () -> Unit,
    modifier: Modifier = Modifier,
    today: SimpleDate = SimpleDate.today(),
    pastPeriodStarts: List<SimpleDate> = emptyList(),
    focusedStartIso: String? = null,
    focusedPhaseName: String? = null,
    onFocusChange: (startIso: String?, phaseName: String?) -> Unit = { _, _ -> }
) {
    // Saved month key because SimpleDate isn't Bundle-storable.
    var displayMonthKey by rememberSaveable { mutableIntStateOf(today.year * 100 + today.month) }
    val displayMonth = SimpleDate(displayMonthKey / 100, displayMonthKey % 100, 1)

    // Phase focus is hoisted to the screen so tapping outside can clear it.
    // It is keyed by cycle occurrence, so the next cycle's same phase in the
    // same month stays dim.
    val hasFocus = focusedStartIso != null && focusedPhaseName != null

    Surface(
        modifier = modifier
            .testTag("phase_calendar")
            // Taps on the card body (but not on dates, the legend or buttons,
            // which handle their own taps) also clear the phase focus.
            .pointerInput(Unit) {
                detectTapGestures { onFocusChange(null, null) }
            },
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
                                val cycleDay = CycleEngine.calculateCycleDay(
                                    lastPeriodStartDate = lastPeriodStartDate,
                                    averageCycleLength = boundaries.cycleLength,
                                    targetDate = date
                                )
                                // A logged period occurrence wins over the projection:
                                // Nov 17 logged as a period must never render as a
                                // projected follicular day just because a newer start exists.
                                val loggedStart = (listOf(lastPeriodStartDate) + pastPeriodStarts)
                                    .firstOrNull { start ->
                                        date >= start && date < start.plusDays(boundaries.periodDuration)
                                    }
                                val isConfirmedPeriodDay = loggedStart != null && date <= today
                                val phase = if (isConfirmedPeriodDay) {
                                    PhaseId.MENSTRUAL
                                } else {
                                    phaseForDay(cycleDay, boundaries)
                                }
                                val occurrenceStart = loggedStart ?: owningCycleStart(
                                    date = date,
                                    lastPeriodStartDate = lastPeriodStartDate,
                                    cycleLength = boundaries.cycleLength
                                )
                                val matchesFocus = hasFocus &&
                                    occurrenceStart.toIsoString() == focusedStartIso &&
                                    phase.name == focusedPhaseName
                                CalendarDayCircle(
                                    date = date,
                                    phaseId = phase,
                                    isToday = date == today,
                                    isSelected = cycleDay == selectedCycleDay,
                                    isConfirmedPeriodDay = isConfirmedPeriodDay,
                                    dimmed = hasFocus && !matchesFocus,
                                    onClick = {
                                        // Focus only: never changes the day shown elsewhere.
                                        // Tapping the already-focused date keeps the
                                        // focus on that date; only the card body
                                        // (or a legend tap) clears it.
                                        onFocusChange(occurrenceStart.toIsoString(), phase.name)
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhaseId.entries.forEach { phase ->
                    val colors = phaseColorsFor(phase)
                    val isFocused = focusedPhaseName == phase.name
                    val legendAlpha by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (hasFocus && !isFocused) 0.35f else 1f,
                        animationSpec = CycleMotion.snappyTween(),
                        label = "legend_alpha_${phase.name}"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (isFocused) {
                                    onFocusChange(null, null)
                                } else {
                                    onFocusChange(
                                        owningCycleStart(
                                            date = today,
                                            lastPeriodStartDate = lastPeriodStartDate,
                                            cycleLength = boundaries.cycleLength
                                        ).toIsoString(),
                                        phase.name
                                    )
                                    // Keep the focused occurrence in view.
                                    displayMonthKey = today.year * 100 + today.month
                                }
                            }
                            .padding(vertical = 6.dp)
                            .graphicsLayer { alpha = legendAlpha }
                            .testTag("calendar_legend_${phase.name.lowercase()}"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = phase.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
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
    phaseId: PhaseId,
    isToday: Boolean,
    isSelected: Boolean,
    isConfirmedPeriodDay: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit
) {
    val colors = phaseColorsFor(phaseId)
    val isEventDay = phaseId == PhaseId.MENSTRUAL || phaseId == PhaseId.OVULATORY
    // Period days that really happened are solid; predicted period days are
    // an outline, so a prediction never looks like an observation.
    val isPredictedPeriod = phaseId == PhaseId.MENSTRUAL && !isConfirmedPeriodDay
    val fill: Color = when {
        isPredictedPeriod -> colors.container.copy(alpha = 0.5f)
        isEventDay -> colors.accent
        else -> colors.container
    }
    val textColor: Color = when {
        isPredictedPeriod -> colors.accent
        isEventDay -> Color.White
        else -> colors.onContainer
    }

    val cellAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (dimmed) 0.22f else 1f,
        animationSpec = CycleMotion.snappyTween(),
        label = "calendar_day_alpha_${date.toIsoString()}"
    )

    Box(
        modifier = Modifier
            .padding(vertical = 3.dp)
            .size(36.dp)
            .graphicsLayer { alpha = cellAlpha },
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
                .then(
                    if (isPredictedPeriod) {
                        Modifier.border(1.dp, colors.accent.copy(alpha = 0.7f), CircleShape)
                    } else {
                        Modifier
                    }
                )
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

private fun phaseForDay(cycleDay: Int, boundaries: CycleEngine.CyclePhaseBoundaries): PhaseId =
    when (cycleDay) {
        in boundaries.menstrualRange -> PhaseId.MENSTRUAL
        in boundaries.follicularRange -> PhaseId.FOLLICULAR
        in boundaries.ovulatoryRange -> PhaseId.OVULATORY
        else -> PhaseId.LUTEAL
    }

/**
 * The period start that owns [date]. Phase focus compares this, so the same
 * phase in the next cycle (same month) is a different occurrence.
 */
private fun owningCycleStart(
    date: SimpleDate,
    lastPeriodStartDate: SimpleDate,
    cycleLength: Int
): SimpleDate {
    val days = lastPeriodStartDate.daysUntil(date)
    val offset = Math.floorDiv(days, cycleLength)
    return lastPeriodStartDate.plusDays(offset * cycleLength)
}
