package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.knowledge.CycleGlossary
import com.example.data.knowledge.GlossaryTerm
import com.example.data.knowledge.MenstrualHealthReference
import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.data.knowledge.ReproductiveHealthConditions
import com.example.domain.engine.CycleEngine
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.CycleGoal
import com.example.domain.model.SimpleDate
import com.example.domain.search.FuzzySearch
import com.example.ui.LocalFloatingBottomBarPadding
import com.example.ui.components.GlossaryText
import com.example.ui.components.CareItemBottomSheet
import com.example.ui.components.CareSheetItem
import com.example.ui.components.ReferenceEntry
import com.example.ui.components.ReferenceGroup
import com.example.ui.components.ReferenceLibraryBottomSheet
import com.example.ui.components.buildAppNotificationSettingsIntent
import com.example.ui.components.formatReminderTime
import com.example.ui.components.hasNotificationPermission
import com.example.ui.theme.EnforceDarkSystemBarIcons
import com.example.ui.theme.NewsreaderFontFamily
import com.example.ui.theme.phaseColorsFor
import com.example.ui.components.staggeredEntrance
import com.example.ui.viewmodel.CycleUiState
import com.example.ui.viewmodel.UpdateState
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareScreen(
    uiState: CycleUiState,
    onTermClick: (GlossaryTerm) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val insight = uiState.dailyInsight ?: return
    val phaseColors = phaseColorsFor(insight.phase.id)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    val context = LocalContext.current
    var selectedCareItem by remember { mutableStateOf<CareSheetItem?>(null) }
    var selectedReferenceGroup by remember { mutableStateOf<ReferenceGroup?>(null) }
    val healthReference = remember(context) { MenstrualHealthReference.get(context) }
    val referenceGroups = remember(healthReference) {
        val groups = buildReferenceGroups(healthReference)
        val insertAt = groups.indexOfFirst { it.id == "phases" }.takeIf { it >= 0 } ?: groups.size
        groups.take(insertAt) +
            ReproductiveHealthConditions.groups.map { group ->
                ReferenceGroup(
                    id = "rh_${group.id}",
                    title = group.title,
                    entries = group.topics.map { topic -> ReferenceEntry(topic.heading, topic.body) }
                )
            } +
            groups.drop(insertAt)
    }
    var wikiQuery by rememberSaveable { mutableStateOf("") }
    var wikiFilter by rememberSaveable { mutableIntStateOf(0) }
    val wikiFilters = listOf("All", "Hormones", "Cycle Phases", "Body Processes", "Conditions")
    val wikiSourceTerms = remember {
        CycleGlossary.allTerms + ReproductiveHealthConditions.glossaryTerms
    }
    val wikiTerms = remember(wikiQuery, wikiFilter) {
        val query = wikiQuery.trim()
        wikiSourceTerms
            .filter { term -> wikiFilterMatches(term, wikiFilter) }
            .mapNotNull { term ->
                val score = if (query.isBlank()) 0 else wikiSearchScore(term, query)
                if (score == null) null else term to score
            }
            .sortedWith(
                if (query.isBlank()) {
                    compareBy { (term, _) -> term.term.lowercase() }
                } else {
                    compareByDescending<Pair<GlossaryTerm, Int>> { (_, score) -> score }
                        .thenBy { (term, _) -> term.term.lowercase() }
                }
            )
            .map { (term, _) -> term }
    }

    // True wiki A–Z index: letter headers over alphabetically grouped terms.
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val wikiEntries = remember(wikiTerms) {
        wikiTerms
            .groupBy { it.term.firstOrNull()?.uppercaseChar() ?: '#' }
            .entries
            .flatMap { (letter, terms) ->
                listOf(WikiEntry.Header(letter)) + terms.map { WikiEntry.Term(it) }
            }
    }
    val wikiLetterIndex = remember(wikiEntries) {
        val map = linkedMapOf<Char, Int>()
        wikiEntries.forEachIndexed { index, entry ->
            if (entry is WikiEntry.Header && entry.letter !in map) {
                map[entry.letter] = index
            }
        }
        map
    }
    // Lazy items above the first wiki entry: title, spacer, nutrition, spacer,
    // movement, spacer, wiki header, wiki search bar, wiki filter chips, band top fade.
    val wikiSearchItemIndex = 7
    val wikiEntriesStartIndex = 10
    val bandColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val isImeVisible = WindowInsets.isImeVisible
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isWikiSearchFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isWikiSearchFocused, isImeVisible) {
        if (isWikiSearchFocused && isImeVisible) {
            listState.animateScrollToItem(wikiSearchItemIndex)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("care_lazy_list"),
        state = listState,
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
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

        item { Spacer(modifier = Modifier.height(14.dp)) }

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

        item { Spacer(modifier = Modifier.height(14.dp)) }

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

        item { Spacer(modifier = Modifier.height(14.dp)) }

        // Searchable Cycle Wiki index
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp)
                    .staggeredEntrance(4),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "CYCLE WIKI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = "Physiology & hormone index",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Browse or search plain-English explanations for hormones, cycle phases, body processes and reproductive health conditions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.art_care_library),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(68.dp)
                )
            }
        }

        item(key = "wiki_search_bar") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                OutlinedTextField(
                    value = wikiQuery,
                    onValueChange = { wikiQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { state ->
                            isWikiSearchFocused = state.isFocused
                            if (state.isFocused) {
                                scope.launch { listState.animateScrollToItem(wikiSearchItemIndex) }
                            }
                        }
                        .testTag("wiki_search_input"),
                    placeholder = { Text("Search hormones, phases, conditions...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search the wiki"
                        )
                    },
                    trailingIcon = {
                        if (wikiQuery.isNotEmpty()) {
                            IconButton(onClick = { wikiQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    )
                )
            }
        }

        item(key = "wiki_filter_chips") {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                wikiFilters.forEachIndexed { index, label ->
                    FilterChip(
                        selected = wikiFilter == index,
                        onClick = { wikiFilter = index },
                        label = { Text(label) },
                        shape = RoundedCornerShape(50.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = phaseColors.container,
                            selectedLabelColor = phaseColors.onContainer
                        ),
                        modifier = Modifier.testTag("wiki_filter_${label.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        // Wiki band top fade (entries below are individual lazy items so the
        // letter rail can scroll to any letter)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(bandColor.copy(alpha = 0f), bandColor)
                        )
                    )
                    .staggeredEntrance(5)
            )
        }

        if (wikiEntries.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bandColor)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.art_empty_journal),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(88.dp)
                    )
                    Text(
                        text = "No matching terms found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(
                items = wikiEntries,
                key = { _, entry ->
                    when (entry) {
                        is WikiEntry.Header -> "wiki_letter_${entry.letter}"
                        is WikiEntry.Term -> "wiki_term_${entry.term.term}"
                    }
                }
            ) { index, entry ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bandColor)
                ) {
                    when (entry) {
                        is WikiEntry.Header -> {
                            Text(
                                text = entry.letter.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)
                                    .testTag("wiki_letter_${entry.letter}")
                            )
                        }
                        is WikiEntry.Term -> {
                            Column {
                                CareCompactRow(
                                    title = entry.term.term,
                                    tag = entry.term.category,
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onTermClick(entry.term)
                                    }
                                )
                                if (wikiEntries.getOrNull(index + 1) is WikiEntry.Term) {
                                    CareRowDivider()
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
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

        item { Spacer(modifier = Modifier.height(14.dp)) }

        // Health reference library
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .staggeredEntrance(6),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "HEALTH LIBRARY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = "Menstrual health reference",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Plain-language notes on phases, symptoms, products, privacy, and when to ask for help.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }

        item {
            CareBand(modifier = Modifier.staggeredEntrance(7)) {
                referenceGroups.forEachIndexed { index, group ->
                    CareCompactRow(
                        title = group.title,
                        tag = "${group.entries.size} entries",
                        onClick = { selectedReferenceGroup = group }
                    )
                    if (index != referenceGroups.lastIndex) {
                        CareRowDivider()
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp + LocalFloatingBottomBarPadding.current)) }
    }

    // A–Z vertical scrubber slider (iOS Contacts style) with floating popup letter.
    val showWikiRail = !isImeVisible &&
        wikiLetterIndex.isNotEmpty() &&
        listState.firstVisibleItemIndex >= 6 &&
        listState.firstVisibleItemIndex <= wikiEntriesStartIndex + wikiEntries.size
    AnimatedVisibility(
        visible = showWikiRail,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(bottom = LocalFloatingBottomBarPadding.current)
    ) {
        WikiAlphabetScrubber(
            letters = wikiLetterIndex.keys.toList(),
            accentColor = phaseColors.accent,
            onAccentColor = phaseColors.onContainer,
            onSelectLetter = { letter ->
                val target = wikiEntriesStartIndex + (wikiLetterIndex[letter] ?: 0)
                scope.launch { listState.scrollToItem(target) }
            }
        )
    }
    }

    selectedCareItem?.let { item ->
        CareItemBottomSheet(
            item = item,
            onTermClick = onTermClick,
            onDismiss = { selectedCareItem = null }
        )
    }

    selectedReferenceGroup?.let { group ->
        ReferenceLibraryBottomSheet(
            group = group,
            onTermClick = onTermClick,
            onDismiss = { selectedReferenceGroup = null }
        )
    }
}

@Composable
private fun WikiAlphabetScrubber(
    letters: List<Char>,
    accentColor: Color,
    onAccentColor: Color,
    onSelectLetter: (Char) -> Unit
) {
    if (letters.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val currentLetters by rememberUpdatedState(letters)
    val currentOnSelect by rememberUpdatedState(onSelectLetter)

    var railHeightPx by remember { mutableFloatStateOf(1f) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var activeCenterY by remember { mutableFloatStateOf(0f) }
    var isPopupVisible by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var hideTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(hideTrigger, isDragging) {
        if (!isDragging && hideTrigger > 0) {
            delay(420)
            isPopupVisible = false
        }
    }

    fun selectAtY(y: Float) {
        val list = currentLetters
        if (list.isEmpty()) return
        val clampedY = y.coerceIn(0f, railHeightPx.coerceAtLeast(1f))
        val fraction = clampedY / railHeightPx.coerceAtLeast(1f)
        val index = (fraction * list.size).toInt().coerceIn(0, list.lastIndex)
        val letter = list[index]
        activeCenterY = clampedY
        isPopupVisible = true
        if (letter != activeLetter) {
            activeLetter = letter
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnSelect(letter)
        }
    }

    Box(contentAlignment = Alignment.CenterEnd) {
        // Floating popup letter bubble beside the slider
        AnimatedVisibility(
            visible = isPopupVisible && activeLetter != null,
            enter = fadeIn() + scaleIn(initialScale = 0.72f),
            exit = fadeOut() + scaleOut(targetScale = 0.72f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 44.dp)
                .offset {
                    val bubbleHalfPx = 28.dp.roundToPx()
                    val maxY = (railHeightPx - bubbleHalfPx * 2).coerceAtLeast(0f)
                    val topY = (activeCenterY - bubbleHalfPx).coerceIn(0f, maxY)
                    IntOffset(x = 0, y = topY.roundToInt())
                }
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("wiki_scrubber_popup")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = activeLetter?.toString().orEmpty(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = NewsreaderFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Tactile vertical scrubber track
        Box(
            modifier = Modifier
                .padding(end = 4.dp)
                .widthIn(min = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = if (isDragging) 0.96f else 0.88f))
                .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        isDragging = false
                        selectAtY(offset.y)
                        hideTrigger++
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            selectAtY(offset.y)
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            selectAtY(change.position.y)
                        },
                        onDragEnd = {
                            isDragging = false
                            hideTrigger++
                        },
                        onDragCancel = {
                            isDragging = false
                            hideTrigger++
                        }
                    )
                }
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("wiki_letter_rail"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                letters.forEach { letter ->
                    val isActive = isPopupVisible && activeLetter == letter
                    Box(
                        modifier = Modifier
                            .size(width = 20.dp, height = 16.dp)
                            .clip(CircleShape)
                            .background(if (isActive) accentColor else Color.Transparent)
                            .testTag("wiki_rail_$letter"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 10.sp),
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseNutritionSection(
    guide: PhysiologyKnowledgeBase.PhaseNutritionGuide,
    onTermClick: (GlossaryTerm) -> Unit,
    onItemClick: (CareSheetItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(guide.phase) { mutableStateOf(false) }
    CareBand(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "PHASE NUTRITION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = "${guide.phase.name} nourishment",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Image(
                painter = painterResource(id = R.drawable.art_care_nutrition),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(68.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        GlossaryText(
            text = guide.metabolicFocus,
            onTermClick = onTermClick,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("nutrition_guide_toggle")
        ) {
            Text(if (expanded) "Hide foods" else "Show foods")
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column {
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
    }
}

@Composable
private fun PhaseMovementSection(
    guide: PhysiologyKnowledgeBase.PhaseMovementGuide,
    onTermClick: (GlossaryTerm) -> Unit,
    onItemClick: (CareSheetItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(guide.phase) { mutableStateOf(false) }
    CareBand(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsRun,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "PHASE MOVEMENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = "${guide.phase.name} movement",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Image(
                painter = painterResource(id = R.drawable.art_care_movement),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(68.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        GlossaryText(
            text = guide.energyFocus,
            onTermClick = onTermClick,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("movement_guide_toggle")
        ) {
            Text(if (expanded) "Hide movements" else "Show movements")
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column {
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
    }
}

/** One row of the A–Z Cycle Wiki index: a letter header or a glossary term. */
private sealed interface WikiEntry {
    data class Header(val letter: Char) : WikiEntry
    data class Term(val term: GlossaryTerm) : WikiEntry
}

/** Category chip filter for the wiki index (0 = All). */
private fun wikiFilterMatches(term: GlossaryTerm, filter: Int): Boolean = when (filter) {
    1 -> term.category == "Hormone"
    2 -> term.category == "Cycle Phase"
    3 -> term.category == "Body Process" || term.category == "Anatomy"
    4 -> term.category == "Condition"
    else -> true
}

/**
 * Fuzzy relevance for one wiki term: the name matters most, then aliases,
 * then the definition. Returns null when nothing matches.
 */
private fun wikiSearchScore(term: GlossaryTerm, query: String): Int? {
    val nameScore = FuzzySearch.score(query, term.term)?.plus(300)
    val aliasScore = term.aliases
        .mapNotNull { alias -> FuzzySearch.score(query, alias) }
        .maxOrNull()
        ?.plus(150)
    val definitionScore = FuzzySearch.score(query, term.simpleDefinition)?.minus(300)
    return listOfNotNull(nameScore, aliasScore, definitionScore).maxOrNull()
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
    reminderHour: Int = 9,
    reminderMinute: Int = 0,
    showCharts: Boolean,
    onToggleDailyReminder: (Boolean) -> Unit,
    onSetReminderTime: (Int, Int) -> Unit = { _, _ -> },
    onToggleShowCharts: (Boolean) -> Unit,
    onUpdateUserName: (String) -> Unit,
    onAddPastPeriodStart: (SimpleDate) -> Unit = {},
    onRemovePastPeriodStart: (SimpleDate) -> Unit = {},
    onAddOvulationDate: (SimpleDate) -> Unit = {},
    onRemoveOvulationDate: (SimpleDate) -> Unit = {},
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
    var showTimePicker by remember { mutableStateOf(false) }
    var showAddPastPeriodDialog by remember { mutableStateOf(false) }
    var showAddOvulationDialog by remember { mutableStateOf(false) }
    var pastPeriodDraft by remember { mutableStateOf(currentConfig.lastPeriodStartDate.plusDays(-28)) }
    var ovulationDraft by remember { mutableStateOf(SimpleDate.today()) }
    var nameDraft by remember { mutableStateOf("") }

    val previewBoundaries = CycleEngine.computeBoundaries(cycleLength, lutealLength, periodDuration)
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotifPermission by remember { mutableStateOf(hasNotificationPermission(context)) }
    var notificationPermissionDenied by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = hasNotificationPermission(context)
                hasNotifPermission = granted
                if (granted) {
                    notificationPermissionDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            notificationPermissionDenied = false
            onToggleDailyReminder(true)
        } else {
            notificationPermissionDenied = true
        }
    }
    val requestReminderToggle: (Boolean) -> Unit = { enabled ->
        if (enabled && !hasNotificationPermission(context)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onToggleDailyReminder(enabled)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        EnforceDarkSystemBarIcons()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tune your cycle math, reminders, and app preferences.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Cycle Rhythm (draft settings saved by "Save Rhythm")
            SettingsSectionCard(
                title = "CYCLE RHYTHM",
                supportingText = "Applied when you tap Save Rhythm",
                hairline = hairline
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Last Period Start",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = periodStart.toDisplayString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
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
                        TextButton(
                            onClick = { periodStart = SimpleDate.today() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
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

                HorizontalDivider(thickness = 0.7.dp, color = hairline)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    currentConfig.learnedCycleLength?.let { learned ->
                        val variability = currentConfig.cycleLengthVariability
                        val cycleCount = currentConfig.recentCycleLengths.size.coerceAtMost(6)
                        Text(
                            text = buildString {
                                append("Learned from your last $cycleCount cycle${if (cycleCount == 1) "" else "s"}: ~$learned days")
                                if (variability != null) append(" (±$variability)")
                                append(" · ${com.example.domain.engine.CycleLearning.confidenceLabel(currentConfig.cycleConfidence)}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("learned_cycle_length_caption")
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    val learnedDuration = currentConfig.learnedPeriodDuration
                    if (learnedDuration != null) {
                        val periodCount = currentConfig.recentPeriodDurations.size.coerceAtMost(6)
                        Text(
                            text = "Learned from your last $periodCount period${if (periodCount == 1) "" else "s"}: ~$learnedDuration days",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("learned_period_duration_caption")
                        )
                    } else {
                        Text(
                            text = "Tap Period Ended Today during your period to learn this automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    val learnedLuteal = currentConfig.learnedLutealLength
                    if (learnedLuteal != null) {
                        val lutealCount = currentConfig.recentLutealLengths.size.coerceAtMost(6)
                        Text(
                            text = "Learned from $lutealCount confirmed ovulation${if (lutealCount == 1) "" else "s"}: ~$learnedLuteal days",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("learned_luteal_length_caption")
                        )
                    } else {
                        Text(
                            text = "Log an ovulation day in Cycle History to learn this automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(thickness = 0.7.dp, color = hairline)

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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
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
            }

            // 2. Cycle History (editable past period starts & ovulation dates)
            SettingsSectionCard(
                title = "CYCLE HISTORY",
                supportingText = "Used to learn your cycle length, period duration, and luteal phase",
                hairline = hairline
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = currentConfig.lastPeriodStartDate.toDisplayString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Current cycle start",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val sortedHistory = currentConfig.pastPeriodStarts.sortedDescending()
                sortedHistory.forEachIndexed { index, pastDate ->
                    HorizontalDivider(thickness = 0.7.dp, color = hairline)
                    val newerDate = if (index == 0) currentConfig.lastPeriodStartDate else sortedHistory[index - 1]
                    val spanDays = pastDate.daysUntil(newerDate)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pastDate.toDisplayString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (spanDays > 0) "$spanDays days until next period" else "Past period start",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onRemovePastPeriodStart(pastDate) },
                            modifier = Modifier.testTag("remove_past_period_${pastDate.toIsoString()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove ${pastDate.toDisplayString()}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.7.dp, color = hairline)

                TextButton(
                    onClick = {
                        val base = sortedHistory.lastOrNull() ?: currentConfig.lastPeriodStartDate
                        pastPeriodDraft = base.plusDays(-currentConfig.averageCycleLength.coerceIn(21, 35))
                        showAddPastPeriodDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_past_period_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add past period start")
                }

                HorizontalDivider(thickness = 0.7.dp, color = hairline)

                Text(
                    text = "Confirmed ovulation days",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val allStartsAscending = (listOf(currentConfig.lastPeriodStartDate) + currentConfig.pastPeriodStarts)
                    .distinct()
                    .sorted()
                val sortedOvulations = currentConfig.ovulationDates.sortedDescending()
                sortedOvulations.forEach { ovDate ->
                    val nextStart = allStartsAscending.firstOrNull { it > ovDate }
                    val lutealSpan = nextStart?.let { ovDate.daysUntil(it) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ovDate.toDisplayString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    lutealSpan == null -> "Waiting for next period start to measure"
                                    lutealSpan in 10..17 -> "$lutealSpan-day luteal phase"
                                    else -> "$lutealSpan days before next period (outside typical 10–17 days)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onRemoveOvulationDate(ovDate) },
                            modifier = Modifier.testTag("remove_ovulation_${ovDate.toIsoString()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove ovulation ${ovDate.toDisplayString()}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                TextButton(
                    onClick = {
                        ovulationDraft = SimpleDate.today()
                        showAddOvulationDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_ovulation_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log ovulation day")
                }
            }

            // 3. Personal & Reminders (saves immediately)
            SettingsSectionCard(
                title = "PERSONAL & REMINDERS",
                hairline = hairline
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            nameDraft = currentConfig.userName
                            showNameDialog = true
                        }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = currentConfig.userName.ifBlank { "Not set" },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("settings_user_name_value")
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Edit name",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(thickness = 0.7.dp, color = hairline)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                text = "A curious little nudge each day - just enough to make you wonder what's inside.",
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

                    AnimatedVisibility(visible = dailyReminderEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showTimePicker = true }
                                .padding(vertical = 4.dp),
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
                                    text = formatReminderTime(reminderHour, reminderMinute),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("settings_reminder_time_value")
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Change reminder time",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!hasNotifPermission && (notificationPermissionDenied || dailyReminderEnabled)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Notification permission is off. Allow notifications so daily check-ins can reach you.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!notificationPermissionDenied) {
                                    TextButton(
                                        onClick = {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        modifier = Modifier.testTag("settings_reminder_allow_permission")
                                    ) {
                                        Text("Allow")
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        context.startActivity(buildAppNotificationSettingsIntent(context))
                                    },
                                    modifier = Modifier.testTag("settings_reminder_open_settings")
                                ) {
                                    Text("Open settings")
                                }
                            }
                        }
                    }
                }
            }

            // 3. Display (saves immediately)
            SettingsSectionCard(
                title = "DISPLAY",
                hairline = hairline
            ) {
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
            }

            // 4. App & Updates
            SettingsSectionCard(
                title = "APP",
                hairline = hairline
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onReopenOnboarding)
                        .padding(vertical = 4.dp)
                        .testTag("reopen_onboarding_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Welcome Setup",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Walk through the guided setup again",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open welcome setup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(thickness = 0.7.dp, color = hairline)

                AppVersionFooterRow(
                    appVersionName = appVersionName,
                    updateState = updateState,
                    onCheckForUpdates = onCheckForUpdates,
                    onUpdateNow = onUpdateNow
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        HorizontalDivider(thickness = 0.7.dp, color = hairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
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
                    .heightIn(min = 48.dp)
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
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onUpdateUserName(nameDraft)
                            showNameDialog = false
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_name_input")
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

    if (showTimePicker) {
        val timeState = androidx.compose.material3.rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder time") },
            text = {
                androidx.compose.material3.TimePicker(state = timeState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSetReminderTime(timeState.hour, timeState.minute)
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

    if (showAddPastPeriodDialog) {
        val latestAllowed = currentConfig.lastPeriodStartDate.plusDays(-1)
        AlertDialog(
            onDismissRequest = { showAddPastPeriodDialog = false },
            title = { Text("Add past period start") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Choose a date before ${currentConfig.lastPeriodStartDate.toDisplayString()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = { pastPeriodDraft = pastPeriodDraft.plusDays(-1) },
                            modifier = Modifier.testTag("past_period_minus_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day"
                            )
                        }
                        Text(
                            text = pastPeriodDraft.toDisplayString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("past_period_draft_value")
                        )
                        IconButton(
                            onClick = {
                                val next = pastPeriodDraft.plusDays(1)
                                if (next <= latestAllowed) pastPeriodDraft = next
                            },
                            modifier = Modifier.testTag("past_period_plus_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next day"
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = { pastPeriodDraft = pastPeriodDraft.plusDays(-7) }
                        ) { Text("-1 wk") }
                        TextButton(
                            onClick = {
                                val next = pastPeriodDraft.plusDays(7)
                                pastPeriodDraft = if (next <= latestAllowed) next else latestAllowed
                            }
                        ) { Text("+1 wk") }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (pastPeriodDraft <= latestAllowed) {
                            onAddPastPeriodStart(pastPeriodDraft)
                        }
                        showAddPastPeriodDialog = false
                    },
                    modifier = Modifier.testTag("confirm_add_past_period")
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPastPeriodDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddOvulationDialog) {
        val today = SimpleDate.today()
        AlertDialog(
            onDismissRequest = { showAddOvulationDialog = false },
            title = { Text("Log ovulation day") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pick the day you had a positive ovulation test or confirmed thermal shift. Once the next period starts, CycleWise learns your luteal phase length.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = { ovulationDraft = ovulationDraft.plusDays(-1) },
                            modifier = Modifier.testTag("ovulation_minus_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day"
                            )
                        }
                        Text(
                            text = ovulationDraft.toDisplayString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("ovulation_draft_value")
                        )
                        IconButton(
                            onClick = {
                                val next = ovulationDraft.plusDays(1)
                                if (next <= today) ovulationDraft = next
                            },
                            modifier = Modifier.testTag("ovulation_plus_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next day"
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { ovulationDraft = ovulationDraft.plusDays(-7) }) {
                            Text("-1 wk")
                        }
                        TextButton(onClick = { ovulationDraft = today }) {
                            Text("Today")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (ovulationDraft <= today) {
                            onAddOvulationDate(ovulationDraft)
                        }
                        showAddOvulationDialog = false
                    },
                    modifier = Modifier.testTag("confirm_add_ovulation")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddOvulationDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    hairline: Color,
    supportingText: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, hairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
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
                if (updateState is UpdateState.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (updateState is UpdateState.Checking) "Checking for updates…" else "Check for updates"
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

            is UpdateState.Failed -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = "Couldn't check for updates. Check your connection and try again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("update_status_failed")
                    )
                }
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

private fun buildReferenceGroups(ref: MenstrualHealthReference): List<ReferenceGroup> {
    val urgencyLabel = mapOf(
        "routine_clinical_review" to "routine check-in",
        "clinical_review" to "talk to a clinician",
        "prompt_clinical_review" to "prompt medical advice"
    )
    return listOf(
        ReferenceGroup(
            id = "about",
            title = "About this library",
            entries = listOf(
                ReferenceEntry("What it's for", ref.intendedUse),
                ReferenceEntry("What it's not for", ref.notFor)
            ) + ref.importantNotes.map { note -> ReferenceEntry(null, note) }
        ),
        ReferenceGroup(
            id = "warning_signs",
            title = "When to ask for help",
            entries = ref.warningSigns.map { sign ->
                val urgency = urgencyLabel[sign.urgency] ?: sign.urgency.replace('_', ' ')
                ReferenceEntry(sign.label, "${sign.recommendation} ($urgency)")
            }
        ),
        ReferenceGroup(
            id = "phases",
            title = "Cycle phases explained",
            entries = ref.phases.map { phase ->
                ReferenceEntry(
                    phase.label,
                    "${phase.description}\n\n${phase.timing}\n\n${phase.trackerNote}"
                )
            }
        ),
        ReferenceGroup(
            id = "symptoms",
            title = "Common symptoms",
            entries = ref.symptoms.map { symptom ->
                ReferenceEntry(symptom.label, "${symptom.description} ${symptom.possibleTiming}")
            }
        ),
        ReferenceGroup(
            id = "flow",
            title = "Flow levels",
            entries = ref.flowLevels.map { flow ->
                ReferenceEntry(flow.label, "${flow.description} ${flow.measurement}")
            }
        ),
        ReferenceGroup(
            id = "products",
            title = "Menstrual products & hygiene",
            entries = ref.products.map { product -> ReferenceEntry(product.label, product.notes) }
        ),
        ReferenceGroup(
            id = "guides",
            title = "Guides & topics",
            entries = ref.wikiArticles.map { article -> ReferenceEntry(article.title, article.summary) }
        ),
        ReferenceGroup(
            id = "words",
            title = "Words to know",
            entries = ref.glossary.map { entry -> ReferenceEntry(entry.term, entry.definition) }
        ),
        ReferenceGroup(
            id = "tracking",
            title = "What a tracker can record",
            entries = ref.trackingFields.map { field ->
                ReferenceEntry(
                    field.field.replace('_', ' '),
                    "${field.description} (${field.type}, ${field.required})"
                )
            }
        ),
        ReferenceGroup(
            id = "privacy",
            title = "Privacy & your data",
            entries = ref.privacyRecommendations.map { recommendation ->
                ReferenceEntry(null, recommendation)
            }
        ),
        ReferenceGroup(
            id = "sources",
            title = "Sources",
            entries = ref.sources.map { source ->
                ReferenceEntry(
                    "${source.organization}: ${source.title}",
                    "${source.published}\n${source.url}"
                )
            }
        )
    )
}
