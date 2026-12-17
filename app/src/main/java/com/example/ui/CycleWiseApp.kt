package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CareScreen
import com.example.ui.screens.CycleSettingsBottomSheet
import com.example.ui.screens.HormonesScreen
import com.example.ui.screens.SymptomsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.CycleViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CycleWiseApp(
    viewModel: CycleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    if (currentDestination != AppDestination.TODAY) {
        BackHandler {
            currentDestination = AppDestination.TODAY
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        navigationIcon = {
                            AnimatedVisibility(
                                visible = currentDestination != AppDestination.TODAY && uiState.dailyInsight != null,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                uiState.dailyInsight?.let { insight ->
                                    val phaseColors = phaseColorsFor(insight.phase.id)
                                    Surface(
                                        onClick = { currentDestination = AppDestination.TODAY },
                                        color = phaseColors.container,
                                        shape = RoundedCornerShape(50.dp),
                                        modifier = Modifier
                                            .padding(start = 12.dp)
                                            .testTag("topbar_day_pill")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "D${insight.cycleDay} · ${insight.phase.id.shortLabel}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = phaseColors.onContainer
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        title = {
                            Text(
                                text = "CycleWise",
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.openSettings() },
                                modifier = Modifier.testTag("top_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Cycle rhythm settings"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(thickness = 0.7.dp, color = hairline)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = iconForDestination(dest, selected),
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = iconForDestination(dest, selected),
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                            )
                        }
                    }
                }

                when (currentDestination) {
                    AppDestination.TODAY -> TodayScreen(
                        uiState = uiState,
                        onSelectDay = viewModel::selectCycleDay,
                        onStepDay = viewModel::stepCycleDay,
                        onResetToToday = viewModel::resetToToday,
                        onNavigateToHormones = { currentDestination = AppDestination.HORMONES },
                        onNavigateToSymptoms = { query ->
                            if (!query.isNullOrBlank()) viewModel.updateSymptomQuery(query)
                            currentDestination = AppDestination.SYMPTOMS
                        },
                        onOpenSettings = viewModel::openSettings,
                        modifier = Modifier.weight(1f)
                    )

                    AppDestination.HORMONES -> HormonesScreen(
                        uiState = uiState,
                        onSelectDay = viewModel::selectCycleDay,
                        onToggleHormone = viewModel::toggleHormoneVisibility,
                        modifier = Modifier.weight(1f)
                    )

                    AppDestination.SYMPTOMS -> SymptomsScreen(
                        uiState = uiState,
                        onQueryChange = viewModel::updateSymptomQuery,
                        onLogSymptom = { match ->
                            viewModel.logSymptom(match)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Logged \"${match.symptom.symptom}\" for Day ${uiState.selectedCycleDay}")
                            }
                        },
                        onDeleteLog = viewModel::deleteSymptomLog,
                        onAskDeepQuestion = viewModel::askDeepQuestion,
                        onDismissDeepAnswer = viewModel::dismissDeepAnswer,
                        modifier = Modifier.weight(1f)
                    )

                    AppDestination.CARE -> CareScreen(
                        uiState = uiState,
                        onOpenSettings = viewModel::openSettings,
                        onPartnerTipCopied = {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Partner care tip copied")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (uiState.showSettingsSheet) {
            CycleSettingsBottomSheet(
                currentConfig = uiState.configuration,
                onSave = viewModel::saveCycleConfiguration,
                onDismiss = viewModel::closeSettings
            )
        }
    }
}

private fun iconForDestination(dest: AppDestination, selected: Boolean): ImageVector {
    return when (dest) {
        AppDestination.TODAY -> if (selected) Icons.Filled.Spa else Icons.Outlined.Spa
        AppDestination.HORMONES -> if (selected) Icons.Filled.ShowChart else Icons.Outlined.ShowChart
        AppDestination.SYMPTOMS -> if (selected) Icons.Filled.Healing else Icons.Outlined.Healing
        AppDestination.CARE -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    }
}
