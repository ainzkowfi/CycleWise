package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.DailyReminderSettings
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.SimpleDate
import com.example.ui.components.buildAppNotificationSettingsIntent
import com.example.ui.components.formatReminderTime
import com.example.ui.components.hasNotificationPermission
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Six-step guided onboarding: welcome, name, last period date, rhythm, focus, daily check-in.
 * Every input is optional, and all cycle data stays on the device.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialConfig: CycleConfiguration,
    initialDailyReminder: DailyReminderSettings = DailyReminderSettings(),
    onComplete: (
        lastPeriodStartDate: SimpleDate,
        averageCycleLength: Int,
        typicalPeriodDuration: Int,
        primaryGoal: CycleGoal,
        userName: String,
        dailyReminderEnabled: Boolean,
        dailyReminderHour: Int,
        dailyReminderMinute: Int
    ) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { SimpleDate.today() }
    val defaultStart = remember(initialConfig) {
        if (initialConfig.lastPeriodStartDate <= today) initialConfig.lastPeriodStartDate
        else today.plusDays(-13)
    }

    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var userName by rememberSaveable { mutableStateOf(initialConfig.userName) }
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
    var reminderEnabled by remember(initialDailyReminder) { mutableStateOf(initialDailyReminder.enabled) }
    var reminderHour by remember(initialDailyReminder) { mutableIntStateOf(initialDailyReminder.hour) }
    var reminderMinute by remember(initialDailyReminder) { mutableIntStateOf(initialDailyReminder.minute) }

    BackHandler(enabled = currentStep > 0) {
        currentStep -= 1
    }

    val isImeVisible = WindowInsets.isImeVisible

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(
                    horizontal = 24.dp,
                    vertical = if (isImeVisible) 8.dp else 16.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (currentStep > 0) {
                OnboardingProgressHeader(
                    step = currentStep,
                    onBack = { currentStep -= 1 }
                )
                Spacer(modifier = Modifier.height(if (isImeVisible) 8.dp else 16.dp))
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = tween(280)) { it / 3 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(280)) { -it / 3 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(280)) { -it / 3 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(280)) { it / 3 } + fadeOut(tween(180)))
                    }
                },
                label = "onboarding_step",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { step ->
                when (step) {
                    0 -> WelcomeStep(onGetStarted = { currentStep = 1 })

                    1 -> NameStep(
                        userName = userName,
                        onNameChange = { userName = it },
                        onContinue = { currentStep = 2 },
                        onSkip = {
                            userName = ""
                            currentStep = 2
                        }
                    )

                    2 -> DateStep(
                        today = today,
                        selectedDate = selectedDate,
                        displayYear = displayYear,
                        displayMonth = displayMonth,
                        onPrevMonth = {
                            if (displayMonth == 1) {
                                displayYear -= 1
                                displayMonth = 12
                            } else {
                                displayMonth -= 1
                            }
                        },
                        onNextMonth = {
                            if (displayMonth == 12) {
                                displayYear += 1
                                displayMonth = 1
                            } else {
                                displayMonth += 1
                            }
                        },
                        onSelectDate = { selectedDate = it },
                        onContinue = { currentStep = 3 }
                    )

                    3 -> RhythmStep(
                        cycleLength = cycleLength,
                        onCycleLengthChange = { cycleLength = it },
                        periodDuration = periodDuration,
                        onPeriodDurationChange = { periodDuration = it },
                        onContinue = { currentStep = 4 }
                    )

                    4 -> FocusStep(
                        selectedGoal = selectedGoal,
                        onGoalChange = { selectedGoal = it },
                        onContinue = { currentStep = 5 },
                        onSkip = onSkip
                    )

                    else -> DailyCheckInStep(
                        enabled = reminderEnabled,
                        hour = reminderHour,
                        minute = reminderMinute,
                        onEnabledChange = { reminderEnabled = it },
                        onTimeChange = { h, m ->
                            reminderHour = h
                            reminderMinute = m
                        },
                        onFinish = { enabledFinal ->
                            onComplete(
                                selectedDate,
                                cycleLength,
                                periodDuration,
                                selectedGoal,
                                userName,
                                enabledFinal,
                                reminderHour,
                                reminderMinute
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingProgressHeader(
    step: Int,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("onboarding_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back"
                )
            }
            Text(
                text = "STEP $step OF 5",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { step / 5f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun WelcomeStep(onGetStarted: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.weight(0.4f))
        Image(
            painter = painterResource(id = R.drawable.undraw_woman),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        )
        Text(
            text = "Welcome to CycleWise",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = "A calm, private guide to your cycle—no account or sign-up needed.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = onGetStarted,
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("onboarding_get_started_button")
        ) {
            Text("Get Started", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun NameStep(
    userName: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    val isImeVisible = WindowInsets.isImeVisible
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var isNameFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isNameFocused, isImeVisible) {
        if (isNameFocused && isImeVisible) {
            delay(100)
            bringIntoViewRequester.bringIntoView()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (isImeVisible) 8.dp else 16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(if (isImeVisible) 10.dp else 16.dp)
        ) {
            Text(
                text = "PERSONALIZE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "What should we call you?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "A first name or nickname is enough. You can change it anytime.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = userName,
                onValueChange = onNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(bringIntoViewRequester)
                    .onFocusEvent { state ->
                        isNameFocused = state.isFocused
                        if (state.isFocused) {
                            scope.launch {
                                delay(120)
                                bringIntoViewRequester.bringIntoView()
                            }
                        }
                    }
                    .testTag("onboarding_name_input"),
                placeholder = { Text("First name or nickname (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { onContinue() })
            )
        }
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("onboarding_name_continue")
        ) {
            Text("Continue")
        }
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_skip")
        ) {
            Text("Skip for now")
        }
    }
}

@Composable
private fun DateStep(
    today: SimpleDate,
    selectedDate: SimpleDate,
    displayYear: Int,
    displayMonth: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (SimpleDate) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "YOUR CYCLE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "When did your last period start?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "An estimate is completely fine. You can update this anytime.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            InlineMonthCalendar(
                year = displayYear,
                month = displayMonth,
                selectedDate = selectedDate,
                maxDate = today,
                onPrevMonth = onPrevMonth,
                onNextMonth = onNextMonth,
                onSelectDate = onSelectDate
            )
        }
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("onboarding_date_continue")
        ) {
            Text("Continue")
        }
    }
}

@Composable
private fun RhythmStep(
    cycleLength: Int,
    onCycleLengthChange: (Int) -> Unit,
    periodDuration: Int,
    onPeriodDurationChange: (Int) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "RHYTHM",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "What is your typical cycle rhythm?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "These only tune your predictions. Most cycles are 24 to 35 days, and you can adjust this later.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            RhythmSlider(
                title = "Cycle length",
                valueText = "$cycleLength days",
                value = cycleLength.toFloat(),
                valueRange = CycleEngine.MIN_CYCLE_LENGTH.toFloat()..35f,
                steps = 35 - CycleEngine.MIN_CYCLE_LENGTH - 1,
                onValueChange = { onCycleLengthChange(it.roundToInt()) },
                tag = "onboarding_cycle_length_slider"
            )

            RhythmSlider(
                title = "Period length",
                valueText = "$periodDuration days",
                value = periodDuration.toFloat(),
                valueRange = CycleEngine.MIN_PERIOD_DURATION.toFloat()..CycleEngine.MAX_PERIOD_DURATION.toFloat(),
                steps = CycleEngine.MAX_PERIOD_DURATION - CycleEngine.MIN_PERIOD_DURATION - 1,
                onValueChange = { onPeriodDurationChange(it.roundToInt()) },
                tag = "onboarding_period_duration_slider"
            )
        }
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("onboarding_rhythm_continue")
        ) {
            Text("Continue")
        }
    }
}

@Composable
private fun RhythmSlider(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    tag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.testTag(tag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusStep(
    selectedGoal: CycleGoal,
    onGoalChange: (CycleGoal) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "TAILOR YOUR CARE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "What brings you to CycleWise?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "This shapes the highlights on your daily card. You can change it anytime.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CycleGoal.entries.forEach { goal ->
                    FilterChip(
                        selected = selectedGoal == goal,
                        onClick = { onGoalChange(goal) },
                        label = { Text(goal.badgeLabel) },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.testTag("onboarding_goal_${goal.name.lowercase()}")
                    )
                }
            }

            Text(
                text = "Private by design. CycleWise offers general education and is not medical advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("onboarding_focus_continue")
        ) {
            Text("Continue")
        }
        TextButton(
            onClick = onSkip,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Skip for now")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyCheckInStep(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (Int, Int) -> Unit,
    onFinish: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(hasNotificationPermission(context)) }
    var permissionDenied by remember { mutableStateOf(false) }
    var pendingFinishOnGrant by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = hasNotificationPermission(context)
                hasPermission = granted
                if (granted) {
                    permissionDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            permissionDenied = false
            onEnabledChange(true)
            if (pendingFinishOnGrant) {
                pendingFinishOnGrant = false
                onFinish(true)
            }
        } else {
            pendingFinishOnGrant = false
            permissionDenied = true
        }
    }

    val requestEnable: (Boolean) -> Unit = { finishOnGrant ->
        if (hasNotificationPermission(context)) {
            hasPermission = true
            permissionDenied = false
            onEnabledChange(true)
            if (finishOnGrant) {
                onFinish(true)
            }
        } else {
            pendingFinishOnGrant = finishOnGrant
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "DAILY CHECK-IN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "Want a gentle daily nudge?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "A quiet, private reminder once a day when your page is ready. No symptoms, phases, or cycle details ever appear in the notification.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Daily check-in",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Once a day, quietly",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = enabled && hasPermission,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    requestEnable(false)
                                } else {
                                    onEnabledChange(false)
                                }
                            },
                            modifier = Modifier.testTag("onboarding_reminder_switch")
                        )
                    }

                    AnimatedVisibility(visible = enabled && hasPermission) {
                        Column {
                            HorizontalDivider(
                                thickness = 0.7.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showTimePicker = true }
                                    .padding(vertical = 4.dp)
                                    .testTag("onboarding_reminder_time_row"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Remind me at",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = formatReminderTime(hour, minute),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("onboarding_reminder_time_value")
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Change reminder time",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!hasPermission) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (permissionDenied) {
                            "Notifications are currently blocked. Allow them in system settings to receive your daily check-in."
                        } else {
                            "You'll be asked for notification permission when you turn this on."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (permissionDenied) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (permissionDenied) {
                        TextButton(
                            onClick = { context.startActivity(buildAppNotificationSettingsIntent(context)) },
                            modifier = Modifier.testTag("onboarding_reminder_open_settings")
                        ) {
                            Text("Open notification settings")
                        }
                    }
                }
            }
        }

        val activeEnabled = enabled && hasPermission
        Button(
            onClick = {
                if (activeEnabled) {
                    onFinish(true)
                } else {
                    requestEnable(true)
                }
            },
            shape = RoundedCornerShape(50.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("onboarding_finish_button")
        ) {
            Text(if (activeEnabled) "Finish Setup" else "Enable & Finish")
        }

        if (!activeEnabled) {
            TextButton(
                onClick = { onFinish(false) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_reminder_skip")
            ) {
                Text("Maybe later")
            }
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeChange(timeState.hour, timeState.minute)
                        showTimePicker = false
                    }
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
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
                fontWeight = FontWeight.Bold,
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
