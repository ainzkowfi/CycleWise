package com.example.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.glance.appwidget.updateAll
import com.example.R
import com.example.data.knowledge.GlossaryTerm
import com.example.domain.model.PhaseId
import com.example.ui.components.CycleMotion
import com.example.ui.components.FloatingBlobBottomBar
import com.example.ui.components.GlossaryBottomSheet
import com.example.ui.components.hasNotificationPermission
import com.example.ui.screens.CareScreen
import com.example.ui.screens.CycleSettingsBottomSheet
import com.example.ui.screens.HormonesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SymptomsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.CycleViewModel
import com.example.widget.CycleWiseWidget
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Bottom clearance for LazyColumns so content can scroll beneath the floating pill navbar. */
val LocalFloatingBottomBarPadding = compositionLocalOf { 0.dp }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CycleWiseApp(
    launchDestination: AppDestination? = null,
    onLaunchDestinationHandled: () -> Unit = {},
    viewModel: CycleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var activeGlossaryTerm by remember { mutableStateOf<GlossaryTerm?>(null) }

    LaunchedEffect(launchDestination) {
        if (launchDestination != null) {
            currentDestination = launchDestination
            onLaunchDestinationHandled()
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onInstallPermissionReturned()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onInstallPermissionReturned()
                viewModel.checkForUpdatesIfDue()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // While the app is in use, re-check for updates every few minutes so a
    // release published mid-session still surfaces without a relaunch.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(5 * 60 * 1000L)
                viewModel.checkForUpdatesIfDue()
            }
        }
    }

    // Keep the home-screen widget in step with cycle and symptom changes made
    // in the app. The snapshot only changes when the visible widget inputs do.
    val widgetContext = LocalContext.current
    var hasAskedNotificationPermissionThisSession by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission state is now updated in Android; the user's daily reminder
        // schedule preference remains unchanged unless they opt in.
    }

    LaunchedEffect(uiState.isLoading, uiState.configuration.hasCompletedOnboarding) {
        if (!uiState.isLoading &&
            uiState.configuration.hasCompletedOnboarding &&
            !hasAskedNotificationPermissionThisSession &&
            !hasNotificationPermission(widgetContext)
        ) {
            hasAskedNotificationPermissionThisSession = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val widgetSnapshot = remember(
        uiState.configuration,
        uiState.symptomLogs,
        uiState.dailyInsight?.targetDate,
        uiState.dailyInsight?.cycleDay,
        uiState.dailyInsight?.phase?.id
    ) {
        buildString {
            append(uiState.configuration.lastPeriodStartDate.toIsoString())
            append('|').append(uiState.configuration.averageCycleLength)
            append('|').append(uiState.configuration.typicalPeriodDuration)
            append('|').append(uiState.configuration.averageLutealLength)
            append('|').append(uiState.configuration.primaryGoal.name)
            append('|').append(uiState.configuration.onHormonalBirthControl)
            append('|').append(uiState.configuration.pastPeriodStarts.joinToString(","))
            append('|').append(uiState.configuration.ovulationDates.joinToString(","))
            append('|').append(uiState.dailyInsight?.cycleDay)
            append('|').append(uiState.dailyInsight?.phase?.id)
            uiState.symptomLogs.forEach { log ->
                append('|').append(log.id).append(':').append(log.dateIso)
                    .append(':').append(log.matchedSymptomTitle)
            }
        }
    }
    LaunchedEffect(widgetSnapshot) {
        if (!uiState.isLoading) {
            CycleWiseWidget().updateAll(widgetContext)
        }
    }

    if (uiState.isLoading) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {}
        return
    }

    if (!uiState.configuration.hasCompletedOnboarding) {
        OnboardingScreen(
            initialConfig = uiState.configuration,
            initialDailyReminder = uiState.dailyReminder,
            onComplete = { lastPeriodStart, cycleLen, periodDur, goal, name, reminderEnabled, reminderHour, reminderMinute ->
                hasAskedNotificationPermissionThisSession = true
                viewModel.completeOnboarding(
                    lastPeriodStartDate = lastPeriodStart,
                    averageCycleLength = cycleLen,
                    typicalPeriodDuration = periodDur,
                    primaryGoal = goal,
                    userName = name,
                    dailyReminderEnabled = reminderEnabled,
                    dailyReminderHour = reminderHour,
                    dailyReminderMinute = reminderMinute
                )
            },
            onSkip = {
                hasAskedNotificationPermissionThisSession = true
                viewModel.skipOnboarding()
            }
        )
        return
    }

    BackHandler(enabled = currentDestination != AppDestination.TODAY) {
        currentDestination = AppDestination.TODAY
    }

    // The Chart tab only exists while charts are enabled in settings.
    val visibleDestinations = AppDestination.entries.filter {
        uiState.showCharts || it != AppDestination.HORMONES
    }
    LaunchedEffect(uiState.showCharts) {
        if (!uiState.showCharts && currentDestination == AppDestination.HORMONES) {
            currentDestination = AppDestination.TODAY
        }
    }

    val activePhase = uiState.dailyInsight?.phase?.id ?: PhaseId.FOLLICULAR
    val phaseColors = phaseColorsFor(activePhase)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp
        val isImeVisible = WindowInsets.isImeVisible
        val showFloatingBottomBar = !useRail && !isImeVisible
        val floatingBarClearance = if (showFloatingBottomBar) 92.dp else 0.dp

        CompositionLocalProvider(LocalFloatingBottomBarPadding provides floatingBarClearance) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = floatingBarClearance)
                )
            },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = NewsreaderFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                letterSpacing = (-0.02).em
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.openSettings() },
                                modifier = Modifier.testTag("top_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Cycle rhythm settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.weight(0.15f))
                        visibleDestinations.forEach { dest ->
                            val selected = dest == currentDestination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = iconForDestination(dest),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = phaseColors.accent,
                                    selectedTextColor = phaseColors.accent,
                                    indicatorColor = phaseColors.container
                                ),
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = currentDestination,
                        transitionSpec = {
                            (fadeIn(animationSpec = CycleMotion.snappyTween()) +
                                scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = CycleMotion.springUi()
                                )) togetherWith
                                fadeOut(animationSpec = CycleMotion.quickTween())
                        },
                        label = "destination_transition"
                    ) { destination ->
                        when (destination) {
                            AppDestination.TODAY -> TodayScreen(
                                uiState = uiState,
                                showCharts = uiState.showCharts,
                                onTermClick = { activeGlossaryTerm = it },
                                onNavigateToHormones = { currentDestination = AppDestination.HORMONES },
                                onNavigateToCare = { currentDestination = AppDestination.CARE },
                                onNavigateToSymptoms = { query ->
                                    if (!query.isNullOrBlank()) {
                                        viewModel.updateSymptomQuery(query)
                                    }
                                    currentDestination = AppDestination.SYMPTOMS
                                },
                                onUpdateNow = {
                                    viewModel.startUpdateDownload { settingsIntent ->
                                        unknownSourcesLauncher.launch(settingsIntent)
                                    }
                                },
                                onDismissUpdate = viewModel::dismissUpdateFromHome,
                                onStartWelcomeSetup = viewModel::startWelcomeSetupFromAwareness,
                                onDismissWelcomeAwareness = viewModel::dismissWelcomeAwareness,
                                onPeriodStartedToday = {
                                    viewModel.markPeriodStartedToday()
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Period start updated to today",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Long
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.undoMarkPeriodStartedToday()
                                        }
                                    }
                                },
                                onPeriodEndedToday = {
                                    viewModel.markPeriodEndedToday()
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            message = "Period end saved — duration learning updated",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                },
                                onResetToToday = viewModel::resetToToday
                            )

                            AppDestination.SYMPTOMS -> SymptomsScreen(
                                uiState = uiState,
                                onQueryChange = viewModel::updateSymptomQuery,
                                onLogSymptom = viewModel::logSymptom,
                                onDeleteLog = viewModel::deleteSymptomLog,
                                onTermClick = { activeGlossaryTerm = it }
                            )

                            AppDestination.CARE -> CareScreen(
                                uiState = uiState,
                                onTermClick = { activeGlossaryTerm = it }
                            )

                            AppDestination.HORMONES -> HormonesScreen(
                                uiState = uiState,
                                onTermClick = { activeGlossaryTerm = it },
                                onSelectDay = viewModel::selectCycleDay,
                                onToggleHormone = viewModel::toggleHormoneVisibility,
                                onOpenSymptoms = { currentDestination = AppDestination.SYMPTOMS },
                                onDeleteLog = viewModel::deleteSymptomLog,
                                onResetToToday = viewModel::resetToToday
                            )
                        }
                    }
                }
            }
        }
        }

        if (showFloatingBottomBar) {
            FloatingBlobBottomBar(
                currentDestination = currentDestination,
                destinations = visibleDestinations,
                activeAccent = phaseColors.accent,
                activeContainer = phaseColors.container,
                iconProvider = ::iconForDestination,
                onSelect = { currentDestination = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (uiState.showSettingsSheet) {
            CycleSettingsBottomSheet(
                currentConfig = uiState.configuration,
                appVersionName = uiState.appVersionName,
                updateState = uiState.updateState,
                dailyReminderEnabled = uiState.dailyReminder.enabled,
                reminderHour = uiState.dailyReminder.hour,
                reminderMinute = uiState.dailyReminder.minute,
                showCharts = uiState.showCharts,
                onToggleDailyReminder = viewModel::setDailyReminderEnabled,
                onSetReminderTime = viewModel::setDailyReminderTime,
                onToggleShowCharts = viewModel::setShowChartsEnabled,
                onUpdateUserName = viewModel::updateUserName,
                onAddPastPeriodStart = viewModel::addPastPeriodStart,
                onRemovePastPeriodStart = viewModel::removePastPeriodStart,
                onAddOvulationDate = viewModel::addOvulationDate,
                onRemoveOvulationDate = viewModel::removeOvulationDate,
                onSave = viewModel::saveCycleConfiguration,
                onReopenOnboarding = viewModel::reopenOnboarding,
                onCheckForUpdates = { viewModel.checkForUpdates(isManual = true) },
                onUpdateNow = {
                    viewModel.startUpdateDownload { settingsIntent ->
                        unknownSourcesLauncher.launch(settingsIntent)
                    }
                },
                onDismiss = viewModel::closeSettings
            )
        }

        activeGlossaryTerm?.let { term ->
            GlossaryBottomSheet(
                term = term,
                onTermChange = { activeGlossaryTerm = it },
                onDismiss = { activeGlossaryTerm = null }
            )
        }
    }
}

private fun iconForDestination(dest: AppDestination, selected: Boolean = false): ImageVector {
    return when (dest) {
        AppDestination.TODAY -> if (selected) Icons.Filled.Spa else Icons.Outlined.Spa
        AppDestination.SYMPTOMS -> if (selected) Icons.Filled.Healing else Icons.Outlined.Healing
        AppDestination.CARE -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
        AppDestination.HORMONES -> if (selected) Icons.Filled.ShowChart else Icons.Outlined.ShowChart
    }
}
