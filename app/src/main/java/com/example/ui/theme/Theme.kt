package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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

@Composable
fun CycleWiseTheme(
    content: @Composable () -> Unit
) {
    // Light mode only, by design: the warm Botanical Editorial palette.
    MaterialTheme(
        colorScheme = LightBotanicalColorScheme,
        typography = CycleWiseTypography,
        shapes = CycleWiseShapes,
        content = content
    )
}
