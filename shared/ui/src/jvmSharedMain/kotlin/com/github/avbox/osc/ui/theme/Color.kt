package com.github.avbox.osc.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import kotlin.math.max
import kotlin.math.min

val ColorScheme.cardContainer: Color
    @Composable get() = LocalCardContainerColor.current ?: defaultCardContainer

private val ColorScheme.defaultCardContainer: Color
    get() = if (surface.luminance() < 0.5f) Color(0xFF1F1F1F) else Color.White

val SuccessGreen: Color = Color(0xFF4CAF50)

internal fun accentContrastRatio(foreground: Color, background: Color): Float {
    val foregroundLuminance = foreground.compositeOver(background).luminance()
    val backgroundLuminance = background.luminance()
    return (max(foregroundLuminance, backgroundLuminance) + 0.05f) /
        (min(foregroundLuminance, backgroundLuminance) + 0.05f)
}

// Keep the accent tint whenever it is readable. Arbitrary user accents and poster
// surfaces can otherwise make the interpolated container label almost disappear.
internal fun readableAccentColor(preferred: Color, background: Color, fallback: Color): Color {
    val minimumContrast = 4.5f
    if (accentContrastRatio(preferred, background) >= minimumContrast) return preferred
    val target = if (accentContrastRatio(fallback, background) >= minimumContrast) {
        fallback
    } else if (accentContrastRatio(Color.Black, background) > accentContrastRatio(Color.White, background)) {
        Color.Black
    } else {
        Color.White
    }
    var low = 0f
    var high = 1f
    repeat(12) {
        val fraction = (low + high) / 2f
        if (accentContrastRatio(lerp(preferred, target, fraction), background) >= minimumContrast) {
            high = fraction
        } else {
            low = fraction
        }
    }
    return lerp(preferred, target, high)
}

internal fun ColorScheme.withControlAccent(
    accent: ThemeAccent,
    card: Color = defaultCardContainer,
): ColorScheme {
    val container = lerp(card, accent.color, 0.16f)
    val label = readableAccentColor(lerp(accent.color, onSurface, 0.4f), container, onSurface)
    val inverseAccent = readableAccentColor(
        lerp(accent.color, inverseOnSurface, 0.5f), inverseSurface, inverseOnSurface,
    )
    return copy(
        primary = accent.color,
        onPrimary = accent.contentColor,
        primaryContainer = container,
        onPrimaryContainer = label,
        inversePrimary = inverseAccent,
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

internal fun ColorScheme.selectedChipAccent(accent: ThemeAccent?): ThemeAccent =
    accent ?: ThemeAccent(primaryContainer, onPrimaryContainer)

@Composable
fun ColorScheme.filterChipColors(
    containerColor: Color? = null,
    accent: ThemeAccent? = null,
): SelectableChipColors {
    val selected = selectedChipAccent(accent)
    return FilterChipDefaults.filterChipColors(
        containerColor = containerColor ?: surfaceBright,
        selectedContainerColor = selected.color,
        selectedLabelColor = selected.contentColor,
        selectedLeadingIconColor = selected.contentColor,
        selectedTrailingIconColor = selected.contentColor,
    )
}
