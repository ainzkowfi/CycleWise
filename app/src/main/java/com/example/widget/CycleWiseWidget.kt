package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.currentState
import androidx.glance.Image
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
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.MainActivity
import com.example.R
import com.example.data.knowledge.PhysiologyKnowledgeBase
import com.example.data.local.CycleDatabase
import com.example.data.local.CyclePreferencesRepository
import com.example.data.repository.CycleRepository
import com.example.domain.engine.CycleEngine
import com.example.domain.engine.SymptomMatcher
import com.example.domain.model.CervicalFluidType
import com.example.domain.model.DailyInsight
import com.example.domain.model.PhaseId
import com.example.domain.model.SimpleDate
import com.example.domain.model.SubPhaseId
import com.example.domain.model.SymptomEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class WidgetPalette(
    val accent: Color,
    val soft: Color,
    val deep: Color
)

private data class WidgetQuickLogOption(
    val symptomId: String,
    val label: String,
    val entry: SymptomEntry
)

private data class WidgetData(
    val insight: DailyInsight,
    val boundaries: CycleEngine.CyclePhaseBoundaries,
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

// Transient feedback hint shown after a quick-log tap ("Bloating logged").
private val FeedbackMessageKey = stringPreferencesKey("feedback_message")
private val FeedbackAtKey = longPreferencesKey("feedback_at_ms")
private const val FEEDBACK_HINT_MS = 4_500L

private val widgetQuickLogDefinitions = listOf(
    "luteal_bloating" to "Bloating",
    "cravings_hunger" to "Cravings",
    "pms_mood_sleep" to "Moody",
    "rising_focus" to "Calm"
)

private fun paletteFor(phaseId: PhaseId): WidgetPalette = when (phaseId) {
    PhaseId.MENSTRUAL -> WidgetPalette(Color(0xFFB85348), Color(0xFFF7E4E1), Color(0xFF6B231C))
    PhaseId.FOLLICULAR -> WidgetPalette(Color(0xFF4E6E58), Color(0xFFE4EFE7), Color(0xFF1F3B28))
    PhaseId.OVULATORY -> WidgetPalette(Color(0xFFC8842E), Color(0xFFFAEDD7), Color(0xFF5D3A08))
    PhaseId.LUTEAL -> WidgetPalette(Color(0xFF7A5980), Color(0xFFF1E8F3), Color(0xFF3E2444))
}

private fun phaseNumber(phaseId: PhaseId): Int = when (phaseId) {
    PhaseId.MENSTRUAL -> 1
    PhaseId.FOLLICULAR -> 2
    PhaseId.OVULATORY -> 3
    PhaseId.LUTEAL -> 4
}

private fun subtitleFor(subPhaseId: SubPhaseId): String = when (subPhaseId) {
    SubPhaseId.MENSTRUAL_EARLY -> "Rest & Reset · Gentle Pace"
    SubPhaseId.MENSTRUAL_LATE -> "Gentle Renewal · Cozy Rest"
    SubPhaseId.FOLLICULAR_EARLY -> "Rising Clarity · Fresh Focus"
    SubPhaseId.FOLLICULAR_LATE -> "Estradiol Momentum · Peak Energy"
    SubPhaseId.OVULATORY_PEAK -> "Peak Glow · Connect & Shine"
    SubPhaseId.LUTEAL_EARLY -> "Progesterone Calm · Steady Rhythm"
    SubPhaseId.LUTEAL_LATE_PMS -> "Sensitive Window · Extra Rest"
}

private suspend fun loadWidgetRepository(context: Context): CycleRepository {
    val prefs = CyclePreferencesRepository(context.applicationContext)
    val db = CycleDatabase.getInstance(context.applicationContext)
    return CycleRepository(prefs, db.symptomLogDao(), db.dailySignalDao())
}

private suspend fun loadWidgetData(context: Context): WidgetData {
    val appContext = context.applicationContext
    val prefs = CyclePreferencesRepository(appContext)
    val db = CycleDatabase.getInstance(appContext)
    val repository = CycleRepository(prefs, db.symptomLogDao(), db.dailySignalDao())
    val config = prefs.configurationFlow.first()
    val signals = db.dailySignalDao().observeAllSignals().first()
    val logs = db.symptomLogDao().observeAllLogs().first()
    val today = SimpleDate.today()
    val boundaries = CycleEngine.computeBoundaries(
        averageCycleLength = config.averageCycleLength,
        averageLutealLength = config.averageLutealLength,
        typicalPeriodDuration = config.typicalPeriodDuration
    )
    val daysLate =
        (config.lastPeriodStartDate.daysUntil(today) - boundaries.cycleLength -
            config.predictionMarginDays.coerceAtLeast(2)).coerceAtLeast(0)
    val todaySignal = signals.firstOrNull { it.dateIso == today.toIsoString() }
    val insight = if (daysLate > 0) {
        CycleEngine.getInsightForCycleDay(
            cycleDay = boundaries.cycleLength,
            boundaries = boundaries,
            targetDate = today,
            primaryGoal = config.primaryGoal,
            onHormonalBirthControl = config.onHormonalBirthControl,
            loggedBbtCelsius = todaySignal?.bbtCelsius,
            loggedCervicalFluid = todaySignal?.cervicalFluidName?.let { name ->
                CervicalFluidType.entries.firstOrNull { it.name == name }
            },
            bbtHistoryCelsius = signals
                .filter { it.dateIso <= today.toIsoString() }
                .mapNotNull { it.bbtCelsius }
                .takeLast(9)
        )
    } else {
        repository.calculateInsightForDate(config, today, signals)
    }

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
        boundaries = boundaries,
        palette = paletteFor(insight.phase.id),
        options = options,
        selectedSymptomIds = selectedIds
    )
}

class CycleWiseWidget : GlanceAppWidget() {
    // Exact: LocalSize is the launcher's actual 4x2 allocation, so the
    // generated card bitmap keeps perfectly circular corners at any size.
    override val sizeMode: SizeMode = SizeMode.Exact

    // Preferences state carries the transient quick-log feedback hint.
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        provideContent {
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
        updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs[FeedbackMessageKey] = message
            prefs[FeedbackAtKey] = System.currentTimeMillis()
        }
        CycleWiseWidget().update(appContext, glanceId)
        // Clear the hint shortly after so the widget returns to its calm state.
        delay(FEEDBACK_HINT_MS)
        updateAppWidgetState(appContext, glanceId) { prefs ->
            prefs.remove(FeedbackMessageKey)
            prefs.remove(FeedbackAtKey)
        }
        CycleWiseWidget().update(appContext, glanceId)
    }
}

@Composable
private fun CycleWiseWidgetContent(data: WidgetData) {
    val context = LocalContext.current
    val size = LocalSize.current
    val insight = data.insight
    val boundaries = data.boundaries
    val palette = data.palette
    val density = remember(context) { context.resources.displayMetrics.density }
    // 4x2 allocations are much shorter than the original 4x3 mock, so the
    // whole card compacts proportionally instead of overflowing.
    val compact = size.height.value < 210f
    val contentPaddingDp = if (compact) 18f else 24f
    val ringSizeDp = if (compact) 55f else 70f
    val chipHeightDp = if (compact) 30f else 34f
    val contentWidthDp = remember(size, compact) {
        max(180f, size.width.value - contentPaddingDp * 2f)
    }
    val progress = remember(insight.cycleDay, insight.cycleLength) {
        (insight.cycleDay.toFloat() / insight.cycleLength.toFloat()).coerceIn(0f, 1f)
    }

    val rootBitmap = remember(size.width.value, size.height.value, palette, compact) {
        createRootBackgroundBitmap(
            context = context,
            widthDp = size.width.value,
            heightDp = size.height.value,
            palette = palette,
            density = density,
            compact = compact
        )
    }
    val ringBitmap = remember(progress, palette, ringSizeDp) {
        createRingBitmap(
            context,
            ringSizeDp,
            progress,
            palette,
            density,
            strokeDp = if (compact) 5f else 6f
        )
    }
    val ringCenterBitmap = remember(insight.cycleDay, palette, ringSizeDp) {
        createRingCenterBitmap(context, insight.cycleDay, palette, density, ringSizeDp)
    }
    val badgeBitmap = remember(phaseNumber(insight.phase.id), palette, compact) {
        createBadgeBitmap(
            context,
            "Phase ${phaseNumber(insight.phase.id)}",
            palette,
            density,
            heightDp = if (compact) 20f else 24f
        )
    }
    val daysRange = "Days ${insight.phaseDayRange.first}–${insight.phaseDayRange.last}"
    val daysRangeImage = remember(daysRange, palette, compact) {
        createTextImage(
            context = context,
            text = daysRange,
            fontRes = R.font.inter,
            sizeSp = if (compact) 10f else 11f,
            color = Color(0xFF6B5D57),
            bold = false,
            renderScale = density,
            tabular = true
        )
    }
    val headline = rememberNextPhaseHeadline(data)
    val rightColumnWidthDp = remember(contentWidthDp, ringSizeDp) {
        max(120f, contentWidthDp - ringSizeDp - if (compact) 12f else 16f)
    }
    val headlineImage = remember(headline, palette, rightColumnWidthDp, compact) {
        createTextImage(
            context = context,
            text = headline,
            fontRes = R.font.newsreader,
            sizeSp = if (compact) 18f else 21f,
            color = Color(0xFF2A211E),
            bold = true,
            letterSpacingEm = -0.02f,
            renderScale = density,
            tabular = true,
            maxWidthDp = rightColumnWidthDp - 8f
        )
    }
    val subtitleImage = remember(insight.subPhaseId, palette, compact) {
        createTextImage(
            context = context,
            text = subtitleFor(insight.subPhaseId),
            fontRes = R.font.inter,
            sizeSp = if (compact) 10f else 11f,
            color = Color(0xFF6B5D57),
            bold = false,
            renderScale = density
        )
    }
    val noteBitmap = remember(contentWidthDp, insight.headline, palette, compact) {
        createDailyNoteBitmap(
            context = context,
            widthDp = contentWidthDp,
            body = insight.headline,
            palette = palette,
            density = density,
            compact = compact
        )
    }
    val logLabelImage = remember(palette, compact) {
        createTextImage(
            context = context,
            text = "LOG",
            fontRes = R.font.inter,
            sizeSp = if (compact) 9f else 10f,
            color = Color(0xFF6B5D57),
            bold = true,
            letterSpacingEm = 0.06f,
            renderScale = density
        )
    }
    val chipsWidthDp = remember(contentWidthDp, logLabelImage.widthDp) {
        max(0f, contentWidthDp - logLabelImage.widthDp - 8f)
    }
    val chipWidthDp = remember(chipsWidthDp) {
        max(36f, (chipsWidthDp - 18f) / 4f)
    }
    val feedbackPrefs = currentState<Preferences>()
    val feedbackMessage = feedbackPrefs[FeedbackMessageKey]
    val feedbackAt = feedbackPrefs[FeedbackAtKey] ?: 0L
    val showFeedback = !feedbackMessage.isNullOrBlank() &&
        (System.currentTimeMillis() - feedbackAt) in 0 until FEEDBACK_HINT_MS
    val hintBitmap = remember(feedbackMessage, palette) {
        createHintBitmap(
            context = context,
            text = feedbackMessage.orEmpty(),
            positive = feedbackMessage?.endsWith("logged") == true,
            palette = palette,
            density = density
        )
    }
    val chipBitmaps = remember(chipWidthDp, chipHeightDp, data.selectedSymptomIds, palette) {
        data.options.associate { option ->
            option.symptomId to createChipBitmap(
                context = context,
                label = option.label,
                widthDp = chipWidthDp,
                heightDp = chipHeightDp,
                selected = option.symptomId in data.selectedSymptomIds,
                palette = palette,
                density = density
            )
        }
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.TopStart
    ) {
        Image(
            provider = androidx.glance.ImageProvider(rootBitmap),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(contentPaddingDp.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier.size(ringSizeDp.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = androidx.glance.ImageProvider(ringBitmap),
                        contentDescription = "Day ${insight.cycleDay} of ${insight.cycleLength}",
                        modifier = GlanceModifier.size(ringSizeDp.dp),
                        contentScale = ContentScale.Fit
                    )
                    Image(
                        provider = androidx.glance.ImageProvider(ringCenterBitmap),
                        contentDescription = null,
                        modifier = GlanceModifier.size(ringSizeDp.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = GlanceModifier.width(if (compact) 12.dp else 16.dp))

                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = androidx.glance.ImageProvider(badgeBitmap.bitmap),
                            contentDescription = "Phase ${phaseNumber(insight.phase.id)}",
                            modifier = GlanceModifier
                                .width(badgeBitmap.widthDp.dp)
                                .height(badgeBitmap.heightDp.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Image(
                            provider = androidx.glance.ImageProvider(daysRangeImage.bitmap),
                            contentDescription = "Days $daysRange",
                            modifier = GlanceModifier
                                .width(daysRangeImage.widthDp.dp)
                                .height(daysRangeImage.heightDp.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(if (compact) 5.dp else 8.dp))
                    Image(
                        provider = androidx.glance.ImageProvider(headlineImage.bitmap),
                        contentDescription = headline,
                        modifier = GlanceModifier
                            .width(headlineImage.widthDp.dp)
                            .height(headlineImage.heightDp.dp),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = GlanceModifier.height(if (compact) 2.dp else 4.dp))
                    Image(
                        provider = androidx.glance.ImageProvider(subtitleImage.bitmap),
                        contentDescription = subtitleFor(insight.subPhaseId),
                        modifier = GlanceModifier
                            .width(subtitleImage.widthDp.dp)
                            .height(subtitleImage.heightDp.dp),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(if (compact) 8.dp else 14.dp))
            // On taller launcher allocations, split the spare height between
            // the sections instead of leaving a void under the chips.
            Spacer(modifier = GlanceModifier.defaultWeight())
            Image(
                provider = androidx.glance.ImageProvider(noteBitmap.bitmap),
                contentDescription = "Daily note: ${insight.headline}",
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(noteBitmap.heightDp.dp),
                contentScale = ContentScale.FillBounds
            )

            Spacer(modifier = GlanceModifier.height(if (compact) 8.dp else 12.dp))
            Spacer(modifier = GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier.height(chipHeightDp.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = androidx.glance.ImageProvider(logLabelImage.bitmap),
                        contentDescription = "Log",
                        modifier = GlanceModifier
                            .width(logLabelImage.widthDp.dp)
                            .height(logLabelImage.heightDp.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                data.options.forEachIndexed { index, option ->
                    val bitmap = chipBitmaps[option.symptomId]
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(chipHeightDp.dp)
                            .clickable(
                                actionRunCallback<ToggleWidgetSymptomAction>(
                                    actionParametersOf(SymptomIdKey to option.symptomId)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                provider = androidx.glance.ImageProvider(bitmap),
                                contentDescription = option.label,
                                modifier = GlanceModifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds
                            )
                        }
                    }
                    if (index != data.options.lastIndex) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                }
            }
        }

        if (showFeedback && feedbackMessage != null) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(bottom = (contentPaddingDp + chipHeightDp + 10f).dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Image(
                    provider = androidx.glance.ImageProvider(hintBitmap.bitmap),
                    contentDescription = feedbackMessage,
                    modifier = GlanceModifier
                        .width(hintBitmap.widthDp.dp)
                        .height(hintBitmap.heightDp.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

private fun rememberNextPhaseHeadline(data: WidgetData): String {
    val insight = data.insight
    val boundaries = data.boundaries
    val nextStart = when (insight.phase.id) {
        PhaseId.MENSTRUAL -> boundaries.follicularRange.first
        PhaseId.FOLLICULAR -> boundaries.ovulatoryRange.first
        PhaseId.OVULATORY -> boundaries.lutealRange.first
        PhaseId.LUTEAL -> boundaries.cycleLength + 1
    }
    val days = (nextStart - insight.cycleDay).coerceAtLeast(1)
    return if (days == 1) "Next phase tomorrow" else "Next phase in ${days}d"
}

private fun dpToPx(dp: Float, scale: Float): Float = dp * scale

private fun typefaceFor(context: Context, @FontRes fontRes: Int, bold: Boolean): Typeface {
    val base = ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT
    return if (bold) Typeface.create(base, Typeface.BOLD) else base
}

private fun createTextImage(
    context: Context,
    text: String,
    @FontRes fontRes: Int,
    sizeSp: Float,
    color: Color,
    bold: Boolean = false,
    letterSpacingEm: Float = 0f,
    renderScale: Float,
    tabular: Boolean = false,
    maxWidthDp: Float? = null
): RenderedImage {
    val scaledDensity = context.resources.displayMetrics.scaledDensity
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, fontRes, bold)
        // sp -> px, then supersampled by renderScale / density for crisp bitmaps.
        textSize = sizeSp * (scaledDensity / context.resources.displayMetrics.density) * renderScale
        this.color = color.toArgb()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            letterSpacing = letterSpacingEm
            if (tabular) fontFeatureSettings = "tnum"
        }
        textAlign = Paint.Align.LEFT
    }

    if (maxWidthDp != null) {
        val maxWidthPx = maxWidthDp * renderScale
        var measured = paint.measureText(text)
        var guard = 0
        while (measured > maxWidthPx && paint.textSize > 10f * renderScale && guard < 24) {
            paint.textSize *= 0.94f
            measured = paint.measureText(text)
            guard++
        }
    }

    val textWidthPx = paint.measureText(text)
    val metrics = paint.fontMetrics
    val padPx = dpToPx(2f, renderScale)
    val widthPx = max(1, ceil(textWidthPx + padPx * 2f).roundToInt())
    val heightPx = max(1, ceil(metrics.descent - metrics.ascent + padPx * 2f).roundToInt())
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawText(text, padPx, padPx - metrics.ascent, paint)
    return RenderedImage(
        bitmap = bitmap,
        widthDp = widthPx / renderScale,
        heightDp = heightPx / renderScale
    )
}

private fun createRootBackgroundBitmap(
    context: Context,
    widthDp: Float,
    heightDp: Float,
    palette: WidgetPalette,
    density: Float,
    compact: Boolean = false
): Bitmap {
    val scale = density
    val widthPx = max(1, (widthDp * scale).roundToInt())
    val heightPx = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val inset = dpToPx(if (compact) 4f else 6f, scale)
    val radius = dpToPx(if (compact) 24f else 30f, scale)
    val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(28, 74, 52, 48)
        style = Paint.Style.FILL
        setShadowLayer(
            dpToPx(10f, scale),
            dpToPx(0f, scale),
            dpToPx(3f, scale),
            android.graphics.Color.argb(28, 74, 52, 48)
        )
    }
    canvas.drawRoundRect(rect, radius, radius, shadowPaint)

    // Phase-tinted frosted card: alabaster warmed toward the current phase's
    // soft tint, so the whole widget carries the app's phase theme.
    val themedFill = androidx.compose.ui.graphics.lerp(
        Color(0xFFFFFDF9),
        palette.soft,
        0.38f
    ).copy(alpha = 0.82f)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themedFill.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(rect, radius, radius, fillPaint)

    canvas.save()
    val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
    canvas.clipPath(clip)

    val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent.toArgb()
        alpha = (0.14f * 255f).roundToInt()
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(1.5f, scale)
        strokeCap = Paint.Cap.ROUND
    }
    val arcRegionHeightPx = min(heightPx.toFloat(), dpToPx(if (compact) 92f else 118f, scale))
    val arcOne = Path().apply {
        moveTo(widthPx * 0.80f, -dpToPx(8f, scale))
        cubicTo(
            widthPx * 0.74f, arcRegionHeightPx * 0.35f,
            widthPx * 0.65f, arcRegionHeightPx * 0.62f,
            widthPx * 0.55f, arcRegionHeightPx * 0.92f
        )
    }
    val arcTwo = Path().apply {
        moveTo(widthPx * 0.91f, -dpToPx(6f, scale))
        cubicTo(
            widthPx * 0.84f, arcRegionHeightPx * 0.40f,
            widthPx * 0.72f, arcRegionHeightPx * 0.68f,
            widthPx * 0.60f, arcRegionHeightPx * 0.98f
        )
    }
    canvas.drawPath(arcOne, arcPaint)
    canvas.drawPath(arcTwo, arcPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent.toArgb()
        alpha = (0.22f * 255f).roundToInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(widthPx * 0.815f, dpToPx(10f, scale), dpToPx(2.5f, scale), dotPaint)
    canvas.drawCircle(widthPx * 0.925f, dpToPx(8f, scale), dpToPx(2.5f, scale), dotPaint)
    canvas.restore()

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        // White edge warmed toward the phase accent so the rim also themes.
        color = androidx.compose.ui.graphics.lerp(Color.White, palette.accent, 0.18f)
            .copy(alpha = 0.55f)
            .toArgb()
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(1f, scale)
    }
    val borderInset = inset + dpToPx(0.5f, scale)
    canvas.drawRoundRect(
        RectF(borderInset, borderInset, widthPx - borderInset, heightPx - borderInset),
        radius,
        radius,
        borderPaint
    )
    return bitmap
}

private fun createRingBitmap(
    context: Context,
    sizeDp: Float,
    progress: Float,
    palette: WidgetPalette,
    density: Float,
    strokeDp: Float = 6f
): Bitmap {
    val scale = density
    val sizePx = max(1, (sizeDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val strokeWidth = dpToPx(strokeDp, scale)
    val inset = strokeWidth / 2f
    val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.soft.toArgb()
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
    }
    canvas.drawArc(rect, 0f, 360f, false, trackPaint)
    if (progress > 0f) {
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, -90f, 360f * progress.coerceIn(0f, 1f), false, progressPaint)
    }
    return bitmap
}

private fun createRingCenterBitmap(
    context: Context,
    cycleDay: Int,
    palette: WidgetPalette,
    density: Float,
    sizeDp: Float = 70f
): Bitmap {
    val scale = density
    val sizePx = max(1, (sizeDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val scaledDensity = context.resources.displayMetrics.scaledDensity
    val densityFactor = scaledDensity / context.resources.displayMetrics.density
    val labelSizeSp = max(7.5f, sizeDp * 0.13f)
    val numberSizeSp = sizeDp * 0.34f

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = labelSizeSp * densityFactor * scale
        color = Color(0xFF6B5D57).toArgb()
        textAlign = Paint.Align.CENTER
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            letterSpacing = 0.06f
        }
    }
    // Optically center DAY + number as one block inside the ring.
    canvas.drawText("DAY", sizePx / 2f, dpToPx(sizeDp * 0.34f, scale), labelPaint)

    val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.newsreader, bold = true)
        textSize = numberSizeSp * densityFactor * scale
        color = Color(0xFF2A211E).toArgb()
        textAlign = Paint.Align.CENTER
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            fontFeatureSettings = "tnum"
        }
    }
    canvas.drawText(cycleDay.toString(), sizePx / 2f, dpToPx(sizeDp * 0.66f, scale), numberPaint)
    return bitmap
}

private fun createBadgeBitmap(
    context: Context,
    text: String,
    palette: WidgetPalette,
    density: Float,
    heightDp: Float = 24f
): RenderedImage {
    val scale = density
    val scaledDensity = context.resources.displayMetrics.scaledDensity
    val densityFactor = scaledDensity / context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = (if (heightDp >= 24f) 10f else 9f) * densityFactor * scale
        color = palette.deep.toArgb()
        textAlign = Paint.Align.LEFT
    }
    val textWidthPx = textPaint.measureText(text)
    val sidePaddingDp = heightDp * 0.5f
    val dotDiameterDp = heightDp * 0.25f
    val widthDp = sidePaddingDp + dotDiameterDp + 6f + textWidthPx / scale + sidePaddingDp
    val widthPx = max(1, (widthDp * scale).roundToInt())
    val heightPx = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.soft.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), heightPx / 2f, heightPx / 2f, fillPaint)
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(
        dpToPx(sidePaddingDp + dotDiameterDp / 2f, scale),
        heightPx / 2f,
        dpToPx(dotDiameterDp / 2f, scale),
        dotPaint
    )
    val metrics = textPaint.fontMetrics
    val baseline = heightPx / 2f - (metrics.ascent + metrics.descent) / 2f
    canvas.drawText(text, dpToPx(sidePaddingDp + dotDiameterDp + 6f, scale), baseline, textPaint)
    return RenderedImage(bitmap, widthDp, heightDp)
}

private fun wrapTextLines(paint: Paint, text: String, maxWidthPx: Float): List<String> {
    val words = text.split(' ')
    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (paint.measureText(candidate) <= maxWidthPx || current.isEmpty()) {
            current = candidate
        } else {
            lines += current
            current = word
        }
    }
    if (current.isNotEmpty()) lines += current
    return lines.ifEmpty { listOf("") }
}

private fun createDailyNoteBitmap(
    context: Context,
    widthDp: Float,
    body: String,
    palette: WidgetPalette,
    density: Float,
    compact: Boolean = false
): RenderedImage {
    val scale = density
    val scaledDensity = context.resources.displayMetrics.scaledDensity
    val densityFactor = scaledDensity / context.resources.displayMetrics.density
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = (if (compact) 9f else 10f) * densityFactor * scale
        color = palette.deep.toArgb()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            letterSpacing = 0.06f
        }
    }
    // The note body is today's insight headline, so it reads as a title.
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = (if (compact) 13f else 14f) * densityFactor * scale
        color = Color(0xFF2A211E).toArgb()
    }
    val padX = dpToPx(if (compact) 12f else 14f, scale)
    val maxTextWidth = max(1f, widthDp * scale - padX * 2f)
    var bodySizeSp = if (compact) 13f else 14f
    var lines = wrapTextLines(bodyPaint, body, maxTextWidth)
    // Keep the title to one line at narrow widths by easing the size down
    // slightly instead of letting the card grow taller.
    while (lines.size > 1 && bodySizeSp > 10.5f) {
        bodySizeSp -= 0.5f
        bodyPaint.textSize = bodySizeSp * densityFactor * scale
        lines = wrapTextLines(bodyPaint, body, maxTextWidth)
    }
    val lineHeightDp = max(14f, bodySizeSp + 4f)
    val lineHeightPx = dpToPx(lineHeightDp, scale)
    val topPadDp = if (compact) 9f else 12f
    val labelHeightDp = if (compact) 11f else 13f
    val gapDp = if (compact) 3f else 4f
    val heightDp = topPadDp + labelHeightDp + gapDp + lines.size * lineHeightDp + topPadDp
    val widthPx = max(1, (widthDp * scale).roundToInt())
    val heightPx = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = dpToPx(if (compact) 14f else 16f, scale)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.soft.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), radius, radius, fillPaint)

    val labelMetrics = labelPaint.fontMetrics
    var baseline = dpToPx(topPadDp, scale) - labelMetrics.ascent
    canvas.drawText("DAILY NOTE", padX, baseline, labelPaint)

    val bodyMetrics = bodyPaint.fontMetrics
    baseline = dpToPx(topPadDp, scale) + (labelMetrics.descent - labelMetrics.ascent) + dpToPx(gapDp, scale) - bodyMetrics.ascent
    lines.forEach { line ->
        canvas.drawText(line, padX, baseline, bodyPaint)
        baseline += lineHeightPx
    }
    return RenderedImage(bitmap, widthDp, heightDp)
}

private fun createHintBitmap(
    context: Context,
    text: String,
    positive: Boolean,
    palette: WidgetPalette,
    density: Float
): RenderedImage {
    val scale = density
    val scaledDensity = context.resources.displayMetrics.scaledDensity
    val densityFactor = scaledDensity / context.resources.displayMetrics.density
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = 11f * densityFactor * scale
        color = if (positive) android.graphics.Color.WHITE else palette.deep.toArgb()
        textAlign = Paint.Align.CENTER
    }
    val heightDp = 26f
    val widthDp = max(72f, textPaint.measureText(text) / scale + 28f)
    val widthPx = max(1, (widthDp * scale).roundToInt())
    val heightPx = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = heightPx / 2f
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (positive) palette.accent.toArgb() else palette.soft.toArgb()
    }
    canvas.drawRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), radius, radius, fillPaint)
    val metrics = textPaint.fontMetrics
    val baseline = heightPx / 2f - (metrics.ascent + metrics.descent) / 2f
    canvas.drawText(text, widthPx / 2f, baseline, textPaint)
    return RenderedImage(bitmap, widthDp, heightDp)
}

private fun createChipBitmap(
    context: Context,
    label: String,
    widthDp: Float,
    heightDp: Float,
    selected: Boolean,
    palette: WidgetPalette,
    density: Float
): Bitmap {
    val scale = density
    val scaledDensity = context.resources.displayMetrics.scaledDensity
    val densityFactor = scaledDensity / context.resources.displayMetrics.density
    val widthPx = max(1, (widthDp * scale).roundToInt())
    val heightPx = max(1, (heightDp * scale).roundToInt())
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = heightPx / 2f
    val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (selected) {
            palette.accent.toArgb()
        } else {
            android.graphics.Color.argb(230, 255, 253, 249)
        }
    }
    canvas.drawRoundRect(rect, radius, radius, fillPaint)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(1f, scale)
        color = if (selected) palette.accent.toArgb() else Color(0xFFDCD1C4).toArgb()
    }
    val inset = dpToPx(0.5f, scale)
    canvas.drawRoundRect(
        RectF(inset, inset, widthPx - inset, heightPx - inset),
        radius,
        radius,
        borderPaint
    )
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typefaceFor(context, R.font.inter, bold = true)
        textSize = 11f * densityFactor * scale
        color = if (selected) android.graphics.Color.WHITE else Color(0xFF2A211E).toArgb()
        textAlign = Paint.Align.CENTER
    }
    // Shrink the label slightly on narrow launcher allocations instead of
    // letting it spill into the neighbouring pills.
    val maxTextWidthPx = widthPx - dpToPx(12f, scale)
    var guard = 0
    while (textPaint.measureText(label) > maxTextWidthPx && guard < 24) {
        textPaint.textSize *= 0.94f
        guard++
    }
    val metrics = textPaint.fontMetrics
    val baseline = heightPx / 2f - (metrics.ascent + metrics.descent) / 2f
    canvas.drawText(label, widthPx / 2f, baseline, textPaint)
    return bitmap
}
