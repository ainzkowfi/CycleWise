package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.FontRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.MainActivity
import com.example.R
import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.data.local.CycleDatabase
import com.example.data.local.CyclePreferencesRepository
import com.example.data.repository.CycleRepository
import com.example.data.local.DailySignalEntity
import com.example.data.local.SymptomLogEntity
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.CycleConfiguration
import com.example.domain.model.DailyInsight
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate
import com.example.domain.model.SubPhaseId
import com.example.domain.model.SymptomEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class WidgetPalette(
    val accent: Color,
    val soft: Color,
    val tintEnd: Color,
    val deep: Color,
    val glow: Color
)

private data class WidgetQuickLogOption(
    val symptomId: String,
    val label: String,
    val entry: SymptomEntry
)

private data class WidgetData(
    val insight: DailyInsight,
    val palette: WidgetPalette,
    val options: List<WidgetQuickLogOption>,
    val selectedSymptomIds: Set<String>
)

private class RenderedImage(
    val bitmap: Bitmap,
    val widthDp: Float,
    val heightDp: Float
)

private val SymptomIdKey = ActionParameters.Key<String>("cyclewise_widget_symptom_id")
private val FeedbackMessageKey = stringPreferencesKey("feedback_message")
private val FeedbackPositiveKey = stringPreferencesKey("feedback_kind")
private val FeedbackAtKey = longPreferencesKey("feedback_at_ms")
private const val FEEDBACK_HINT_MS = 3_000L

private val feedbackScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val clearFeedbackJobs = ConcurrentHashMap<String, Job>()

private val InkPrimary = Color(0xFF231A17)
private val InkSecondary = Color(0xFF5E4F49)
private val CardBase = Color(0xFFFFFCF7)

private val widgetQuickLogDefinitions = listOf(
    "luteal_bloating" to "Bloating",
    "cravings_hunger" to "Cravings",
    "pms_mood_sleep" to "Moody",
    "rising_focus" to "Calm"
)

private fun paletteFor(phaseId: PhaseId): WidgetPalette = when (phaseId) {
    PhaseId.MENSTRUAL -> WidgetPalette(
        accent = Color(0xFFB85348),
        soft = Color(0xFFF6E2DE),
        tintEnd = Color(0xFFFBEEEC),
        deep = Color(0xFF6E2720),
        glow = Color(0xFFDF9389)
    )
    PhaseId.FOLLICULAR -> WidgetPalette(
        accent = Color(0xFF4B6E57),
        soft = Color(0xFFE0ECE3),
        tintEnd = Color(0xFFEEF5F0),
        deep = Color(0xFF213D2B),
        glow = Color(0xFF8EB89D)
    )
    PhaseId.OVULATORY -> WidgetPalette(
        accent = Color(0xFFC5802B),
        soft = Color(0xFFF9EAD2),
        tintEnd = Color(0xFFFDF4E5),
        deep = Color(0xFF623D0A),
        glow = Color(0xFFE5B572)
    )
    PhaseId.LUTEAL -> WidgetPalette(
        accent = Color(0xFF76557E),
        soft = Color(0xFFEFE4F2),
        tintEnd = Color(0xFFF7F0F9),
        deep = Color(0xFF412548),
        glow = Color(0xFFB593BE)
    )
}

private fun phaseNumber(phaseId: PhaseId): Int = when (phaseId) {
    PhaseId.MENSTRUAL -> 1
    PhaseId.FOLLICULAR -> 2
    PhaseId.OVULATORY -> 3
    PhaseId.LUTEAL -> 4
}

private fun shortSubtitleFor(insight: DailyInsight): String = when {
    insight.onHormonalBirthControl && insight.isOverdue -> "Waiting for bleed"
    insight.onHormonalBirthControl -> "Steady baseline"
    insight.isOverdue && insight.daysLate > 0 -> "No period logged yet"
    insight.isOverdue -> "Period expected today"
    insight.subPhaseId == SubPhaseId.MENSTRUAL_EARLY -> "Rest & reset"
    insight.subPhaseId == SubPhaseId.MENSTRUAL_LATE -> "Gentle renewal"
    insight.subPhaseId == SubPhaseId.FOLLICULAR_EARLY -> "Rising clarity"
    insight.subPhaseId == SubPhaseId.FOLLICULAR_LATE -> "Building energy"
    insight.subPhaseId == SubPhaseId.OVULATORY_PEAK -> "Peak fertile glow"
    insight.subPhaseId == SubPhaseId.LUTEAL_EARLY -> "Steady & calm"
    else -> "Extra rest & ease"
}

private fun headlineFor(insight: DailyInsight): String = when {
    insight.isOverdue -> "Late Luteal"
    else -> insight.phase.name
}

private fun statusLabelFor(insight: DailyInsight): String = when {
    insight.isOverdue && insight.daysLate > 0 ->
        "${insight.daysLate} ${if (insight.daysLate == 1) "DAY" else "DAYS"} LATE"
    insight.isOverdue -> "PERIOD EXPECTED"
    else -> "DAYS ${insight.phaseDayRange.first}–${insight.phaseDayRange.last}"
}

private fun noteCopyFor(insight: DailyInsight): String = when {
    insight.onHormonalBirthControl && insight.isOverdue ->
        "Log the date once your next bleed begins."
    insight.isOverdue ->
        "Symptoms without bleeding can happen when ovulation is delayed."
    else -> insight.headline
}

private suspend fun loadWidgetRepository(context: Context): CycleRepository {
    val appContext = context.applicationContext
    val prefs = CyclePreferencesRepository(appContext)
    val db = CycleDatabase.getInstance(appContext)
    return CycleRepository(prefs, db.symptomLogDao(), db.dailySignalDao())
}

private fun buildWidgetData(
    config: CycleConfiguration,
    signals: List<DailySignalEntity>,
    logs: List<SymptomLogEntity>,
    repository: CycleRepository
): WidgetData {
    val today = SimpleDate.today()
    val insight = repository.calculateInsightForDate(config, today, signals)

    val entriesById = PhysiologyKnowledgeBase.allSymptoms.associateBy { it.id }
    val options = widgetQuickLogDefinitions.mapNotNull { (symptomId, label) ->
        entriesById[symptomId]?.let { entry ->
            WidgetQuickLogOption(symptomId = symptomId, label = label, entry = entry)
        }
    }
    val todayIso = today.toIsoString()
    val selectedTitles = logs
        .filter { it.dateIso == todayIso }
        .map { it.matchedSymptomTitle }
        .toSet()
    val selectedIds = options
        .filter { selectedTitles.contains(it.entry.symptom) }
        .map { it.symptomId }
        .toSet()

    return WidgetData(
        insight = insight,
        palette = paletteFor(insight.phase.id),
        options = options,
        selectedSymptomIds = selectedIds
    )
}

private suspend fun loadWidgetData(context: Context): WidgetData {
    val appContext = context.applicationContext
    val prefs = CyclePreferencesRepository(appContext)
    val db = CycleDatabase.getInstance(appContext)
    val repository = CycleRepository(prefs, db.symptomLogDao(), db.dailySignalDao())
    val config = prefs.configurationFlow.first()
    val signals = db.dailySignalDao().observeAllSignals().first()
    val logs = db.symptomLogDao().observeAllLogs().first()
    return buildWidgetData(config, signals, logs, repository)
}

class CycleWiseWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val prefs = CyclePreferencesRepository(appContext)
        val db = CycleDatabase.getInstance(appContext)
        val repository = CycleRepository(prefs, db.symptomLogDao(), db.dailySignalDao())
        val initialData = buildWidgetData(
            config = prefs.configurationFlow.first(),
            signals = db.dailySignalDao().observeAllSignals().first(),
            logs = db.symptomLogDao().observeAllLogs().first(),
            repository = repository
        )
        // Observe live Room + DataStore updates so chip fills stay in sync
        // instantaneously while the Glance session stays alive.
        val dataFlow = combine(
            prefs.configurationFlow,
            db.dailySignalDao().observeAllSignals(),
            db.symptomLogDao().observeAllLogs()
        ) { config, signals, logs ->
            buildWidgetData(config, signals, logs, repository)
        }
        provideContent {
            val data by dataFlow.collectAsState(initial = initialData)
            CycleWiseWidgetContent(data)
        }
    }
}

class CycleWiseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CycleWiseWidget()
}

class ToggleWidgetSymptomAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val symptomId = parameters[SymptomIdKey] ?: return
        val appContext = context.applicationContext
        val repository = loadWidgetRepository(appContext)
        val data = loadWidgetData(appContext)
        val entry = PhysiologyKnowledgeBase.allSymptoms.firstOrNull { it.id == symptomId } ?: return
        val match = SymptomMatcher.matchSymptom("", data.insight)
            .firstOrNull { it.symptom.id == symptomId }
            ?: SymptomMatcher.matchSymptom(entry.symptom, data.insight)
                .firstOrNull { it.symptom.id == symptomId }
            ?: return
        val logged = repository.toggleSymptomLog(
            insight = data.insight,
            query = entry.symptom,
            match = match
        )
        val label = widgetQuickLogDefinitions.firstOrNull { it.first == symptomId }?.second
            ?: entry.symptom
        val message = if (logged) "$label logged" else "$label removed"
        val stamp = System.currentTimeMillis()

        // Cancel any pending clear immediately and overwrite the popup without
        // blocking the action loop, so rapid taps update instantaneously.
        val widgetKey = glanceId.toString()
        clearFeedbackJobs.remove(widgetKey)?.cancel()
        updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[FeedbackMessageKey] = message
            prefs[FeedbackPositiveKey] = if (logged) "added" else "removed"
            prefs[FeedbackAtKey] = stamp
        }
        CycleWiseWidget().update(appContext, glanceId)

        clearFeedbackJobs[widgetKey] = feedbackScope.launch {
            delay(FEEDBACK_HINT_MS)
            updateAppWidgetState(appContext, glanceId) { prefs ->
                if (prefs[FeedbackAtKey] == stamp) {
                    prefs.remove(FeedbackMessageKey)
                    prefs.remove(FeedbackPositiveKey)
                    prefs.remove(FeedbackAtKey)
                }
            }
            CycleWiseWidget().update(appContext, glanceId)
            clearFeedbackJobs.remove(widgetKey)
        }
    }
}

@Composable
private fun CycleWiseWidgetContent(data: WidgetData) {
    val context = LocalContext.current
    val size = LocalSize.current
    val insight = data.insight
    val palette = data.palette
    val density = remember(context) { context.resources.displayMetrics.density }
    // Keep RemoteViews IPC memory well under launcher limits on high-DPI phones.
    val bgScale = remember(density) { density.coerceAtMost(1.75f) }
    val uiScale = remember(density) { density.coerceAtMost(2.25f) }

    val cardW = max(180f, size.width.value)
    val cardH = max(100f, size.height.value)
    val useTwoByTwo = cardH >= 150f
    val isCompact = cardH < 158f
    val padX = if (isCompact) 14f else 16f
    val padY = if (isCompact) 10f else 12f
    val innerW = max(140f, cardW - padX * 2f)
    val innerH = max(78f, cardH - padY * 2f)

    val chipColGap = if (useTwoByTwo) 8f else 6f
    val chipRowGap = if (useTwoByTwo) 6f else 0f
    val chipH = when {
        useTwoByTwo && cardH >= 210f -> 34f
        useTwoByTwo && cardH >= 180f -> 31f
        useTwoByTwo -> 29f
        cardH < 126f -> 28f
        else -> 30f
    }
    val chipW = if (useTwoByTwo) {
        max(60f, (innerW - chipColGap) / 2f)
    } else {
        max(36f, (innerW - chipColGap * 3f) / 4f)
    }
    val chipsBlockH = if (useTwoByTwo) chipH * 2f + chipRowGap else chipH

    val ringSize = when {
        isCompact -> (innerH - chipsBlockH - 8f).coerceIn(44f, 58f)
        cardH >= 210f -> 60f
        else -> 54f
    }
    val ringGap = if (isCompact) 11f else 14f
    val rightW = max(96f, innerW - ringSize - ringGap)

    val availableForNote = innerH - ringSize - chipsBlockH - 16f
    val showNote = !isCompact && availableForNote >= 34f
    val noteMaxLines = if (availableForNote >= 52f) 2 else 1

    val progress = remember(insight.cycleDay, insight.cycleLength, insight.isOverdue) {
        if (insight.isOverdue) 1f
        else (insight.cycleDay.toFloat() / insight.cycleLength.toFloat()).coerceIn(0f, 1f)
    }

    val backgroundBitmap = remember(cardW, cardH, palette, bgScale) {
        createBackgroundBitmap(
            widthDp = cardW,
            heightDp = cardH,
            palette = palette,
            scale = bgScale,
            cornerDp = if (isCompact) 24f else 28f
        )
    }

    val ringBitmap = remember(ringSize, progress, palette, uiScale, insight.cycleDay, insight.isOverdue) {
        createCycleRingBitmap(
            context = context,
            sizeDp = ringSize,
            progress = progress,
            cycleDay = insight.cycleDay,
            isOverdue = insight.isOverdue,
            palette = palette,
            scale = uiScale
        )
    }

    val statusText = statusLabelFor(insight)
    val statusImage = remember(statusText, rightW, isCompact, palette, uiScale) {
        createTextImage(
            context = context,
            text = statusText,
            fontRes = R.font.inter,
            sizeSp = if (isCompact) 10f else 10.8f,
            color = palette.accent,
            bold = true,
            letterSpacingEm = 0.06f,
            scale = uiScale,
            tabular = true,
            maxWidthDp = rightW
        )
    }

    val headlineText = headlineFor(insight)
    val headlineImage = remember(headlineText, rightW, isCompact, uiScale) {
        createTextImage(
            context = context,
            text = headlineText,
            fontRes = R.font.newsreader,
            sizeSp = if (isCompact) 21f else 25.5f,
            color = InkPrimary,
            bold = true,
            letterSpacingEm = -0.02f,
            scale = uiScale,
            tabular = true,
            maxWidthDp = rightW
        )
    }

    val subtitleText = shortSubtitleFor(insight)
    val subtitleImage = remember(subtitleText, rightW, isCompact, uiScale) {
        createTextImage(
            context = context,
            text = subtitleText,
            fontRes = R.font.inter,
            sizeSp = if (isCompact) 11.5f else 13f,
            color = InkSecondary,
            bold = false,
            scale = uiScale,
            maxWidthDp = rightW
        )
    }

    val noteText = noteCopyFor(insight)
    val noteImage = remember(showNote, innerW, noteText, noteMaxLines, palette, uiScale) {
        if (!showNote) null
        else createNoteStripBitmap(
            context = context,
            widthDp = innerW,
            text = noteText,
            maxLines = noteMaxLines,
            palette = palette,
            scale = uiScale
        )
    }

    val sharedChipTextSp = remember(chipW, chipH, uiScale) {
        computeSharedChipTextSp(
            context = context,
            labels = data.options.map { it.label },
            chipWidthDp = chipW,
            chipHeightDp = chipH,
            scale = uiScale
        )
    }
    val selectedIdsKey = remember(data.selectedSymptomIds) {
        data.selectedSymptomIds.sorted().joinToString(",")
    }
    val chipBitmaps = remember(chipW, chipH, sharedChipTextSp, selectedIdsKey, palette, uiScale) {
        data.options.associate { option ->
            option.symptomId to createChipBitmap(
                context = context,
                label = option.label,
                widthDp = chipW,
                heightDp = chipH,
                selected = option.symptomId in data.selectedSymptomIds,
                textSizeSp = sharedChipTextSp,
                palette = palette,
                scale = uiScale
            )
        }
    }

    val feedbackPrefs = currentState<Preferences>()
    val feedbackMessage = feedbackPrefs[FeedbackMessageKey]
    val feedbackKind = feedbackPrefs[FeedbackPositiveKey]
    val feedbackAt = feedbackPrefs[FeedbackAtKey] ?: 0L
    val showFeedback = !feedbackMessage.isNullOrBlank() &&
        (System.currentTimeMillis() - feedbackAt) in 0 until FEEDBACK_HINT_MS
    val hintImage = remember(feedbackMessage, feedbackKind, palette, uiScale) {
        if (feedbackMessage.isNullOrBlank()) null
        else createHintBitmap(
            context = context,
            text = feedbackMessage,
            positive = feedbackKind != "removed",
            palette = palette,
            scale = uiScale
        )
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.TopStart
    ) {
        Image(
            provider = ImageProvider(backgroundBitmap),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = padX.dp, vertical = padY.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(ringBitmap),
                    contentDescription = "Day ${insight.cycleDay} of ${insight.cycleLength}",
                    modifier = GlanceModifier.size(ringSize.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = GlanceModifier.width(ringGap.dp))

                Column(modifier = GlanceModifier.width(rightW.dp)) {
                    Image(
                        provider = ImageProvider(statusImage.bitmap),
                        contentDescription = statusText,
                        modifier = GlanceModifier
                            .width(statusImage.widthDp.dp)
                            .height(statusImage.heightDp.dp),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(modifier = GlanceModifier.height(if (isCompact) 1.dp else 2.dp))

                    Image(
                        provider = ImageProvider(headlineImage.bitmap),
                        contentDescription = headlineText,
                        modifier = GlanceModifier
                            .width(headlineImage.widthDp.dp)
                            .height(headlineImage.heightDp.dp),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(modifier = GlanceModifier.height(1.dp))

                    Image(
                        provider = ImageProvider(subtitleImage.bitmap),
                        contentDescription = subtitleText,
                        modifier = GlanceModifier
                            .width(subtitleImage.widthDp.dp)
                            .height(subtitleImage.heightDp.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            if (noteImage != null) {
                Spacer(modifier = GlanceModifier.defaultWeight())
                Image(
                    provider = ImageProvider(noteImage.bitmap),
                    contentDescription = noteText,
                    modifier = GlanceModifier
                        .width(noteImage.widthDp.dp)
                        .height(noteImage.heightDp.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            val rows = if (useTwoByTwo) data.options.chunked(2) else listOf(data.options)
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                rows.forEachIndexed { rowIndex, rowOptions ->
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowOptions.forEachIndexed { index, option ->
                            val bitmap = chipBitmaps[option.symptomId]
                            val isSelected = option.symptomId in data.selectedSymptomIds
                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .height(chipH.dp)
                                    .clickable(
                                        actionRunCallback<ToggleWidgetSymptomAction>(
                                            actionParametersOf(SymptomIdKey to option.symptomId)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        provider = ImageProvider(bitmap),
                                        contentDescription = if (isSelected) "${option.label}, logged" else "Log ${option.label}",
                                        modifier = GlanceModifier
                                            .width(chipW.dp)
                                            .height(chipH.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                            if (index != rowOptions.lastIndex) {
                                Spacer(modifier = GlanceModifier.width(chipColGap.dp))
                            }
                        }
                    }
                    if (rowIndex != rows.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(chipRowGap.dp))
                    }
                }
            }
        }

        if (showFeedback && hintImage != null) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(bottom = (padY + chipsBlockH + 8f).dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Image(
                    provider = ImageProvider(hintImage.bitmap),
                    contentDescription = feedbackMessage,
                    modifier = GlanceModifier
                        .width(hintImage.widthDp.dp)
                        .height(hintImage.heightDp.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

private fun dp(value: Float, scale: Float): Float = value * scale

private fun typefaceFor(context: Context, @FontRes fontRes: Int, bold: Boolean): Typeface {
    val base = ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT
    return if (bold) Typeface.create(base, Typeface.BOLD) else base
}

private fun createBackgroundBitmap(
    widthDp: Float,
    heightDp: Float,
    palette: WidgetPalette,
    scale: Float,
    cornerDp: Float
): Bitmap {
    val w = max(1, (widthDp * scale).roundToInt())
    val h = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = dp(cornerDp, scale)
    val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())

    val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(clip)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            CardBase.toArgb(),
            palette.tintEnd.toArgb(),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(rect, bgPaint)

    val glowRadius = max(w, h) * 0.65f
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w * 0.92f, h * 0.08f, glowRadius,
            palette.glow.copy(alpha = 0.24f).toArgb(),
            Color.Transparent.toArgb(),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(w * 0.92f, h * 0.08f, glowRadius, glowPaint)

    val ringGlowRadius = min(w, h) * 0.55f
    val ringGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w * 0.16f, h * 0.36f, ringGlowRadius,
            palette.soft.copy(alpha = 0.52f).toArgb(),
            Color.Transparent.toArgb(),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(w * 0.16f, h * 0.36f, ringGlowRadius, ringGlowPaint)

    canvas.restore()

    val borderWidth = dp(1f, scale)
    val borderInset = borderWidth / 2f
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderWidth
        color = lerp(Color.White, palette.accent, 0.24f).copy(alpha = 0.72f).toArgb()
    }
    canvas.drawRoundRect(
        RectF(borderInset, borderInset, w - borderInset, h - borderInset),
        radius - borderInset,
        radius - borderInset,
        borderPaint
    )
    return bitmap
}

private fun createCycleRingBitmap(
    context: Context,
    sizeDp: Float,
    progress: Float,
    cycleDay: Int,
    isOverdue: Boolean,
    palette: WidgetPalette,
    scale: Float
): Bitmap {
    val sizePx = max(1, (sizeDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val strokePx = dp(if (sizeDp < 52f) 4.4f else 5.2f, scale)
    val inset = strokePx / 2f + dp(1.5f, scale)
    val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)

    val innerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.White.copy(alpha = 0.82f).toArgb()
    }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, (sizePx / 2f) - inset - strokePx * 0.35f, innerFill)

    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        color = palette.accent.copy(alpha = 0.16f).toArgb()
    }
    canvas.drawArc(rect, 0f, 360f, false, trackPaint)

    val clamped = progress.coerceIn(0f, 1f)
    if (clamped > 0f) {
        val sweep = 360f * clamped
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            color = palette.accent.toArgb()
        }
        canvas.drawArc(rect, -90f, sweep, false, progressPaint)

        if (!isOverdue && clamped < 0.99f) {
            val angleRad = (-90.0 + sweep) * PI / 180.0
            val ringRadius = rect.width() / 2f
            val cx = rect.centerX() + (ringRadius * cos(angleRad)).toFloat()
            val cy = rect.centerY() + (ringRadius * sin(angleRad)).toFloat()
            val outerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.White.toArgb()
                style = Paint.Style.FILL
            }
            val innerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, strokePx * 0.62f, outerDot)
            canvas.drawCircle(cx, cy, strokePx * 0.38f, innerDot)
        }
    }

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = dp(max(8f, sizeDp * 0.145f), scale)
        color = InkSecondary.toArgb()
        textAlign = Paint.Align.CENTER
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            letterSpacing = 0.08f
        }
    }

    val numText = cycleDay.toString()
    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.newsreader, bold = true)
        textSize = dp(sizeDp * if (numText.length >= 3) 0.30f else 0.37f, scale)
        color = InkPrimary.toArgb()
        textAlign = Paint.Align.CENTER
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            fontFeatureSettings = "tnum"
        }
    }

    val labelBounds = Rect()
    labelPaint.getTextBounds("DAY", 0, 3, labelBounds)
    val numBounds = Rect()
    numPaint.getTextBounds(numText, 0, numText.length, numBounds)

    val blockGap = dp(if (sizeDp < 52f) 2.5f else 3.5f, scale)
    val totalBlockH = labelBounds.height() + blockGap + numBounds.height()
    val topY = (sizePx - totalBlockH) / 2f

    canvas.drawText("DAY", sizePx / 2f, topY - labelBounds.top, labelPaint)
    canvas.drawText(
        numText,
        sizePx / 2f,
        topY + labelBounds.height() + blockGap - numBounds.top,
        numPaint
    )

    return bitmap
}

private fun createPhasePillBitmap(
    context: Context,
    text: String,
    palette: WidgetPalette,
    scale: Float,
    heightDp: Float
): RenderedImage {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = dp(if (heightDp >= 23f) 11.2f else 10f, scale)
        color = palette.deep.toArgb()
        textAlign = Paint.Align.LEFT
    }
    val textW = paint.measureText(text)
    val padX = heightDp * 0.42f
    val dotD = heightDp * 0.27f
    val dotGap = 5f
    val widthDp = padX + dotD + dotGap + textW / scale + padX
    val w = max(1, (widthDp * scale).roundToInt())
    val h = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.soft.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), h / 2f, h / 2f, fillPaint)

    val borderPx = dp(0.85f, scale)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderPx
        color = palette.accent.copy(alpha = 0.28f).toArgb()
    }
    canvas.drawRoundRect(
        RectF(borderPx / 2f, borderPx / 2f, w - borderPx / 2f, h - borderPx / 2f),
        h / 2f,
        h / 2f,
        borderPaint
    )

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(dp(padX + dotD / 2f, scale), h / 2f, dp(dotD / 2f, scale), dotPaint)

    val metrics = paint.fontMetrics
    val baseline = h / 2f - (metrics.ascent + metrics.descent) / 2f
    canvas.drawText(text, dp(padX + dotD + dotGap, scale), baseline, paint)
    return RenderedImage(bitmap, widthDp, heightDp)
}

private fun createTextImage(
    context: Context,
    text: String,
    @FontRes fontRes: Int,
    sizeSp: Float,
    color: Color,
    bold: Boolean,
    letterSpacingEm: Float = 0f,
    scale: Float,
    tabular: Boolean = false,
    maxWidthDp: Float? = null
): RenderedImage {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, fontRes, bold)
        textSize = dp(sizeSp, scale)
        this.color = color.toArgb()
        textAlign = Paint.Align.LEFT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            letterSpacing = letterSpacingEm
            if (tabular) fontFeatureSettings = "tnum"
        }
    }

    val padPx = dp(1f, scale)
    if (maxWidthDp != null) {
        val targetPx = max(12f, maxWidthDp * scale - padPx * 2f)
        var guard = 0
        while (paint.measureText(text) > targetPx && paint.textSize > dp(9f, scale) && guard < 26) {
            paint.textSize *= 0.94f
            guard++
        }
    }

    val renderedText = if (maxWidthDp != null) {
        ellipsizeSingleLine(paint, text, max(12f, maxWidthDp * scale - padPx * 2f))
    } else {
        text
    }
    val textW = paint.measureText(renderedText)
    val metrics = paint.fontMetrics
    val w = max(1, ceil(textW + padPx * 2f).roundToInt())
    val h = max(1, ceil(metrics.descent - metrics.ascent + padPx * 2f).roundToInt())
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawText(renderedText, padPx, padPx - metrics.ascent, paint)
    return RenderedImage(bitmap, w / scale, h / scale)
}

private fun ellipsizeSingleLine(paint: Paint, text: String, maxWidthPx: Float): String {
    if (paint.measureText(text) <= maxWidthPx) return text
    val ellipsis = "…"
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidthPx) {
        end--
    }
    return text.substring(0, end).trimEnd() + ellipsis
}

private fun wrapLinesClamped(
    paint: Paint,
    text: String,
    maxWidthPx: Float,
    maxLines: Int
): List<String> {
    val words = text.split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return listOf("")
    val lines = mutableListOf<String>()
    var current = ""
    var idx = 0
    while (idx < words.size) {
        val word = words[idx]
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (paint.measureText(candidate) <= maxWidthPx || current.isEmpty()) {
            current = candidate
            idx++
        } else {
            lines += current
            if (lines.size == maxLines) {
                val remainder = words.subList(idx, words.size).joinToString(" ")
                lines[lines.lastIndex] = ellipsizeSingleLine(paint, "${lines.last()} $remainder", maxWidthPx)
                return lines
            }
            current = word
            idx++
        }
    }
    if (current.isNotEmpty()) lines += ellipsizeSingleLine(paint, current, maxWidthPx)
    return lines.take(maxLines)
}

private fun createNoteStripBitmap(
    context: Context,
    widthDp: Float,
    text: String,
    maxLines: Int,
    palette: WidgetPalette,
    scale: Float
): RenderedImage {
    val padLeftDp = 14f
    val padRightDp = 12f
    val padVDp = if (maxLines == 1) 8f else 9f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = false)
        textSize = dp(12.8f, scale)
        color = InkPrimary.copy(alpha = 0.92f).toArgb()
    }
    val maxTextPx = max(24f, (widthDp - padLeftDp - padRightDp) * scale)
    val lines = wrapLinesClamped(paint, text, maxTextPx, maxLines)
    val lineHDp = 16.5f
    val heightDp = padVDp * 2f + lines.size * lineHDp
    val w = max(1, (widthDp * scale).roundToInt())
    val h = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val radius = dp(14f, scale)
    val fillColor = lerp(Color.White, palette.soft, 0.35f)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor.copy(alpha = 0.85f).toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radius, radius, fillPaint)

    val borderPx = dp(0.85f, scale)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent.copy(alpha = 0.18f).toArgb()
        style = Paint.Style.STROKE
        strokeWidth = borderPx
    }
    canvas.drawRoundRect(
        RectF(borderPx / 2f, borderPx / 2f, w - borderPx / 2f, h - borderPx / 2f),
        radius,
        radius,
        borderPaint
    )

    val barW = dp(3.5f, scale)
    val barInsetV = dp(8f, scale)
    val barX = dp(5.5f, scale)
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent.copy(alpha = 0.82f).toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(barX, barInsetV, barX + barW, h - barInsetV),
        barW / 2f,
        barW / 2f,
        barPaint
    )

    val metrics = paint.fontMetrics
    val totalTextH = lines.size * dp(lineHDp, scale)
    var baseline = (h - totalTextH) / 2f + (dp(lineHDp, scale) - (metrics.ascent + metrics.descent)) / 2f
    lines.forEach { line ->
        canvas.drawText(line, dp(padLeftDp, scale), baseline, paint)
        baseline += dp(lineHDp, scale)
    }

    return RenderedImage(bitmap, widthDp, heightDp)
}

private fun drawCheckmark(canvas: Canvas, cx: Float, cy: Float, sizePx: Float, colorArgb: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.STROKE
        strokeWidth = sizePx * 0.22f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val path = Path().apply {
        moveTo(cx - sizePx * 0.42f, cy + sizePx * 0.02f)
        lineTo(cx - sizePx * 0.10f, cy + sizePx * 0.34f)
        lineTo(cx + sizePx * 0.45f, cy - sizePx * 0.30f)
    }
    canvas.drawPath(path, paint)
}

private fun computeSharedChipTextSp(
    context: Context,
    labels: List<String>,
    chipWidthDp: Float,
    chipHeightDp: Float,
    scale: Float
): Float {
    var sizeSp = when {
        chipHeightDp <= 28f -> 10.6f
        chipHeightDp <= 32f -> 11.4f
        else -> 12.2f
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = dp(sizeSp, scale)
    }
    // Reserve space for checkmark + gap on selected chips so all labels stay identical in size.
    val maxTextPx = max(12f, dp(chipWidthDp - 10f - 9.5f - 3.5f, scale))
    var guard = 0
    while (labels.any { paint.measureText(it) > maxTextPx } && sizeSp > 8.8f && guard < 20) {
        sizeSp *= 0.94f
        paint.textSize = dp(sizeSp, scale)
        guard++
    }
    return sizeSp
}

private fun createChipBitmap(
    context: Context,
    label: String,
    widthDp: Float,
    heightDp: Float,
    selected: Boolean,
    textSizeSp: Float,
    palette: WidgetPalette,
    scale: Float
): Bitmap {
    val w = max(1, (widthDp * scale).roundToInt())
    val h = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = h / 2f

    val fillColor = if (selected) {
        palette.accent
    } else {
        lerp(Color.White, palette.soft, 0.48f)
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColor.toArgb()
    }
    canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radius, radius, fillPaint)

    val borderPx = dp(if (selected) 1.2f else 1.0f, scale)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderPx
        color = if (selected) {
            palette.deep.copy(alpha = 0.25f).toArgb()
        } else {
            palette.accent.copy(alpha = 0.30f).toArgb()
        }
    }
    val inset = borderPx / 2f
    canvas.drawRoundRect(
        RectF(inset, inset, w - inset, h - inset),
        radius - inset,
        radius - inset,
        borderPaint
    )

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = dp(textSizeSp, scale)
        color = if (selected) android.graphics.Color.WHITE else palette.deep.toArgb()
        textAlign = Paint.Align.LEFT
    }

    val checkSizePx = if (selected) dp(9.5f, scale) else 0f
    val checkGapPx = if (selected) dp(3.5f, scale) else 0f
    val maxTextPx = max(12f, w - dp(10f, scale) - checkSizePx - checkGapPx)
    val displayText = ellipsizeSingleLine(textPaint, label, maxTextPx)
    val textWidth = textPaint.measureText(displayText)
    val contentW = checkSizePx + checkGapPx + textWidth
    val startX = (w - contentW) / 2f

    if (selected) {
        drawCheckmark(
            canvas = canvas,
            cx = startX + checkSizePx / 2f,
            cy = h / 2f,
            sizePx = checkSizePx,
            colorArgb = android.graphics.Color.WHITE
        )
    }

    val metrics = textPaint.fontMetrics
    val baseline = h / 2f - (metrics.ascent + metrics.descent) / 2f
    canvas.drawText(displayText, startX + checkSizePx + checkGapPx, baseline, textPaint)
    return bitmap
}

private fun createHintBitmap(
    context: Context,
    text: String,
    positive: Boolean,
    palette: WidgetPalette,
    scale: Float
): RenderedImage {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = dp(11.8f, scale)
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.LEFT
    }
    val iconSizePx = if (positive) dp(11f, scale) else 0f
    val iconGapPx = if (positive) dp(5f, scale) else 0f
    val padXPx = dp(14f, scale)
    val heightDp = 29f
    val h = max(1, (heightDp * scale).roundToInt())
    val w = max(dp(84f, scale).roundToInt(), ceil(padXPx * 2f + iconSizePx + iconGapPx + paint.measureText(text)).roundToInt())
    val widthDp = w / scale
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = h / 2f

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = (if (positive) palette.accent else palette.deep).toArgb()
    }
    canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radius, radius, fillPaint)

    val rimPx = dp(1.1f, scale)
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = rimPx
        color = Color.White.copy(alpha = 0.72f).toArgb()
    }
    canvas.drawRoundRect(
        RectF(rimPx / 2f, rimPx / 2f, w - rimPx / 2f, h - rimPx / 2f),
        radius - rimPx / 2f,
        radius - rimPx / 2f,
        rimPaint
    )

    if (positive) {
        drawCheckmark(
            canvas = canvas,
            cx = padXPx + iconSizePx / 2f,
            cy = h / 2f,
            sizePx = iconSizePx,
            colorArgb = android.graphics.Color.WHITE
        )
    }

    val metrics = paint.fontMetrics
    val baseline = h / 2f - (metrics.ascent + metrics.descent) / 2f
    canvas.drawText(text, padXPx + iconSizePx + iconGapPx, baseline, paint)
    return RenderedImage(bitmap, widthDp, heightDp)
}
