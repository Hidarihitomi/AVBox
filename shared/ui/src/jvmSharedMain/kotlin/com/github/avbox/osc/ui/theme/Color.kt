package com.github.avbox.osc.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp

val ColorScheme.cardContainer: Color
    @Composable get() = LocalCardContainerColor.current ?: defaultCardContainer

private val ColorScheme.defaultCardContainer: Color
    get() = if (surface.luminance() < 0.5f) Color(0xFF1F1F1F) else Color.White

val SuccessGreen: Color = Color(0xFF4CAF50)

internal fun ColorScheme.withControlAccent(
    accent: ThemeAccent,
    card: Color = defaultCardContainer,
): ColorScheme {
    val container = lerp(card, accent.color, 0.16f)
    val label = lerp(accent.color, onSurface, 0.4f)
    return copy(
        primary = accent.color,
        onPrimary = accent.contentColor,
        primaryContainer = container,
        onPrimaryContainer = label,
        inversePrimary = lerp(accent.color, inverseOnSurface, 0.5f),
        secondary = accent.color,
        onSecondary = accent.contentColor,
        secondaryContainer = container,
        onSecondaryContainer = label,
        tertiary = accent.color,
        onTertiary = accent.contentColor,
        tertiaryContainer = container,
        onTertiaryContainer = label,
    )
}

fun ColorScheme.toPureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainer = Color.Black,
    surfaceContainerLow = Color(0xFF060606),
    surfaceContainerHigh = Color(0xFF0B0B0B),
    surfaceContainerHighest = Color(0xFF121212),
    surfaceBright = Color(0xFF141414),
    surfaceVariant = Color(0xFF1F1F1F),
    surfaceTint = Color.Black,
)

@Composable
fun ColorScheme.filterChipColors(
    containerColor: Color? = null,
    accent: ThemeAccent? = null,
): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        containerColor = containerColor ?: surfaceBright,
        selectedContainerColor = accent?.color ?: primaryContainer,
        selectedLabelColor = accent?.contentColor ?: onPrimaryContainer,
    )
