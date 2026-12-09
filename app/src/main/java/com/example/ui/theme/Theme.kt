package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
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
    background = KhadiBackground,
    onBackground = CharcoalOnBackground,
    surface = CreamSurface,
    onSurface = CharcoalOnBackground,
    surfaceVariant = WarmSandSurfaceVariant,
    onSurfaceVariant = CharcoalOnBackground,
    outline = EarthyOutline,
    error = UrgentCrimson,
    errorContainer = UrgentCrimsonContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = RoyalBlueDark,
    onPrimary = OnRoyalBlueDark,
    primaryContainer = RoyalBlueContainerDark,
    onPrimaryContainer = OnRoyalBlueContainerDark,
    secondary = ForestDark,
    onSecondary = OnForestDark,
    secondaryContainer = ForestContainerDark,
    onSecondaryContainer = OnForestContainerDark,
    tertiary = MarigoldDark,
    onTertiary = OnMarigoldDark,
    tertiaryContainer = MarigoldContainerDark,
    onTertiaryContainer = OnMarigoldContainerDark,
    background = DuskBackground,
    onBackground = WarmIvoryOnDark,
    surface = DuskSurface,
    onSurface = WarmIvoryOnDark,
    surfaceVariant = DuskSurfaceVariant,
    onSurfaceVariant = WarmIvoryOnDark,
    outline = EarthyOutline
)

val BimaSaathiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun BimaSaathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BimaSaathiTypography,
        shapes = BimaSaathiShapes,
        content = content
    )
}
