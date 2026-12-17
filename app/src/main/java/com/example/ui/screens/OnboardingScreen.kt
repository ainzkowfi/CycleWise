package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.SimpleDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialConfig: CycleConfiguration,
    onComplete: (
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        typicalPeriodDuration: Int,
        primaryGoal: CycleGoal
    ) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { SimpleDate.today() }
    val defaultStart = remember(initialConfig) {
        if (initialConfig.lastPeriodStartDate <= today) initialConfig.lastPeriodStartDate
        else today.plusDays(-13)
    }

    var selectedDate by remember(initialConfig) { mutableStateOf(defaultStart) }
    var displayYear by remember(initialConfig) { mutableIntStateOf(defaultStart.year) }
    var displayMonth by remember(initialConfig) { mutableIntStateOf(defaultStart.month) }
    var cycleLength by remember(initialConfig) {
        mutableIntStateOf(initialConfig.averageCycleLength.coerceIn(CycleEngine.MIN_CYCLE_LENGTH, 35))
    }
    var periodDuration by remember(initialConfig) {
        mutableIntStateOf(
            initialConfig.typicalPeriodDuration.coerceIn(
                CycleEngine.MIN_PERIOD_DURATION,
                CycleEngine.MAX_PERIOD_DURATION
            )
        )
    }
    var selectedGoal by remember(initialConfig) { mutableStateOf(initialConfig.primaryGoal) }

    val previewBoundaries = CycleEngine.computeBoundaries(
        averageCycleLength = cycleLength,
        averageLutealLength = initialConfig.averageLutealLength,
        typicalPeriodDuration = periodDuration
    )
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("onboarding_lazy_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Welcoming Editorial Header (no offline/on-device text)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, hairline)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cycle_botanical_banner),
                            contentDescription = "CycleWise botanical welcome illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.24f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.60f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "OPTIONAL SETUP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Welcome to CycleWise",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Share up to four quick optional details so your daily insights, phase timing, and symptom guide fit your real rhythm from Day 1.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Last Period Start Date (Inline Calendar)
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
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1. LAST PERIOD START DATE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Selected: ${selectedDate.toDisplayString()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("onboarding_selected_date_label")
                                )
                            }
                        }

                        Text(
                            text = "Anchors Day 1 of your current cycle so your daily guide aligns right away.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedDate == today,
                                onClick = {
                                    selectedDate = today
                                    displayYear = today.year
                                    displayMonth = today.month
                                },
                                label = { Text("Started today") },
                                modifier = Modifier.testTag("onboarding_today_date_chip")
                            )
                            val fallbackTwoWeeks = today.plusDays(-13)
                            FilterChip(
                                selected = selectedDate == fallbackTwoWeeks,
                                onClick = {
                                    selectedDate = fallbackTwoWeeks
                                    displayYear = fallbackTwoWeeks.year
                                    displayMonth = fallbackTwoWeeks.month
                                },
                                label = { Text("Not sure (~2 wks ago)") },
                                modifier = Modifier.testTag("onboarding_default_date_chip")
                            )
                        }

                        HorizontalDivider(thickness = 0.7.dp, color = hairline)

                        InlineMonthCalendar(
                            year = displayYear,
                            month = displayMonth,
                            selectedDate = selectedDate,
                            maxDate = today,
                            onPrevMonth = {
                                if (displayMonth == 1) {
                                    displayYear -= 1
                                    displayMonth = 12
                                } else {
                                    displayMonth -= 1
                                }
                            },
                            onNextMonth = {
                                val (nextY, nextM) = if (displayMonth == 12) {
                                    displayYear + 1 to 1
                                } else {
                                    displayYear to displayMonth + 1
                                }
                                if (nextY < today.year || (nextY == today.year && nextM <= today.month)) {
                                    displayYear = nextY
                                    displayMonth = nextM
                                }
                            },
                            onSelectDate = { date ->
                                selectedDate = date
                            }
                        )
                    }
                }
            }

            // 3. Cycle Length & Period Duration Sliders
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
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2. Typical Cycle Length",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$cycleLength days",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "Scales your follicular phase dynamically instead of assuming 28 days.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = cycleLength.toFloat(),
                                onValueChange = { cycleLength = it.roundToInt() },
                                valueRange = CycleEngine.MIN_CYCLE_LENGTH.toFloat()..35f,
                                steps = 35 - CycleEngine.MIN_CYCLE_LENGTH - 1,
                                modifier = Modifier.testTag("onboarding_cycle_length_slider")
                            )
                        }

                        HorizontalDivider(thickness = 0.7.dp, color = hairline)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "3. Typical Period Duration",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$periodDuration days",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "Sets how long the Menstrual phase stays active before transitioning to Follicular.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = periodDuration.toFloat(),
                                onValueChange = { periodDuration = it.roundToInt() },
                                valueRange = CycleEngine.MIN_PERIOD_DURATION.toFloat()..CycleEngine.MAX_PERIOD_DURATION.toFloat(),
                                steps = CycleEngine.MAX_PERIOD_DURATION - CycleEngine.MIN_PERIOD_DURATION - 1,
                                modifier = Modifier.testTag("onboarding_period_duration_slider")
                            )
                        }
                    }
                }
            }

            // 4. Primary Goal / Focus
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
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "4. PRIMARY GOAL / FOCUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Personalizes your daily card highlights. You can change this anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        CycleGoal.entries.forEach { goal ->
                            val isSelected = selectedGoal == goal
                            Surface(
                                onClick = { selectedGoal = goal },
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.7.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else hairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_goal_${goal.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = goal.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = goal.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected goal",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Live Rhythm Preview & Actions
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Preview: Ovulation ~Day ${previewBoundaries.predictedOvulationDay} · " +
                                "Menstrual Days 1–${previewBoundaries.periodDuration} · " +
                                "Follicular Days ${previewBoundaries.follicularRange.first}–${previewBoundaries.follicularRange.last}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("onboarding_live_preview")
                        )
                    }

                    Button(
                        onClick = {
                            onComplete(
                                selectedDate,
                                cycleLength,
                                periodDuration,
                                selectedGoal
                            )
                        },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("onboarding_complete_button")
                    ) {
                        Text(
                            text = "Personalize My Guide",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text("Skip for now")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun InlineMonthCalendar(
    year: Int,
    month: Int,
    selectedDate: SimpleDate,
    maxDate: SimpleDate,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (SimpleDate) -> Unit
) {
    val firstOfMonth = remember(year, month) { SimpleDate(year, month, 1) }
    val leadingEmptyCells = firstOfMonth.dayOfWeekIndex()
    val totalDays = SimpleDate.daysInMonth(year, month)
    val canGoNext = year < maxDate.year || (year == maxDate.year && month < maxDate.month)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevMonth,
                modifier = Modifier.testTag("onboarding_cal_prev_month")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous month"
                )
            }
            Text(
                text = firstOfMonth.monthDisplayTitle(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onNextMonth,
                enabled = canGoNext,
                modifier = Modifier.testTag("onboarding_cal_next_month")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next month"
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val totalSlots = leadingEmptyCells + totalDays
        val rowCount = (totalSlots + 6) / 7
        for (week in 0 until rowCount) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val slot = week * 7 + col
                    val dayNum = slot - leadingEmptyCells + 1
                    if (dayNum in 1..totalDays) {
                        val cellDate = SimpleDate(year, month, dayNum)
                        val isEnabled = cellDate <= maxDate
                        val isSelected = cellDate == selectedDate
                        val isToday = cellDate == maxDate

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = isEnabled) { onSelectDate(cellDate) }
                                .semantics {
                                    contentDescription = cellDate.toDisplayString()
                                }
                                .testTag("calendar_day_${cellDate.toIsoString()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else -> Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        !isEnabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
