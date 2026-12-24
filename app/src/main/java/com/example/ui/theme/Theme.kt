package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.domain.model.PhaseId

private val LightBotanicalColorScheme = lightColorScheme(
    primary = TerracottaRose,
    onPrimary = Color.White,
    primaryContainer = TerracottaSoft,
    onPrimaryContainer = TerracottaDeep,
    secondary = SageMoss,
    onSecondary = Color.White,
    secondaryContainer = SageSoft,
    onSecondaryContainer = SageDeep,
    tertiary = DuskPlum,
    onTertiary = Color.White,
    tertiaryContainer = PlumSoft,
    onTertiaryContainer = PlumDeep,
    background = LinenCream,
    onBackground = EspressoInk,
    surface = WarmAlabaster,
    onSurface = EspressoInk,
    surfaceVariant = SoftOat,
    onSurfaceVariant = CocoaMuted,
    surfaceContainerLowest = WarmAlabaster,
    surfaceContainerLow = SoftOat,
    surfaceContainer = WarmSand,
    outline = StoneDivider,
    outlineVariant = WarmSand
)

val CycleWiseShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

data class PhaseVisualTokens(
    val accent: Color,
    val container: Color,
    val onContainer: Color
)

@Composable
fun phaseColorsFor(phaseId: PhaseId): PhaseVisualTokens {
    return when (phaseId) {
        PhaseId.MENSTRUAL -> PhaseVisualTokens(TerracottaRose, TerracottaSoft, TerracottaDeep)
        PhaseId.FOLLICULAR -> PhaseVisualTokens(SageMoss, SageSoft, SageDeep)
        PhaseId.OVULATORY -> PhaseVisualTokens(AmberGold, AmberSoft, AmberDeep)
        PhaseId.LUTEAL -> PhaseVisualTokens(DuskPlum, PlumSoft, PlumDeep)
    }
}

/**
 * Keeps status bar and navigation bar icons dark on the enclosing Window
 * (Activity window or a ModalBottomSheet/Dialog window).
 */
@Composable
fun EnforceDarkSystemBarIcons() {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            val window = dialogWindow ?: view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun CycleWiseTheme(
    content: @Composable () -> Unit
) {
    EnforceDarkSystemBarIcons()
    // Light mode only, by design: the warm Botanical Editorial palette.
    MaterialTheme(
        colorScheme = LightBotanicalColorScheme,
        typography = CycleWiseTypography,
        shapes = CycleWiseShapes,
        content = content
    )
}
