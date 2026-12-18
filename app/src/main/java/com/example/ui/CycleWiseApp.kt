package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.knowledge.GlossaryTerm
import com.example.domain.model.PhaseId
import com.example.ui.components.GlossaryBottomSheet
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
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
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
            onComplete = viewModel::completeOnboarding,
            onSkip = viewModel::skipOnboarding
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

        // Ambient botanical backdrop for Today: full bleed to the screen edges and status bar.
        if (currentDestination == AppDestination.TODAY) {
            Image(
                painter = painterResource(id = R.drawable.img_cycle_botanical_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(maxHeight * 0.45f)
                    .align(Alignment.TopCenter)
                    .alpha(0.5f)
                    .blur(10.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(maxHeight * 0.45f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.10f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = if (currentDestination == AppDestination.TODAY) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = NewsreaderFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                letterSpacing = (-0.02).em
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.openSettings() },
                            modifier = Modifier.testTag("top_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Cycle rhythm settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = if (currentDestination == AppDestination.TODAY) {
                            Color.Transparent
                        } else {
                            MaterialTheme.colorScheme.background
                        }
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    EvenlySpacedBottomBar(
                        currentDestination = currentDestination,
                        destinations = visibleDestinations,
                        activeAccent = phaseColors.accent,
                        activeContainer = phaseColors.container,
                        onSelect = { currentDestination = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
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
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                        },
                        label = "destination_transition"
                    ) { destination ->
                        when (destination) {
                            AppDestination.TODAY -> TodayScreen(
                                uiState = uiState,
                                showCharts = uiState.showCharts,
                                onTermClick = { activeGlossaryTerm = it },
                                onNavigateToHormones = { currentDestination = AppDestination.HORMONES },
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
                                onDismissUpdate = viewModel::dismissUpdateFromHome
                            )

                            AppDestination.SYMPTOMS -> SymptomsScreen(
                                uiState = uiState,
                                onTermClick = { activeGlossaryTerm = it }
                            )

                            AppDestination.CARE -> CareScreen(
                                uiState = uiState
                            )

                            AppDestination.HORMONES -> HormonesScreen(
                                uiState = uiState,
                                onTermClick = { activeGlossaryTerm = it },
                                onSelectDay = viewModel::selectCycleDay,
                                onToggleHormone = viewModel::toggleHormoneVisibility
                            )
                        }
                    }
                }
            }
        }

        if (uiState.showSettingsSheet) {
            CycleSettingsBottomSheet(
                currentConfig = uiState.configuration,
                appVersionName = uiState.appVersionName,
                updateState = uiState.updateState,
                dailyReminderEnabled = uiState.dailyReminder.enabled,
                showCharts = uiState.showCharts,
                onToggleDailyReminder = viewModel::setDailyReminderEnabled,
                onToggleShowCharts = viewModel::setShowChartsEnabled,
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

@Composable
private fun EvenlySpacedBottomBar(
    currentDestination: AppDestination,
    destinations: List<AppDestination>,
    activeAccent: Color,
    activeContainer: Color,
    onSelect: (AppDestination) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bottom_nav_bar"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.7.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val selected = dest == currentDestination
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .widthIn(min = 68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true),
                                role = Role.Tab,
                                onClick = { onSelect(dest) }
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("nav_${dest.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 60.dp, height = 32.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) activeContainer else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForDestination(dest),
                                contentDescription = dest.label,
                                tint = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun iconForDestination(dest: AppDestination): ImageVector {
    return when (dest) {
        AppDestination.TODAY -> Icons.Outlined.Spa
        AppDestination.SYMPTOMS -> Icons.Outlined.Healing
        AppDestination.CARE -> Icons.Outlined.FavoriteBorder
        AppDestination.HORMONES -> Icons.Outlined.ShowChart
    }
}
