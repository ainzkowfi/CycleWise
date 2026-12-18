package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.knowledge.GlossaryTerm
import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.SimpleDate
import com.example.ui.components.GlossaryText
import com.example.ui.components.CareItemBottomSheet
import com.example.ui.components.CareSheetItem
import com.example.ui.theme.phaseColorsFor
import com.example.ui.components.staggeredEntrance
import com.example.ui.viewmodel.CycleUiState
import com.example.ui.viewmodel.UpdateState
import kotlin.math.roundToInt

@Composable
fun CareScreen(
    uiState: CycleUiState,
    onTermClick: (GlossaryTerm) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    var selectedCareItem by remember { mutableStateOf<CareSheetItem?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("care_lazy_list"),
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(0),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Care & Wellness",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Nourishment, movement pacing, and supportive care for Day ${insight.cycleDay} (${insight.phase.name}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Image(
                painter = painterResource(id = R.drawable.undraw_woman),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(180.dp)
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(1)
            )
        }

        // Phase nutrition & food guide
        item {
            PhaseNutritionSection(
                guide = PhysiologyKnowledgeBase.nutritionGuideFor(insight.phase.id),
                onTermClick = onTermClick,
                onItemClick = { selectedCareItem = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(2)
            )
        }

        // Phase movement guide
        item {
            PhaseMovementSection(
                guide = PhysiologyKnowledgeBase.movementGuideFor(insight.phase.id),
                onTermClick = onTermClick,
                onItemClick = { selectedCareItem = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(3)
            )
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    selectedCareItem?.let { item ->
        CareItemBottomSheet(
            item = item,
            onTermClick = onTermClick,
            onDismiss = { selectedCareItem = null }
        )
    }
}

@Composable
private fun PhaseNutritionSection(
    guide: PhysiologyKnowledgeBase.PhaseNutritionGuide,
    onTermClick: (GlossaryTerm) -> Unit,
    onItemClick: (CareSheetItem) -> Unit,
    modifier: Modifier = Modifier
) {
    CareBand(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PHASE NUTRITION",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "${guide.phase.name} nourishment",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            GlossaryText(
                text = guide.metabolicFocus,
                onTermClick = onTermClick,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        guide.foodGroups.forEach { group ->
            CareCategoryHeader(title = group.categoryTitle)
            group.items.forEachIndexed { index, food ->
                CareCompactRow(
                    title = food.name,
                    tag = food.keyNutrients,
                    onClick = { onItemClick(CareSheetItem.Food(food, guide.phase.name)) }
                )
                if (index != group.items.lastIndex) {
                    CareRowDivider()
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

        Text(
            text = "Foods to Ease Up On",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        guide.foodsToEaseUpOn.forEachIndexed { index, food ->
            CareCompactRow(
                title = food.name,
                tag = null,
                onClick = {
                    onItemClick(
                        CareSheetItem.EaseUp(
                            title = food.name,
                            categoryLabel = "Foods to Ease Up On",
                            explanation = food.whyEaseUp
                        )
                    )
                }
            )
            if (index != guide.foodsToEaseUpOn.lastIndex) {
                CareRowDivider()
            }
        }
    }
}

@Composable
private fun PhaseMovementSection(
    guide: PhysiologyKnowledgeBase.PhaseMovementGuide,
    onTermClick: (GlossaryTerm) -> Unit,
    onItemClick: (CareSheetItem) -> Unit,
    modifier: Modifier = Modifier
) {
    CareBand(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PHASE MOVEMENT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "${guide.phase.name} movement",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            GlossaryText(
                text = guide.energyFocus,
                onTermClick = onTermClick,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        guide.movementGroups.forEach { group ->
            CareCategoryHeader(title = group.categoryTitle)
            group.items.forEachIndexed { index, movement ->
                CareCompactRow(
                    title = movement.name,
                    tag = movement.intensityAndDuration,
                    onClick = { onItemClick(CareSheetItem.Movement(movement, guide.phase.name)) }
                )
                if (index != group.items.lastIndex) {
                    CareRowDivider()
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )

        Text(
            text = "Movements to Ease Up On",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        guide.movementsToEaseUpOn.forEachIndexed { index, movement ->
            CareCompactRow(
                title = movement.name,
                tag = null,
                onClick = {
                    onItemClick(
                        CareSheetItem.EaseUp(
                            title = movement.name,
                            categoryLabel = "Movements to Ease Up On",
                            explanation = movement.whyEaseUp
                        )
                    )
                }
            )
            if (index != guide.movementsToEaseUpOn.lastIndex) {
                CareRowDivider()
            }
        }
    }
}

@Composable
private fun CareBand(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val bandColor = MaterialTheme.colorScheme.surfaceContainerLowest
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(bandColor.copy(alpha = 0f), bandColor)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bandColor),
            content = content
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(bandColor, bandColor.copy(alpha = 0f))
                    )
                )
        )
    }
}

@Composable
private fun CareCategoryHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.6.sp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun CareRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    )
}

@Composable
private fun CareCompactRow(
    title: String,
    tag: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (tag != null) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CycleSettingsBottomSheet(
    currentConfig: CycleConfiguration,
    appVersionName: String,
    updateState: UpdateState,
    dailyReminderEnabled: Boolean,
    showCharts: Boolean,
    onToggleDailyReminder: (Boolean) -> Unit,
    onToggleShowCharts: (Boolean) -> Unit,
    onUpdateUserName: (String) -> Unit,
    onSave: (
        lastPeriodStart: SimpleDate,
        cycleLength: Int,
        periodDuration: Int,
        lutealLength: Int,
        primaryGoal: CycleGoal,
        onHormonalBirthControl: Boolean
    ) -> Unit,
    onReopenOnboarding: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var periodStart by remember(currentConfig) { mutableStateOf(currentConfig.lastPeriodStartDate) }
    var cycleLength by remember(currentConfig) { mutableIntStateOf(currentConfig.averageCycleLength) }
    var periodDuration by remember(currentConfig) { mutableIntStateOf(currentConfig.typicalPeriodDuration) }
    var lutealLength by remember(currentConfig) { mutableIntStateOf(currentConfig.averageLutealLength) }
    var primaryGoal by remember(currentConfig) { mutableStateOf(currentConfig.primaryGoal) }
    var showNameDialog by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf("") }

    val previewBoundaries = CycleEngine.computeBoundaries(cycleLength, lutealLength, periodDuration)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleDailyReminder(true)
    }
    val requestReminderToggle: (Boolean) -> Unit = { enabled ->
        val needsPermission = enabled &&
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onToggleDailyReminder(enabled)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Personalize Your Cycle Rhythm",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onReopenOnboarding,
                    modifier = Modifier.testTag("reopen_onboarding_button")
                ) {
                    Text("Welcome Setup")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        nameDraft = currentConfig.userName
                        showNameDialog = true
                    }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Name",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Used for greetings and reminders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = currentConfig.userName.ifBlank { "Not set" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("settings_user_name_value")
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Last Period Start Date",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = periodStart.toDisplayString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { periodStart = periodStart.plusDays(-1) },
                            modifier = Modifier.testTag("period_start_minus_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Earlier date"
                            )
                        }
                        TextButton(onClick = { periodStart = SimpleDate.today() }) {
                            Text("Today")
                        }
                        IconButton(
                            onClick = {
                                val next = periodStart.plusDays(1)
                                if (next <= SimpleDate.today()) periodStart = next
                            },
                            modifier = Modifier.testTag("period_start_plus_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Later date"
                            )
                        }
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Average Cycle Length",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "$cycleLength days",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = cycleLength.toFloat(),
                    onValueChange = { cycleLength = it.roundToInt() },
                    valueRange = CycleEngine.MIN_CYCLE_LENGTH.toFloat()..CycleEngine.MAX_CYCLE_LENGTH.toFloat(),
                    modifier = Modifier.testTag("cycle_length_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Typical Period Duration",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "$periodDuration days",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = periodDuration.toFloat(),
                    onValueChange = { periodDuration = it.roundToInt() },
                    valueRange = CycleEngine.MIN_PERIOD_DURATION.toFloat()..CycleEngine.MAX_PERIOD_DURATION.toFloat(),
                    modifier = Modifier.testTag("period_duration_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Average Luteal Phase",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "$lutealLength days",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = lutealLength.toFloat(),
                    onValueChange = { lutealLength = it.roundToInt() },
                    valueRange = CycleEngine.MIN_LUTEAL_LENGTH.toFloat()..CycleEngine.MAX_LUTEAL_LENGTH.toFloat(),
                    modifier = Modifier.testTag("luteal_length_slider")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Primary Focus",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CycleGoal.entries.forEach { goal ->
                        FilterChip(
                            selected = primaryGoal == goal,
                            onClick = { primaryGoal = goal },
                            label = { Text(goal.badgeLabel) },
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.testTag("settings_goal_${goal.name.lowercase()}")
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = if (currentConfig.onHormonalBirthControl) {
                        "Hormonal BC active: Natural ovulation predictions paused · Withdrawal bleed window Days 1–${previewBoundaries.periodDuration}"
                    } else {
                        "Dynamic Prediction: Ovulation ~Day ${previewBoundaries.predictedOvulationDay} " +
                            "(Window Days ${previewBoundaries.ovulatoryRange.first}–${previewBoundaries.ovulatoryRange.last}) · " +
                            "Follicular Days ${previewBoundaries.follicularRange.first}–${previewBoundaries.follicularRange.last} · " +
                            "Luteal Days ${previewBoundaries.lutealRange.first}–${previewBoundaries.lutealRange.last}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Daily check-in",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "A gentle note with your phase, how you may feel and a reminder that it's normal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = dailyReminderEnabled,
                    onCheckedChange = requestReminderToggle,
                    modifier = Modifier.testTag("settings_daily_reminder_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Charts & hormone curves",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Shows the Chart tab and hormone bars. Turn off for a simpler view.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showCharts,
                    onCheckedChange = onToggleShowCharts,
                    modifier = Modifier.testTag("settings_show_charts_switch")
                )
            }

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            AppVersionFooterRow(
                appVersionName = appVersionName,
                updateState = updateState,
                onCheckForUpdates = onCheckForUpdates,
                onUpdateNow = onUpdateNow,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    onSave(
                        periodStart,
                        cycleLength,
                        periodDuration,
                        lutealLength,
                        primaryGoal,
                        currentConfig.onHormonalBirthControl
                    )
                },
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_cycle_settings_button")
            ) {
                Text("Save Rhythm")
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Your name") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    placeholder = { Text("First name or nickname") },
                    modifier = Modifier.testTag("settings_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateUserName(nameDraft)
                        showNameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onUpdateUserName("")
                        nameDraft = ""
                        showNameDialog = false
                    }
                ) {
                    Text("Clear")
                }
            }
        )
    }
}

@Composable
private fun AppVersionFooterRow(
    appVersionName: String,
    updateState: UpdateState,
    onCheckForUpdates: () -> Unit,
    onUpdateNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CycleWise v$appVersionName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("app_version_text")
            )

            TextButton(
                onClick = onCheckForUpdates,
                enabled = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("check_for_updates_button")
            ) {
                Text(
                    text = if (updateState is UpdateState.Checking) "Checking…" else "Check for updates"
                )
            }
        }

        when (updateState) {
            is UpdateState.UpToDate -> {
                Text(
                    text = "You're already on the latest version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("update_status_uptodate")
                )
            }

            is UpdateState.Available -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "A cozy new update is ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = onUpdateNow,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Update Now")
                    }
                }
            }

            is UpdateState.Downloading -> {
                LinearProgressIndicator(
                    progress = { updateState.progressPercent.coerceIn(0, 100) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            is UpdateState.NeedsInstallPermission -> {
                TextButton(
                    onClick = onUpdateNow,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Allow installs to finish updating")
                }
            }

            else -> Unit
        }
    }
}
