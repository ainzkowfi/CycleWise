package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CycleEngine
import com.example.domain.model.HormoneDataPoint
import com.example.domain.model.PhaseId
import com.example.ui.theme.HormoneEstradiolColor
import com.example.ui.theme.HormoneFshColor
import com.example.ui.theme.HormoneLhColor
import com.example.ui.theme.HormoneProgesteroneColor
import com.example.ui.theme.phaseColorsFor
import com.example.ui.viewmodel.VisibleHormones
import kotlin.math.roundToInt

@Composable
fun HormoneCurveCanvas(
    curve: List<HormoneDataPoint>,
    selectedCycleDay: Int,
    predictedOvulationDay: Int,
    visibleHormones: VisibleHormones,
    onSelectCycleDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
    typicalPeriodDuration: Int = 5,
    onHormonalBirthControl: Boolean = false
) {
    if (curve.isEmpty()) return

    val menstrualColors = phaseColorsFor(PhaseId.MENSTRUAL)
    val follicularColors = phaseColorsFor(PhaseId.FOLLICULAR)
    val ovulatoryColors = phaseColorsFor(PhaseId.OVULATORY)
    val lutealColors = phaseColorsFor(PhaseId.LUTEAL)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val hairlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val markerInk = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface
    val haptic = LocalHapticFeedback.current

    val e2Alpha by animateFloatAsState(
        targetValue = if (visibleHormones.estrogen) 1f else 0f,
        animationSpec = CycleMotion.snappyTween(),
        label = "e2_alpha"
    )
    val p4Alpha by animateFloatAsState(
        targetValue = if (visibleHormones.progesterone) 1f else 0f,
        animationSpec = CycleMotion.snappyTween(),
        label = "p4_alpha"
    )
    val lhAlpha by animateFloatAsState(
        targetValue = if (visibleHormones.lh) 1f else 0f,
        animationSpec = CycleMotion.snappyTween(),
        label = "lh_alpha"
    )
    val fshAlpha by animateFloatAsState(
        targetValue = if (visibleHormones.fsh) 1f else 0f,
        animationSpec = CycleMotion.snappyTween(),
        label = "fsh_alpha"
    )

    val cycleLength = curve.size
    val activePoint = curve.getOrElse(selectedCycleDay - 1) { curve.first() }
    val activeFraction = ((activePoint.cycleDay - 1).toFloat() / (cycleLength - 1).coerceAtLeast(1).toFloat())

    Column(modifier = modifier.fillMaxWidth()) {
        // Floating Scrub Callout Pill measured dynamically so large font scales never clip
        var pillWidthPx by remember { mutableIntStateOf(0) }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            val density = LocalDensity.current
            val maxWidthPx = with(density) { maxWidth.toPx() }
            val padPx = with(density) { 14.dp.toPx() }
            val targetCenterPx = padPx + activeFraction * (maxWidthPx - padPx * 2f)
            val measuredPill = pillWidthPx.toFloat().coerceAtLeast(1f)
            val targetClampedX = (targetCenterPx - measuredPill * 0.5f)
                .coerceIn(0f, (maxWidthPx - measuredPill).coerceAtLeast(0f))
            val animatedX by animateFloatAsState(
                targetValue = targetClampedX,
                animationSpec = CycleMotion.quickTween(),
                label = "callout_pill_x"
            )

            Surface(
                modifier = Modifier
                    .onSizeChanged { pillWidthPx = it.width }
                    .offset { IntOffset(animatedX.roundToInt(), 0) },
                shape = RoundedCornerShape(50.dp),
                color = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Day ${activePoint.cycleDay}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = surfaceColor,
            border = BorderStroke(0.8.dp, hairlineColor)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .testTag("hormone_curve_canvas")
                    .pointerInput(cycleLength) {
                        detectTapGestures { offset ->
                            val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            val day = (1 + (fraction * (cycleLength - 1)).roundToInt()).coerceIn(1, cycleLength)
                            if (day != selectedCycleDay) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelectCycleDay(day)
                        }
                    }
                    .pointerInput(cycleLength) {
                        var lastEmittedDay = -1
                        detectDragGestures(
                            onDragStart = { lastEmittedDay = selectedCycleDay },
                            onDrag = { change, _ ->
                                change.consume()
                                val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val day = (1 + (fraction * (cycleLength - 1)).roundToInt()).coerceIn(1, cycleLength)
                                if (day != lastEmittedDay) {
                                    lastEmittedDay = day
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectCycleDay(day)
                                }
                            }
                        )
                    }
            ) {
                val leftPad = 14.dp.toPx()
                val rightPad = 14.dp.toPx()
                val topPad = 18.dp.toPx()
                val bottomPad = 18.dp.toPx()
                val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                fun xForDay(day: Int): Float {
                    val denom = (cycleLength - 1).coerceAtLeast(1).toFloat()
                    return leftPad + ((day - 1) / denom) * plotWidth
                }

                fun yForNorm(value: Float): Float {
                    return topPad + (1f - value.coerceIn(0f, 1f)) * plotHeight
                }

                // 1. Subtle Phase Background Tints
                val boundaries = CycleEngine.computeBoundaries(
                    averageCycleLength = cycleLength,
                    averageLutealLength = (cycleLength - predictedOvulationDay).coerceIn(10, 17),
                    typicalPeriodDuration = typicalPeriodDuration
                )
                val bandSpecs = listOf(
                    boundaries.menstrualRange to menstrualColors.container.copy(alpha = 0.36f),
                    boundaries.follicularRange to follicularColors.container.copy(alpha = 0.24f),
                    boundaries.ovulatoryRange to ovulatoryColors.container.copy(alpha = 0.45f),
                    boundaries.lutealRange to lutealColors.container.copy(alpha = 0.26f)
                )
                bandSpecs.forEachIndexed { index, (range, color) ->
                    val startX = if (index == 0) leftPad else (xForDay(range.first) + xForDay(range.first - 1)) * 0.5f
                    val endX = if (index == bandSpecs.lastIndex) leftPad + plotWidth else (xForDay(range.last) + xForDay(range.last + 1)) * 0.5f
                    drawRect(
                        color = color,
                        topLeft = Offset(startX, topPad),
                        size = Size((endX - startX).coerceAtLeast(0f), plotHeight)
                    )
                }

                // 2. Delicate Horizontal Grid Hairlines
                listOf(0.25f, 0.5f, 0.75f).forEach { level ->
                    val y = yForNorm(level)
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + plotWidth, y),
                        strokeWidth = 0.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f))
                    )
                }

                // 3. Predicted Ovulation Guide Line (hidden when hormonal BC suppresses ovulation)
                if (!onHormonalBirthControl) {
                    val ovX = xForDay(predictedOvulationDay)
                    drawLine(
                        color = ovulatoryColors.accent.copy(alpha = 0.65f),
                        start = Offset(ovX, topPad),
                        end = Offset(ovX, topPad + plotHeight),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f))
                    )
                }

                // 4. Smooth Bezier Curves with Animated Alpha
                if (fshAlpha > 0.01f) {
                    drawSmoothHormoneCurve(
                        points = curve.map { Offset(xForDay(it.cycleDay), yForNorm(it.normalized.fsh)) },
                        color = HormoneFshColor.copy(alpha = fshAlpha),
                        fillAlpha = 0.06f * fshAlpha,
                        baselineY = topPad + plotHeight,
                        strokeWidth = 2.2.dp.toPx()
                    )
                }
                if (lhAlpha > 0.01f) {
                    drawSmoothHormoneCurve(
                        points = curve.map { Offset(xForDay(it.cycleDay), yForNorm(it.normalized.lh)) },
                        color = HormoneLhColor.copy(alpha = lhAlpha),
                        fillAlpha = 0.10f * lhAlpha,
                        baselineY = topPad + plotHeight,
                        strokeWidth = 2.5.dp.toPx()
                    )
                }
                if (p4Alpha > 0.01f) {
                    drawSmoothHormoneCurve(
                        points = curve.map { Offset(xForDay(it.cycleDay), yForNorm(it.normalized.progesterone)) },
                        color = HormoneProgesteroneColor.copy(alpha = p4Alpha),
                        fillAlpha = 0.15f * p4Alpha,
                        baselineY = topPad + plotHeight,
                        strokeWidth = 2.9.dp.toPx()
                    )
                }
                if (e2Alpha > 0.01f) {
                    drawSmoothHormoneCurve(
                        points = curve.map { Offset(xForDay(it.cycleDay), yForNorm(it.normalized.estrogen)) },
                        color = HormoneEstradiolColor.copy(alpha = e2Alpha),
                        fillAlpha = 0.15f * e2Alpha,
                        baselineY = topPad + plotHeight,
                        strokeWidth = 3.1.dp.toPx()
                    )
                }

                // 5. Crisp Vertical Crosshair & Layered Nodes
                val activeX = xForDay(activePoint.cycleDay)
                drawLine(
                    color = markerInk.copy(alpha = 0.45f),
                    start = Offset(activeX, topPad - 4.dp.toPx()),
                    end = Offset(activeX, topPad + plotHeight + 4.dp.toPx()),
                    strokeWidth = 1.4.dp.toPx()
                )

                val dotRadius = 4.6.dp.toPx()
                val ringRadius = 7.dp.toPx()
                if (fshAlpha > 0.01f) {
                    drawActiveDot(Offset(activeX, yForNorm(activePoint.normalized.fsh)), HormoneFshColor.copy(alpha = fshAlpha), surfaceColor, dotRadius, ringRadius)
                }
                if (lhAlpha > 0.01f) {
                    drawActiveDot(Offset(activeX, yForNorm(activePoint.normalized.lh)), HormoneLhColor.copy(alpha = lhAlpha), surfaceColor, dotRadius, ringRadius)
                }
                if (p4Alpha > 0.01f) {
                    drawActiveDot(Offset(activeX, yForNorm(activePoint.normalized.progesterone)), HormoneProgesteroneColor.copy(alpha = p4Alpha), surfaceColor, dotRadius, ringRadius)
                }
                if (e2Alpha > 0.01f) {
                    drawActiveDot(Offset(activeX, yForNorm(activePoint.normalized.estrogen)), HormoneEstradiolColor.copy(alpha = e2Alpha), surfaceColor, dotRadius, ringRadius)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Day 1",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (onHormonalBirthControl) {
                    "Hormonal BC · Steady Curves"
                } else {
                    "Ovulation ~Day $predictedOvulationDay"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (onHormonalBirthControl) MaterialTheme.colorScheme.secondary else ovulatoryColors.accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Day $cycleLength",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun DrawScope.drawSmoothHormoneCurve(
    points: List<Offset>,
    color: Color,
    fillAlpha: Float,
    baselineY: Float,
    strokeWidth: Float
) {
    if (points.size < 2) return

    val linePath = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 0 until points.size - 1) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val midX = (p0.x + p1.x) * 0.5f
            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
    }

    val fillPath = Path().apply {
        addPath(linePath)
        lineTo(points.last().x, baselineY)
        lineTo(points.first().x, baselineY)
        close()
    }

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = fillAlpha), color.copy(alpha = 0.0f))
        )
    )

    drawPath(
        path = linePath,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun DrawScope.drawActiveDot(
    center: Offset,
    color: Color,
    surfaceColor: Color,
    innerRadius: Float,
    outerRadius: Float
) {
    drawCircle(color = surfaceColor, radius = outerRadius, center = center)
    drawCircle(color = color, radius = innerRadius, center = center)
}

@Composable
fun PhaseProportionBar(
    boundaries: CycleEngine.CyclePhaseBoundaries,
    selectedCycleDay: Int,
    modifier: Modifier = Modifier
) {
    val menstrualColors = phaseColorsFor(PhaseId.MENSTRUAL)
    val follicularColors = phaseColorsFor(PhaseId.FOLLICULAR)
    val ovulatoryColors = phaseColorsFor(PhaseId.OVULATORY)
    val lutealColors = phaseColorsFor(PhaseId.LUTEAL)

    val mCount = (boundaries.menstrualRange.last - boundaries.menstrualRange.first + 1).coerceAtLeast(1)
    val fCount = (boundaries.follicularRange.last - boundaries.follicularRange.first + 1).coerceAtLeast(1)
    val oCount = (boundaries.ovulatoryRange.last - boundaries.ovulatoryRange.first + 1).coerceAtLeast(1)
    val lCount = (boundaries.lutealRange.last - boundaries.lutealRange.first + 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        val segments = listOf(
            Triple(mCount, menstrualColors.accent, selectedCycleDay in boundaries.menstrualRange),
            Triple(fCount, follicularColors.accent, selectedCycleDay in boundaries.follicularRange),
            Triple(oCount, ovulatoryColors.accent, selectedCycleDay in boundaries.ovulatoryRange),
            Triple(lCount, lutealColors.accent, selectedCycleDay in boundaries.lutealRange)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            segments.forEachIndexed { index, (count, color, active) ->
                val shape = when (index) {
                    0 -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                    segments.lastIndex -> RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
                    else -> RectangleShape
                }
                Box(
                    modifier = Modifier
                        .weight(count.toFloat())
                        .height(8.dp)
                        .then(if (active) Modifier.shadow(elevation = 4.dp, shape = shape) else Modifier)
                        .clip(shape)
                        .background(color.copy(alpha = if (active) 1f else 0.38f))
                ) {
                    if (active) {
                        PhaseRipple(key = selectedCycleDay)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple("Period", menstrualColors.accent, selectedCycleDay in boundaries.menstrualRange),
                Triple("Follicular", follicularColors.accent, selectedCycleDay in boundaries.follicularRange),
                Triple("Ovulation", ovulatoryColors.accent, selectedCycleDay in boundaries.ovulatoryRange),
                Triple("Luteal", lutealColors.accent, selectedCycleDay in boundaries.lutealRange)
            ).forEach { (label, color, active) ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    PhaseTinyLegend(label, color, active)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.PhaseRipple(key: Int) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(key) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawBehind {
                val p = progress.value
                if (p >= 1f) return@drawBehind
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width * (0.2f + p * 0.9f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f * (1f - p)),
                            Color.White.copy(alpha = 0f)
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
    )
}

@Composable
private fun PhaseTinyLegend(
    label: String,
    color: Color,
    isActive: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.testTag("phase_legend_${label.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .size(if (isActive) 8.dp else 6.dp)
                .shadow(elevation = if (isActive) 3.dp else 0.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(if (isActive) color else color.copy(alpha = 0.25f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}
