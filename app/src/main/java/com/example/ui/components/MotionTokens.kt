package com.example.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Motion tokens aligned with snappy, tactile design-engineering principles:
 * - Fast exponential ease-out curves under 250ms
 * - Subtle 0.97 press scale on interactive controls for immediate physical feedback
 */
object CycleMotion {
    val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    const val SNAPPY_MS = 180
    const val QUICK_MS = 120
    const val BAR_MS = 220

    fun <T> snappyTween() = tween<T>(durationMillis = SNAPPY_MS, easing = EaseOutExpo)
    fun <T> quickTween() = tween<T>(durationMillis = QUICK_MS, easing = EaseOutExpo)
    fun <T> barTween() = tween<T>(durationMillis = BAR_MS, easing = EaseOutExpo)

    /** Apple-style critically damped spring: graceful settle, no overshoot. */
    fun <T> springUi() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = CycleMotion.quickTween(),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
