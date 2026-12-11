package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TavernDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = TavernObsidian,
    primaryContainer = DeepBronze,
    onPrimaryContainer = ParchmentCream,
    secondary = ManaCrystalBlue,
    onSecondary = TavernObsidian,
    secondaryContainer = ManaCrystalDark,
    onSecondaryContainer = ParchmentCream,
    tertiary = FelViolet,
    onTertiary = ParchmentCream,
    background = TavernObsidian,
    onBackground = ParchmentCream,
    surface = TavernMahogany,
    onSurface = ParchmentCream,
    surfaceVariant = TavernWoodSurface,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerHigh = TavernWoodElevated,
    outline = TavernBorder,
    error = HealthCrimson,
    onError = ParchmentCream
)

private val TavernShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun TavernaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TavernDarkColorScheme,
        typography = TavernTypography,
        shapes = TavernShapes,
        content = content
    )
}
