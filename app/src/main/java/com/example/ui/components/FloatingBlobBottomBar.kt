package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppDestination
import kotlinx.coroutines.launch

private const val BLOB_DAMPING = 0.65f
private const val BLOB_STIFFNESS = 350f
private const val BLOB_TRAILING_STIFFNESS = 215f

/**
 * Floating pill-shaped segmented navigation bar with a fluid spring-animated blob
 * indicator that stretches organically between tabs and reveals the active label.
 */
@Composable
fun FloatingBlobBottomBar(
    currentDestination: AppDestination,
    destinations: List<AppDestination>,
    activeAccent: Color,
    activeContainer: Color,
    iconProvider: (AppDestination, Boolean) -> ImageVector,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    if (destinations.isEmpty()) return

    val selectedIndex = destinations.indexOf(currentDestination).coerceAtLeast(0)
    val inactiveWeight = 1f
    val activeWeight = if (destinations.size >= 4) 2.15f else 1.8f

    val blobColor by animateColorAsState(
        targetValue = activeContainer,
        animationSpec = spring(
            dampingRatio = BLOB_DAMPING,
            stiffness = BLOB_STIFFNESS
        ),
        label = "floating_blob_color"
    )
    val blobBorderColor by animateColorAsState(
        targetValue = activeAccent.copy(alpha = 0.16f),
        animationSpec = spring(
            dampingRatio = BLOB_DAMPING,
            stiffness = BLOB_STIFFNESS
        ),
        label = "floating_blob_border_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("bottom_nav_bar"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            ),
            shadowElevation = 12.dp,
            tonalElevation = 2.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .height(50.dp)
                    .clip(CircleShape)
            ) {
                val density = LocalDensity.current
                val trackWidthPx = with(density) { maxWidth.toPx() }
                val totalWeight = inactiveWeight * (destinations.size - 1) + activeWeight
                val unitWidthPx = if (totalWeight > 0f) trackWidthPx / totalWeight else 0f
                val targetStart = selectedIndex * unitWidthPx * inactiveWeight
                val targetWidth = unitWidthPx * activeWeight
                val targetEnd = targetStart + targetWidth

                val blobStart = remember { Animatable(targetStart) }
                val blobEnd = remember { Animatable(targetEnd) }
                var hasInitialized by remember { mutableStateOf(false) }
                var previousCount by remember { mutableIntStateOf(destinations.size) }
                var previousTrackWidth by remember { mutableStateOf(trackWidthPx) }

                LaunchedEffect(selectedIndex, trackWidthPx, destinations.size) {
                    val layoutChanged = !hasInitialized ||
                        previousCount != destinations.size ||
                        kotlin.math.abs(previousTrackWidth - trackWidthPx) > 1f

                    if (layoutChanged) {
                        blobStart.snapTo(targetStart)
                        blobEnd.snapTo(targetEnd)
                        hasInitialized = true
                        previousCount = destinations.size
                        previousTrackWidth = trackWidthPx
                        return@LaunchedEffect
                    }

                    val movingRight = targetStart >= blobStart.value
                    val leadingSpec = spring<Float>(
                        dampingRatio = BLOB_DAMPING,
                        stiffness = BLOB_STIFFNESS
                    )
                    val trailingSpec = spring<Float>(
                        dampingRatio = BLOB_DAMPING,
                        stiffness = BLOB_TRAILING_STIFFNESS
                    )

                    launch {
                        blobStart.animateTo(
                            targetValue = targetStart,
                            animationSpec = if (movingRight) trailingSpec else leadingSpec
                        )
                    }
                    launch {
                        blobEnd.animateTo(
                            targetValue = targetEnd,
                            animationSpec = if (movingRight) leadingSpec else trailingSpec
                        )
                    }
                }

                val blobPath = remember { Path() }
                val strokeWidthPx = with(density) { 1.dp.toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val rawLeft = minOf(blobStart.value, blobEnd.value)
                            val rawRight = maxOf(blobStart.value, blobEnd.value)
                            val left = rawLeft.coerceIn(0f, size.width)
                            val right = rawRight.coerceIn(0f, size.width)
                            val width = (right - left).coerceAtLeast(size.height * 0.5f)
                            val height = size.height

                            val stretchPx = (width - targetWidth).coerceAtLeast(0f)
                            val stretchRatio = (stretchPx / (size.width * 0.42f)).coerceIn(0f, 1f)
                            val waistPinch = height * 0.14f * stretchRatio
                            val capInset = height * 0.04f * stretchRatio

                            val top = capInset
                            val bottom = height - capInset
                            val effHeight = (bottom - top).coerceAtLeast(4f)
                            val radius = effHeight / 2f

                            if (stretchRatio < 0.03f || width <= effHeight * 1.15f) {
                                drawRoundRect(
                                    color = blobColor,
                                    topLeft = Offset(left, top),
                                    size = Size(width, effHeight),
                                    cornerRadius = CornerRadius(radius, radius)
                                )
                                drawRoundRect(
                                    color = blobBorderColor,
                                    topLeft = Offset(left + strokeWidthPx / 2f, top + strokeWidthPx / 2f),
                                    size = Size(
                                        (width - strokeWidthPx).coerceAtLeast(0f),
                                        (effHeight - strokeWidthPx).coerceAtLeast(0f)
                                    ),
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(width = strokeWidthPx)
                                )
                            } else {
                                // Organic metaball-like waist pinch while stretching across tabs.
                                val midX = left + width / 2f
                                val arcControl = radius * 0.55228475f
                                blobPath.reset()
                                blobPath.moveTo(left + radius, top)
                                blobPath.cubicTo(
                                    midX - (width * 0.18f), top + waistPinch,
                                    midX + (width * 0.18f), top + waistPinch,
                                    right - radius, top
                                )
                                blobPath.cubicTo(
                                    right - radius + arcControl, top,
                                    right, top + radius - arcControl,
                                    right, top + radius
                                )
                                blobPath.cubicTo(
                                    right, bottom - radius + arcControl,
                                    right - radius + arcControl, bottom,
                                    right - radius, bottom
                                )
                                blobPath.cubicTo(
                                    midX + (width * 0.18f), bottom - waistPinch,
                                    midX - (width * 0.18f), bottom - waistPinch,
                                    left + radius, bottom
                                )
                                blobPath.cubicTo(
                                    left + radius - arcControl, bottom,
                                    left, bottom - radius + arcControl,
                                    left, bottom - radius
                                )
                                blobPath.cubicTo(
                                    left, top + radius - arcControl,
                                    left + radius - arcControl, top,
                                    left + radius, top
                                )
                                blobPath.close()

                                drawPath(path = blobPath, color = blobColor)
                                drawPath(
                                    path = blobPath,
                                    color = blobBorderColor,
                                    style = Stroke(width = strokeWidthPx)
                                )
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        destinations.forEach { dest ->
                            val selected = dest == currentDestination
                            val interaction = remember { MutableInteractionSource() }

                            val segmentWeight by animateFloatAsState(
                                targetValue = if (selected) activeWeight else inactiveWeight,
                                animationSpec = spring(
                                    dampingRatio = BLOB_DAMPING,
                                    stiffness = BLOB_STIFFNESS
                                ),
                                label = "segment_weight_${dest.name}"
                            )
                            val tintColor by animateColorAsState(
                                targetValue = if (selected) {
                                    activeAccent
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = BLOB_STIFFNESS
                                ),
                                label = "segment_tint_${dest.name}"
                            )
                            val iconScale by animateFloatAsState(
                                targetValue = if (selected) 1.06f else 1f,
                                animationSpec = spring(
                                    dampingRatio = BLOB_DAMPING,
                                    stiffness = BLOB_STIFFNESS
                                ),
                                label = "segment_icon_scale_${dest.name}"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(segmentWeight.coerceAtLeast(0.5f))
                                    .height(50.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .selectable(
                                        selected = selected,
                                        interactionSource = interaction,
                                        // No ripple: the moving blob + press scale is the
                                        // feedback. A bounded ripple renders as a second
                                        // circle inscribed inside the blob.
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = { onSelect(dest) }
                                    )
                                    .pressScale(interaction)
                                    .padding(horizontal = 6.dp)
                                    .testTag("nav_${dest.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = iconProvider(dest, selected),
                                        contentDescription = dest.label,
                                        tint = tintColor,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                    AnimatedVisibility(
                                        visible = selected,
                                        enter = expandHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = BLOB_DAMPING,
                                                stiffness = BLOB_STIFFNESS
                                            ),
                                            expandFrom = Alignment.Start
                                        ) + fadeIn(animationSpec = tween(durationMillis = 150)),
                                        exit = shrinkHorizontally(
                                            animationSpec = tween(durationMillis = 120),
                                            shrinkTowards = Alignment.Start
                                        ) + fadeOut(animationSpec = tween(durationMillis = 90))
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    letterSpacing = 0.sp
                                                ),
                                                color = tintColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
