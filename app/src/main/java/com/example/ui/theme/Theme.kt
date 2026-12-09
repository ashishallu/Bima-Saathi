package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LiquidGlassDarkColorScheme = darkColorScheme(
    primary = RoyalBluePrimary,
    onPrimary = OnRoyalBluePrimary,
    primaryContainer = RoyalBlueContainer,
    onPrimaryContainer = OnRoyalBlueContainer,
    secondary = ForestSecondary,
    onSecondary = OnForestSecondary,
    secondaryContainer = ForestContainer,
    onSecondaryContainer = OnForestContainer,
    tertiary = MarigoldTertiary,
    onTertiary = OnMarigoldTertiary,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = OnMarigoldContainer,
    background = ObsidianBase,
    onBackground = IceWhiteText,
    surface = CreamSurface,
    onSurface = IceWhiteText,
    surfaceVariant = WarmSandSurfaceVariant,
    onSurfaceVariant = CoolSilverText,
    outline = EarthyOutline,
    outlineVariant = Color(0xFF363C4E),
    error = UrgentCrimson,
    onError = Color(0xFF3B0909),
    errorContainer = UrgentCrimsonContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

val BimaSaathiShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun BimaSaathiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // Cohesive industrial dark Liquid Glass theme across the entire app
    val colorScheme = LiquidGlassDarkColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BimaSaathiTypography,
        shapes = BimaSaathiShapes,
        content = content
    )
}
