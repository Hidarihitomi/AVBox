package com.github.avbox.osc.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeContent
import com.materialkolor.scheme.SchemeExpressive
import com.materialkolor.scheme.SchemeFidelity
import com.materialkolor.scheme.SchemeFruitSalad
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeNeutral
import com.materialkolor.scheme.SchemeRainbow
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.scheme.SchemeVibrant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

fun ThemeConfig.isDark(systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    else -> systemDark
}

internal fun resolveThemeScheme(platformScheme: ColorScheme?, config: ThemeConfig, dark: Boolean): ColorScheme {
    val base = platformScheme ?: if (dark) darkColorScheme() else lightColorScheme()
    return if (dark && config.pureBlack) base.toPureBlack() else base
}

data class ThemeAccent(val color: Color, val contentColor: Color)

// Desktop's platform palette is the blue preset. Resolve it for the target mode
// rather than inheriting a poster palette (or a light-mode foreground) in detail.
fun defaultControlAccent(dark: Boolean): ThemeAccent {
    val scheme = customScheme(BlueSeedArgb, dark, DefaultPaletteStyle)
    return ThemeAccent(scheme.primary, scheme.onPrimary)
}

fun resolveThemeAccent(config: ThemeConfig, dark: Boolean): ThemeAccent? {
    if (config.source != ThemeSource.CUSTOM) return null
    val palette = dynamicPalette(config.seedArgb, dark, config.style)
    val colors = MaterialDynamicColors()
    return ThemeAccent(Color(colors.primary.getArgb(palette)), Color(colors.onPrimary.getArgb(palette)))
}

private val schemeCache = ConcurrentHashMap<Triple<Int, Boolean, PaletteStyle>, ColorScheme>()

fun customScheme(seedArgb: Int, isDark: Boolean, style: PaletteStyle): ColorScheme =
    schemeCache.getOrPut(Triple(seedArgb, isDark, style)) {
        buildColorScheme(seedArgb, isDark, style)
    }

private val previewCache = ConcurrentHashMap<Pair<Int, PaletteStyle>, ColorScheme>()

suspend fun previewThemeScheme(seedArgb: Int, style: PaletteStyle): ColorScheme {
    previewCache[seedArgb to style]?.let { return it }
    return withContext(Dispatchers.Default) {
        previewCache.getOrPut(seedArgb to style) {
            buildColorScheme(seedArgb, isDark = false, style = style)
        }
    }
}

private fun buildColorScheme(seedArgb: Int, isDark: Boolean, style: PaletteStyle): ColorScheme =
    dynamicPalette(seedArgb, isDark, style).toColorScheme()

private fun dynamicPalette(seedArgb: Int, isDark: Boolean, style: PaletteStyle): DynamicScheme {
    val seed = Hct.fromInt(seedArgb)
    return when (style) {
        PaletteStyle.TonalSpot -> SchemeTonalSpot(seed, isDark, 0.0)
        PaletteStyle.Neutral -> SchemeNeutral(seed, isDark, 0.0)
        PaletteStyle.Vibrant -> SchemeVibrant(seed, isDark, 0.0)
        PaletteStyle.Expressive -> SchemeExpressive(seed, isDark, 0.0)
        PaletteStyle.Rainbow -> SchemeRainbow(seed, isDark, 0.0)
        PaletteStyle.FruitSalad -> SchemeFruitSalad(seed, isDark, 0.0)
        PaletteStyle.Monochrome -> SchemeMonochrome(seed, isDark, 0.0)
        PaletteStyle.Fidelity -> SchemeFidelity(seed, isDark, 0.0)
        PaletteStyle.Content -> SchemeContent(seed, isDark, 0.0)
    }
}

private fun DynamicScheme.toColorScheme(): ColorScheme {
    val colors = MaterialDynamicColors()
    fun DynamicColor.argb(): Color = Color(getArgb(this@toColorScheme))
    return if (isDark) {
        darkColorScheme(
        primary = colors.primary.argb(),
        onPrimary = colors.onPrimary.argb(),
        primaryContainer = colors.primaryContainer.argb(),
        onPrimaryContainer = colors.onPrimaryContainer.argb(),
        inversePrimary = colors.inversePrimary.argb(),
        secondary = colors.secondary.argb(),
        onSecondary = colors.onSecondary.argb(),
        secondaryContainer = colors.secondaryContainer.argb(),
        onSecondaryContainer = colors.onSecondaryContainer.argb(),
        tertiary = colors.tertiary.argb(),
        onTertiary = colors.onTertiary.argb(),
        tertiaryContainer = colors.tertiaryContainer.argb(),
        onTertiaryContainer = colors.onTertiaryContainer.argb(),
        background = colors.background.argb(),
        onBackground = colors.onBackground.argb(),
        surface = colors.surface.argb(),
        onSurface = colors.onSurface.argb(),
        surfaceVariant = colors.surfaceVariant.argb(),
        onSurfaceVariant = colors.onSurfaceVariant.argb(),
        surfaceTint = colors.surfaceTint.argb(),
        inverseSurface = colors.inverseSurface.argb(),
        inverseOnSurface = colors.inverseOnSurface.argb(),
        error = colors.error.argb(),
        onError = colors.onError.argb(),
        errorContainer = colors.errorContainer.argb(),
        onErrorContainer = colors.onErrorContainer.argb(),
        outline = colors.outline.argb(),
        outlineVariant = colors.outlineVariant.argb(),
        scrim = colors.scrim.argb(),
        surfaceBright = colors.surfaceBright.argb(),
        surfaceDim = colors.surfaceDim.argb(),
        surfaceContainer = colors.surfaceContainer.argb(),
        surfaceContainerHigh = colors.surfaceContainerHigh.argb(),
        surfaceContainerHighest = colors.surfaceContainerHighest.argb(),
        surfaceContainerLow = colors.surfaceContainerLow.argb(),
        surfaceContainerLowest = colors.surfaceContainerLowest.argb(),
        )
    } else {
        lightColorScheme(
        primary = colors.primary.argb(),
        onPrimary = colors.onPrimary.argb(),
        primaryContainer = colors.primaryContainer.argb(),
        onPrimaryContainer = colors.onPrimaryContainer.argb(),
        inversePrimary = colors.inversePrimary.argb(),
        secondary = colors.secondary.argb(),
        onSecondary = colors.onSecondary.argb(),
        secondaryContainer = colors.secondaryContainer.argb(),
        onSecondaryContainer = colors.onSecondaryContainer.argb(),
        tertiary = colors.tertiary.argb(),
        onTertiary = colors.onTertiary.argb(),
        tertiaryContainer = colors.tertiaryContainer.argb(),
        onTertiaryContainer = colors.onTertiaryContainer.argb(),
        background = colors.background.argb(),
        onBackground = colors.onBackground.argb(),
        surface = colors.surface.argb(),
        onSurface = colors.onSurface.argb(),
        surfaceVariant = colors.surfaceVariant.argb(),
        onSurfaceVariant = colors.onSurfaceVariant.argb(),
        surfaceTint = colors.surfaceTint.argb(),
        inverseSurface = colors.inverseSurface.argb(),
        inverseOnSurface = colors.inverseOnSurface.argb(),
        error = colors.error.argb(),
        onError = colors.onError.argb(),
        errorContainer = colors.errorContainer.argb(),
        onErrorContainer = colors.onErrorContainer.argb(),
        outline = colors.outline.argb(),
        outlineVariant = colors.outlineVariant.argb(),
        scrim = colors.scrim.argb(),
        surfaceBright = colors.surfaceBright.argb(),
        surfaceDim = colors.surfaceDim.argb(),
        surfaceContainer = colors.surfaceContainer.argb(),
        surfaceContainerHigh = colors.surfaceContainerHigh.argb(),
        surfaceContainerHighest = colors.surfaceContainerHighest.argb(),
        surfaceContainerLow = colors.surfaceContainerLow.argb(),
        surfaceContainerLowest = colors.surfaceContainerLowest.argb(),
        )
    }
}
