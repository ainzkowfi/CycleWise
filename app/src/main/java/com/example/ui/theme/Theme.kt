package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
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

private val DarkBotanicalColorScheme = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = Color(0xFF42100C),
    primaryContainer = Color(0xFF5D2721),
    onPrimaryContainer = TerracottaSoft,
    secondary = SageLight,
    onSecondary = Color(0xFF13291B),
    secondaryContainer = Color(0xFF2B4634),
    onSecondaryContainer = SageSoft,
    tertiary = PlumLight,
    onTertiary = Color(0xFF2D1732),
    tertiaryContainer = Color(0xFF4A3150),
    onTertiaryContainer = PlumSoft,
    background = DarkBark,
    onBackground = DarkParchment,
    surface = DarkSurface,
    onSurface = DarkParchment,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkWarmMuted,
    surfaceContainerLowest = DarkBark,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    outline = Color(0xFF4C3F39),
    outlineVariant = Color(0xFF3A2F2B)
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
fun phaseColorsFor(phaseId: PhaseId, darkTheme: Boolean = isSystemInDarkTheme()): PhaseVisualTokens {
    return if (darkTheme) {
        when (phaseId) {
            PhaseId.MENSTRUAL -> PhaseVisualTokens(TerracottaLight, Color(0xFF4E231E), TerracottaSoft)
            PhaseId.FOLLICULAR -> PhaseVisualTokens(SageLight, Color(0xFF243B2B), SageSoft)
            PhaseId.OVULATORY -> PhaseVisualTokens(AmberLight, Color(0xFF473011), AmberSoft)
            PhaseId.LUTEAL -> PhaseVisualTokens(PlumLight, Color(0xFF3E2943), PlumSoft)
        }
    } else {
        when (phaseId) {
            PhaseId.MENSTRUAL -> PhaseVisualTokens(TerracottaRose, TerracottaSoft, TerracottaDeep)
            PhaseId.FOLLICULAR -> PhaseVisualTokens(SageMoss, SageSoft, SageDeep)
            PhaseId.OVULATORY -> PhaseVisualTokens(AmberGold, AmberSoft, AmberDeep)
            PhaseId.LUTEAL -> PhaseVisualTokens(DuskPlum, PlumSoft, PlumDeep)
        }
    }
}

@Composable
fun CycleWiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Use our intentional Botanical Editorial color scheme for consistent, warm visual identity
    val colorScheme = if (darkTheme) DarkBotanicalColorScheme else LightBotanicalColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CycleWiseTypography,
        shapes = CycleWiseShapes,
        content = content
    )
}
