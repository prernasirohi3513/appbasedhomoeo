package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DeskSemanticColors(
    val draftFg: Color,
    val draftBg: Color,
    val finalFg: Color,
    val finalBg: Color,
    val amendedFg: Color,
    val amendedBg: Color,
    val discontinuedFg: Color,
    val discontinuedBg: Color,
    val calculatedFg: Color,
    val calculatedBg: Color,
    val warningFg: Color,
    val warningBg: Color,
    val hairline: Color
)

private val LightSemanticColors = DeskSemanticColors(
    draftFg = StatusDraftFg,
    draftBg = StatusDraftBg,
    finalFg = StatusFinalFg,
    finalBg = StatusFinalBg,
    amendedFg = StatusAmendedFg,
    amendedBg = StatusAmendedBg,
    discontinuedFg = StatusDiscFg,
    discontinuedBg = StatusDiscBg,
    calculatedFg = CalculatedFg,
    calculatedBg = CalculatedBg,
    warningFg = WarningFg,
    warningBg = WarningBg,
    hairline = HairlineDivider
)

private val DarkSemanticColors = DeskSemanticColors(
    draftFg = StatusDraftFgDark,
    draftBg = StatusDraftBgDark,
    finalFg = StatusFinalFgDark,
    finalBg = StatusFinalBgDark,
    amendedFg = StatusAmendedFgDark,
    amendedBg = StatusAmendedBgDark,
    discontinuedFg = StatusDiscFgDark,
    discontinuedBg = StatusDiscBgDark,
    calculatedFg = CalculatedFgDark,
    calculatedBg = CalculatedBgDark,
    warningFg = WarningFgDark,
    warningBg = WarningBgDark,
    hairline = HairlineDark
)

val LocalDeskColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = ClinicalTeal,
    onPrimary = Color.White,
    primaryContainer = ClinicalTealContainer,
    onPrimaryContainer = OnClinicalTealContainer,
    secondary = JyotishBronze,
    onSecondary = Color.White,
    secondaryContainer = JyotishBronzeContainer,
    onSecondaryContainer = OnJyotishBronzeContainer,
    tertiary = ReferenceIndigo,
    onTertiary = Color.White,
    tertiaryContainer = ReferenceIndigoContainer,
    onTertiaryContainer = OnReferenceIndigoContainer,
    background = ParchmentCanvas,
    onBackground = InkPrimary,
    surface = DossierPaper,
    onSurface = InkPrimary,
    surfaceVariant = StoneSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = DossierPaper,
    surfaceContainerLow = StoneSurfaceLow,
    surfaceContainer = StoneSurface,
    surfaceContainerHigh = StoneSurfaceHigh,
    outline = InkMuted,
    outlineVariant = HairlineDivider,
    error = StatusDiscFg,
    onError = Color.White,
    errorContainer = StatusDiscBg,
    onErrorContainer = StatusDiscFg
)

private val DarkColorScheme = darkColorScheme(
    primary = ClinicalTealDark,
    onPrimary = Color(0xFF0B2526),
    primaryContainer = ClinicalTealContainerDark,
    onPrimaryContainer = OnClinicalTealContainerDark,
    secondary = JyotishBronzeDark,
    onSecondary = Color(0xFF2A1806),
    secondaryContainer = JyotishBronzeContainerDark,
    onSecondaryContainer = OnJyotishBronzeContainerDark,
    tertiary = ReferenceIndigoDark,
    onTertiary = Color(0xFF141C2E),
    tertiaryContainer = ReferenceIndigoContainerDark,
    onTertiaryContainer = OnReferenceIndigoContainerDark,
    background = SlateCanvasDark,
    onBackground = InkPrimaryDark,
    surface = DossierDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = SlateSurfaceDark,
    onSurfaceVariant = InkSecondaryDark,
    surfaceContainerLowest = SlateCanvasDark,
    surfaceContainerLow = DossierDark,
    surfaceContainer = SlateSurfaceDark,
    surfaceContainerHigh = SlateSurfaceHighDark,
    outline = Color(0xFF838A90),
    outlineVariant = HairlineDark,
    error = StatusDiscFgDark,
    onError = Color(0xFF3A0F0F),
    errorContainer = StatusDiscBgDark,
    onErrorContainer = StatusDiscFgDark
)

val DeskShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun CaseDeskTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semantic = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalDeskColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = DeskShapes,
            content = content
        )
    }
}
