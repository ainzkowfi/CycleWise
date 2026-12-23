package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.knowledge.GlossaryTerm
import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.domain.engine.CycleEngine
import com.example.domain.engine.SymptomTimingPattern
import com.example.domain.model.CervicalFluidType
import com.example.domain.model.DailyInsight
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate
import com.example.ui.components.CozyUpdateCard
import com.example.ui.components.GlossaryText
import com.example.ui.components.PhaseCalendarCard
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.CycleMotion
import com.example.ui.components.PhaseProportionBar
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.HormoneEstradiolColor
import com.example.ui.theme.HormoneLhColor
import com.example.ui.theme.HormoneProgesteroneColor
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.CycleUiState
import com.example.ui.viewmodel.UpdateState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    uiState: CycleUiState,
    showCharts: Boolean = true,
    onTermClick: (GlossaryTerm) -> Unit = {},
    onNavigateToCare: () -> Unit = {},
    onNavigateToHormones: () -> Unit,
    onNavigateToSymptoms: (String?) -> Unit,
    onUpdateNow: () -> Unit,
    onDismissUpdate: () -> Unit,
    onStartWelcomeSetup: () -> Unit = {},
    onDismissWelcomeAwareness: () -> Unit = {},
    onPeriodStartedToday: () -> Unit = {},
    onPeriodEndedToday: () -> Unit = {},
    onResetToToday: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val boundaries = CycleEngine.computeBoundaries(
        averageCycleLength = insight.cycleLength,
        averageLutealLength = insight.lutealLength,
        typicalPeriodDuration = insight.periodDuration
    )
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    val userName = uiState.configuration.userName.trim()
    // Late-period notice is dismissible for the current session.
    var lateDismissed by rememberSaveable(uiState.daysLate) { mutableStateOf(false) }
    // Calendar phase focus lives here so a tap anywhere outside the calendar
    // can clear it.
    var calendarFocusStart by rememberSaveable { mutableStateOf<String?>(null) }
    var calendarFocusPhase by rememberSaveable { mutableStateOf<String?>(null) }
    val hasCalendarFocus = calendarFocusStart != null && calendarFocusPhase != null
    // Navigating away counts as leaving the calendar: reset on dispose.
    DisposableEffect(Unit) {
        onDispose {
            calendarFocusStart = null
            calendarFocusPhase = null
        }
    }
    val greeting = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Hello"
    }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(
                // Tapping anywhere outside the calendar clears the phase focus.
                // The calendar consumes its own taps, so only outside taps land here.
                if (hasCalendarFocus) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures {
                            calendarFocusStart = null
                            calendarFocusPhase = null
                        }
                    }
                } else {
                    Modifier
                }
            )
            .testTag("today_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Gentle, dismissible update prompt (only when a newer release exists)
        val update = uiState.updateState
        val showUpdateCard = (update is UpdateState.Available && !update.dismissedFromHome) ||
            update is UpdateState.Downloading ||
            update is UpdateState.NeedsInstallPermission
        if (showUpdateCard) {
            item {
                CozyUpdateCard(
                    updateState = update,
                    hairline = hairline,
                    onUpdateNow = onUpdateNow,
                    onDismiss = onDismissUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .staggeredEntrance(0)
                )
            }
        }

        // 1. Hero: greeting, cycle day counter and a crisp phase spot illustration
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 4.dp)
                    .testTag("today_hero_card")
                    .staggeredEntrance(1),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (userName.isNotBlank()) "$greeting, $userName" else greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("today_greeting")
                        )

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
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 64.sp,
                                        lineHeight = 68.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("cycle_day_heading")
                                )
                            }
                        }

                        if (insight.isFertileWindow) {
                            Surface(
                                color = phaseColors.container,
                                border = BorderStroke(
                                    width = 1.2.dp,
                                    color = phaseColors.accent.copy(alpha = 0.55f)
                                ),
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.testTag("fertile_window_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(phaseColors.accent)
                                    )
                                    Text(
                                        text = stringResource(R.string.fertile_window_badge),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.1.sp
                                        ),
                                        color = phaseColors.onContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Soft botanical backdrop behind the phase illustration
                    // (progress lives solely in PhaseProportionBar below).
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .testTag("phase_orb"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(phaseColors.container.copy(alpha = 0.62f))
                        )
                        Crossfade(
                            targetState = insight.phase.id,
                            animationSpec = tween(300),
                            label = "hero_illustration",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        ) { phaseId ->
                            Image(
                                painter = painterResource(id = illustrationForPhase(phaseId)),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                val showBadges = insight.onHormonalBirthControl ||
                    insight.bbtConfirmedOvulation ||
                    (insight.loggedCervicalFluid == CervicalFluidType.EGG_WHITE && !insight.onHormonalBirthControl)

                if (showBadges) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (insight.onHormonalBirthControl) {
                            MetricPill(
                                icon = Icons.Outlined.VerifiedUser,
                                text = "Hormonal BC · Ovulation Suppressed",
                                tag = "hormonal_bc_hero_pill"
                            )
                        }
                        if (insight.bbtConfirmedOvulation) {
                            MetricPill(
                                icon = Icons.Filled.CheckCircle,
                                text = "BBT Confirmed",
                                tag = "bbt_confirmed_hero_pill"
                            )
                        }
                        if (insight.loggedCervicalFluid == CervicalFluidType.EGG_WHITE && !insight.onHormonalBirthControl) {
                            MetricPill(
                                icon = Icons.Outlined.Opacity,
                                text = "Egg-White Fluid",
                                tag = "egg_white_hero_pill"
                            )
                        }
                    }
                }

                PhaseProportionBar(
                    boundaries = boundaries,
                    selectedCycleDay = insight.cycleDay
                )

                val today = SimpleDate.today()
                val config = uiState.configuration
                val daysSinceStart = config.lastPeriodStartDate.daysUntil(today)
                val periodAlreadyLoggedToday = config.lastPeriodStartDate == today
                val inPeriodEndWindow = daysSinceStart in 1..(config.typicalPeriodDuration + 4) &&
                    !config.isCurrentPeriodEnded
                val periodEndedLogged = daysSinceStart in 1..9 && config.isCurrentPeriodEnded

                when {
                    periodAlreadyLoggedToday -> {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = phaseColors.container.copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, phaseColors.accent.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("today_period_logged_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = phaseColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Period started today · Logged",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = phaseColors.onContainer
                                )
                            }
                        }
                    }

                    inPeriodEndWindow -> {
                        Button(
                            onClick = onPeriodEndedToday,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 0.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("today_period_ended_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Period Ended Today",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    periodEndedLogged -> {
                        val loggedDays = config.lastPeriodEndDate?.let { end ->
                            config.lastPeriodStartDate.daysUntil(end) + 1
                        }
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = phaseColors.container.copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, phaseColors.accent.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("today_period_ended_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = phaseColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (loggedDays != null) {
                                        "Period lasted $loggedDays days · Logged"
                                    } else {
                                        "Period ended · Logged"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = phaseColors.onContainer
                                )
                            }
                        }
                    }

                    else -> {
                        Button(
                            onClick = onPeriodStartedToday,
                            shape = RoundedCornerShape(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 0.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("today_period_started_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Opacity,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Period Started Today",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // One-time awareness for installs that set up before the guided
        // Welcome Setup existed: they completed the old setup, so the new
        // flow would otherwise never appear.
        if (uiState.showWelcomeAwareness) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = phaseColors.container.copy(alpha = 0.65f),
                    border = BorderStroke(0.8.dp, phaseColors.accent.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("welcome_awareness_card")
                        .staggeredEntrance(2)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = phaseColors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "A new guided setup is here",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "A guided setup can walk you through your cycle, name and focus in a few steps. Take a quick look, or keep everything as it is — your cycle stays the same either way.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onStartWelcomeSetup,
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.testTag("welcome_awareness_setup_button")
                            ) {
                                Text("Review my cycle")
                            }
                            TextButton(
                                onClick = onDismissWelcomeAwareness,
                                modifier = Modifier.testTag("welcome_awareness_keep_button")
                            ) {
                                Text("Keep my settings")
                            }
                        }
                    }
                }
            }
        }

        // Period later than expected: keep predictions anchored to reality
        if (uiState.daysLate > 0 && !lateDismissed) {
            val config = uiState.configuration
            val daysSince = config.lastPeriodStartDate.daysUntil(SimpleDate.today())
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = AmberSoft.copy(alpha = 0.78f),
                    border = BorderStroke(0.9.dp, AmberGold.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("late_period_card")
                        .staggeredEntrance(2)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(AmberGold.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = AmberDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Your period may be late",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberDeep
                                )
                                Text(
                                    text = "It's been $daysSince days since ${config.lastPeriodStartDate.toDisplayString()}, and your cycle average is ${config.averageCycleLength} days. Cycles vary, but if your period has started, logging the real date keeps your phases accurate.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(
                                onClick = { lateDismissed = true },
                                modifier = Modifier.testTag("late_period_not_yet_button")
                            ) {
                                Text("Not yet")
                            }
                        }
                    }
                }
            }
        }

        // 2. Daily Insight & Infos Card (prioritized at top before chart)
        item {
            DailyInsightCard(
                insight = insight,
                hairline = hairline,
                showCharts = showCharts,
                onTermClick = onTermClick,
                onNavigateToHormones = onNavigateToHormones,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(2)
            )
        }

        // 3. Phase calendar: every date filled with its phase color
        item {
            PhaseCalendarCard(
                lastPeriodStartDate = uiState.configuration.lastPeriodStartDate,
                boundaries = boundaries,
                selectedCycleDay = insight.cycleDay,
                isInspectingCustomDay = uiState.isInspectingCustomDay,
                onResetToToday = onResetToToday,
                pastPeriodStarts = uiState.configuration.pastPeriodStarts,
                focusedStartIso = calendarFocusStart,
                focusedPhaseName = calendarFocusPhase,
                onFocusChange = { startIso, phaseName ->
                    calendarFocusStart = startIso
                    calendarFocusPhase = phaseName
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(3)
            )
        }

        // 4. Compact link to the full Care guide (avoids duplicating its lists)
        item {
            PhaseCareLinkCard(
                insight = insight,
                hairline = hairline,
                onClick = onNavigateToCare,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(3)
            )
        }

        // 4. Expected Bodily Reactions & Quick Symptom Check Card
        item {
            ExpectedReactionsCard(
                insight = insight,
                hairline = hairline,
                onTermClick = onTermClick,
                onInspectSymptom = onNavigateToSymptoms,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(5)
            )
        }

        // 5. Patterns learned from logged symptoms (only when they repeat)
        if (uiState.timingPatterns.isNotEmpty()) {
            item {
                PersonalPatternsCard(
                    patterns = uiState.timingPatterns,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .staggeredEntrance(6)
                )
            }
        }

        // 5. Physiology Snapshot Card
        item {
            PhysiologySnapshotCard(
                insight = insight,
                hairline = hairline,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .staggeredEntrance(6)
            )
        }

        // Gentle, persistent note: estimates are educational, not medical advice
        item {
            Text(
                text = "CycleWise offers general cycle education, not medical advice. Phase, hormone and symptom estimates are modeled from a typical cycle and cannot diagnose or predict your individual hormones or ovulation. Talk to a doctor about anything that worries you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 4.dp)
                    .testTag("medical_disclaimer")
                    .staggeredEntrance(7)
            )
        }

        item { Spacer(modifier = Modifier.height(10.dp + com.example.ui.LocalFloatingBottomBarPadding.current)) }
    }
    }
}

/**
 * Distinct botanical-editorial VectorDrawable for each cycle phase.
 */
private fun illustrationForPhase(phaseId: PhaseId): Int = when (phaseId) {
    PhaseId.MENSTRUAL -> R.drawable.art_phase_menstrual
    PhaseId.FOLLICULAR -> R.drawable.art_phase_follicular
    PhaseId.OVULATORY -> R.drawable.art_phase_ovulatory
    PhaseId.LUTEAL -> R.drawable.art_phase_luteal
}

/**
 * Symptoms that keep returning at the same point of the cycle, learned from
 * logged history: "seen in 3 cycles, usually around day 26".
 */
@Composable
private fun PersonalPatternsCard(
    patterns: List<SymptomTimingPattern>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("personal_patterns_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Patterns I've noticed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            patterns.take(2).forEach { pattern ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = pattern.symptomTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = buildString {
                                append("Seen in ${pattern.distinctCycles} cycles, usually around day ${pattern.typicalCycleDay}.")
                                pattern.daysBeforePeriod?.let { days ->
                                    append(" That's about $days days before your period.")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    icon: ImageVector,
    text: String,
    tag: String? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = RoundedCornerShape(50.dp),
        modifier = if (tag != null) Modifier.testTag(tag) else Modifier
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
    showCharts: Boolean,
    onTermClick: (GlossaryTerm) -> Unit,
    onNavigateToHormones: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColors = phaseColorsFor(insight.phase.id)
    var detailsExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.testTag("daily_insight_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.art_motif_bloom_arc),
                contentDescription = null,
                colorFilter = ColorFilter.tint(phaseColors.accent),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(92.dp)
                    .alpha(0.22f)
            )
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                    GlossaryText(
                        text = summary,
                        onTermClick = onTermClick,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Days ${insight.phaseDayRange.first}–${insight.phaseDayRange.last}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(
                onClick = { detailsExpanded = !detailsExpanded },
                modifier = Modifier.testTag("today_details_toggle")
            ) {
                Text(if (detailsExpanded) "Show less" else "More about today")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (detailsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = detailsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = phaseColors.container.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_focus_note")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            GlossaryText(
                                text = insight.goalFocusNote,
                                onTermClick = onTermClick,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (showCharts) {
                        HorizontalDivider(thickness = 0.7.dp, color = hairline)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedHormoneBar(
                                label = "Estrogen",
                                targetValue = insight.hormoneLevels.estrogen,
                                clinicalText = "~${insight.clinicalValues.estradiolPgMl} pg/mL",
                                barColor = HormoneEstradiolColor
                            )
                            AnimatedHormoneBar(
                                label = "Progesterone",
                                targetValue = insight.hormoneLevels.progesterone,
                                clinicalText = "~${insight.clinicalValues.progesteroneNgMl} ng/mL",
                                barColor = HormoneProgesteroneColor
                            )
                            AnimatedHormoneBar(
                                label = if (insight.hormoneLevels.lh >= 0.8f) "Ovulation surge (LH)" else "Ovulation signal (LH)",
                                targetValue = insight.hormoneLevels.lh,
                                clinicalText = "~${insight.clinicalValues.lhIuL} IU/L",
                                barColor = HormoneLhColor
                            )
                            Text(
                                text = "Modeled from a typical cycle, not lab results.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        TextButton(
                            onClick = onNavigateToHormones,
                            modifier = Modifier.testTag("view_hormone_curves_button")
                        ) {
                            Text("Explore Full Interactive Hormone Chart")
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
    val bbtShift = if (state.basalBodyTempShiftC > 0) "+${state.basalBodyTempShiftC}°C" else "${state.basalBodyTempShiftC}°C"
    val bbtFormatted = if (insight.loggedBbtCelsius != null) bbtShift else "Est. $bbtShift"
    val kcalFormatted = if (state.metabolismKcalShift > 0) "+${state.metabolismKcalShift} kcal/day" else "Baseline"
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = { expanded = !expanded })
                    .testTag("physiology_snapshot_toggle"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Physiology & neurochemistry · phase estimates",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Hide physiology details" else "Show physiology details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PhysiologyStat(
                    iconRes = R.drawable.ic_phys_bbt,
                    label = "Basal Temp",
                    value = bbtFormatted,
                    modifier = Modifier.weight(1f)
                )
                PhysiologyStat(
                    iconRes = R.drawable.ic_phys_metabolism,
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
                    iconRes = R.drawable.ic_phys_insulin,
                    label = "Insulin Sensitivity",
                    value = state.insulinSensitivity,
                    modifier = Modifier.weight(1f)
                )
                PhysiologyStat(
                    iconRes = R.drawable.ic_phys_neuro,
                    label = "Brain Messengers",
                    value = state.primaryNeurotransmitters.joinToString(" · "),
                    modifier = Modifier.weight(1f)
                )
            }
                }
            }
        }
    }
}

@Composable
private fun PhysiologyStat(
    iconRes: Int,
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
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
    onTermClick: (GlossaryTerm) -> Unit,
    onInspectSymptom: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColors = phaseColorsFor(insight.phase.id)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.art_motif_leaf_sprig),
                contentDescription = null,
                colorFilter = ColorFilter.tint(phaseColors.accent),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(88.dp)
                    .alpha(0.18f)
            )
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "What your body may be doing",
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
                        GlossaryText(
                            text = reaction,
                            onTermClick = onTermClick,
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
}

@Composable
private fun PhaseCareLinkCard(
    insight: DailyInsight,
    hairline: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColors = phaseColorsFor(insight.phase.id)

    Surface(
        modifier = modifier.testTag("phase_care_link_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = phaseColors.accent
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Care for today",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Nourishment, movement and partner tips for your ${insight.phase.name.lowercase()}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open Care",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
