package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.SimpleDate
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.CycleUiState
import com.example.ui.viewmodel.UpdateState
import kotlin.math.roundToInt

@Composable
fun CareScreen(
    uiState: CycleUiState,
    onOpenSettings: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onUpdateNow: () -> Unit,
    onToggleDailyReminder: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("care_lazy_list"),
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
            CareSectionCard(
                icon = Icons.Outlined.Restaurant,
                eyebrow = "NOURISHMENT",
                title = "Supportive Nutrition",
                accent = MaterialTheme.colorScheme.secondary,
                hairline = hairline,
                items = insight.careRecommendation.nutrition,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        item {
            CareSectionCard(
                icon = Icons.Outlined.DirectionsRun,
                eyebrow = "MOVEMENT PACING",
                title = "Body-Aligned Exercise",
                accent = phaseColors.accent,
                hairline = hairline,
                items = insight.careRecommendation.movement,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        // Cycle Rhythm Calibration Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Cycle rhythm parameters",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${uiState.configuration.averageCycleLength}-day cycle · ${uiState.configuration.typicalPeriodDuration}-day period · ${uiState.configuration.averageLutealLength}-day luteal",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val bcNote = if (uiState.configuration.onHormonalBirthControl) " · Hormonal BC" else ""
                        Text(
                            text = "Started ${uiState.configuration.lastPeriodStartDate.toDisplayString()} · ${uiState.configuration.primaryGoal.badgeLabel}$bcNote",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.testTag("open_cycle_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }
        }

        // Daily check-in reminder
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = phaseColors.accent
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Daily check-in",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "One gentle note a day: your phase, how you may feel, and a reminder that it's all normal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.dailyReminder.enabled,
                        onCheckedChange = requestReminderToggle,
                        modifier = Modifier.testTag("daily_reminder_switch")
                    )
                }
            }
        }

        // Quiet App Version & Manual Update Check Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, hairline)
            ) {
                AppVersionFooterRow(
                    appVersionName = uiState.appVersionName,
                    updateState = uiState.updateState,
                    onCheckForUpdates = onCheckForUpdates,
                    onUpdateNow = onUpdateNow,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun CareSectionCard(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    accent: Color,
    hairline: Color,
    items: List<String>,
    modifier: Modifier = Modifier
) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent)
                Column {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            items.forEach { item ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.8f))
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CycleSettingsBottomSheet(
    currentConfig: CycleConfiguration,
    appVersionName: String,
    updateState: UpdateState,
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
    var onHormonalBc by remember(currentConfig) { mutableStateOf(currentConfig.onHormonalBirthControl) }

    val previewBoundaries = CycleEngine.computeBoundaries(cycleLength, lutealLength, periodDuration)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                        text = "Hormonal Birth Control",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Suppresses natural ovulation surges & flattens curves.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = onHormonalBc,
                    onCheckedChange = { onHormonalBc = it },
                    modifier = Modifier.testTag("settings_hormonal_bc_switch")
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = if (onHormonalBc) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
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
                            onHormonalBc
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

            HorizontalDivider(thickness = 0.7.dp, color = hairline)

            AppVersionFooterRow(
                appVersionName = appVersionName,
                updateState = updateState,
                onCheckForUpdates = onCheckForUpdates,
                onUpdateNow = onUpdateNow,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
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
