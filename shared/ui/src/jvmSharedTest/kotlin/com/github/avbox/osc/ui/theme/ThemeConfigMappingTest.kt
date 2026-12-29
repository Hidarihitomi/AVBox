package com.github.avbox.osc.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeConfigMappingTest {

    @Test
    fun storedStyleNameResolvesToPaletteStyle() {
        assertEquals(PaletteStyle.Vibrant, paletteStyleByName("Vibrant"))
        assertEquals(PaletteStyle.FruitSalad, paletteStyleByName("FruitSalad"))
    }

    @Test
    fun blankStyleNameFallsBackToDefault() {
        assertEquals(DefaultPaletteStyle, paletteStyleByName(""))
    }

    @Test
    fun unknownStyleNameFallsBackToDefault() {
        assertEquals(DefaultPaletteStyle, paletteStyleByName("NoSuchStyle"))
    }

    @Test
    fun defaultConfigFollowsSystemTheme() {
        assertEquals(ThemeSource.SYSTEM, DefaultThemeConfig.source)
        assertEquals(ThemeMode.FOLLOW_SYSTEM, DefaultThemeConfig.mode)
        assertFalse(DefaultThemeConfig.pureBlack)
        assertTrue(DefaultThemeConfig.isDark(true))
        assertFalse(DefaultThemeConfig.isDark(false))
    }

    @Test
    fun explicitModeOverridesSystemTheme() {
        assertFalse(DefaultThemeConfig.copy(mode = ThemeMode.LIGHT).isDark(true))
        assertTrue(DefaultThemeConfig.copy(mode = ThemeMode.DARK).isDark(false))
    }

    @Test
    fun controlAccentPrefersCustomThenPresetAndKeepsForegroundPaired() {
        val preset = ThemeAccent(Color.Blue, Color.White)
        val custom = ThemeAccent(Color.Yellow, Color.Black)
        for (base in listOf(lightColorScheme(), darkColorScheme())) {
            assertEquals(custom, resolveControlAccent(custom, preset, base))
            assertEquals(preset, resolveControlAccent(null, preset, base))
            assertEquals(ThemeAccent(base.primary, base.onPrimary), resolveControlAccent(null, null, base))
        }
    }

    @Test
    fun controlColorsChangeWithoutRecoloringPageOrOrdinaryText() {
        val accent = ThemeAccent(Color.Blue, Color.White)
        for (base in listOf(lightColorScheme(), darkColorScheme(), darkColorScheme().toPureBlack())) {
            val controls = base.withControlAccent(accent)
            assertEquals(base.onSurface, controls.onSurface)
            assertEquals(base.onSurfaceVariant, controls.onSurfaceVariant)
            assertEquals(base.surface, controls.surface)
            assertEquals(base.surfaceContainer, controls.surfaceContainer)
            assertEquals(base.background, controls.background)
            assertEquals(base.error, controls.error)
            assertEquals(base.surfaceTint, controls.surfaceTint)
            assertEquals(accent.color, controls.primary)
            assertEquals(accent.color, controls.secondary)
            assertEquals(accent.color, controls.tertiary)
            assertEquals(accent.contentColor, controls.onPrimary)
            assertEquals(accent.contentColor, controls.onSecondary)
            assertEquals(accent.contentColor, controls.onTertiary)
            assertEquals(controls.primaryContainer, controls.secondaryContainer)
            assertEquals(controls.primaryContainer, controls.tertiaryContainer)
            assertNotEquals(base.primaryContainer, controls.primaryContainer)
            assertNotEquals(base.primary, controls.primary)
        }
    }

    @Test
    fun customColorAndStyleChangeOnlyTheAccent() {
        val red = DefaultThemeConfig.copy(
            source = ThemeSource.CUSTOM,
            seedArgb = 0xFFFF0000.toInt(),
            style = PaletteStyle.Vibrant,
        )
        val green = red.copy(seedArgb = 0xFF00FF00.toInt(), style = PaletteStyle.Expressive)

        for (dark in listOf(false, true)) {
            val platform = if (dark) darkColorScheme() else lightColorScheme()
            assertEquals(platform, resolveThemeScheme(platform, red, dark))
            val fallback = resolveThemeScheme(null, DefaultThemeConfig, dark)
            for (custom in listOf(red, green)) {
                val resolved = resolveThemeScheme(null, custom, dark)
                assertEquals(fallback.surface, resolved.surface)
                assertEquals(fallback.background, resolved.background)
                assertEquals(fallback.primary, resolved.primary)
            }
            assertNotEquals(resolveThemeAccent(red, dark), resolveThemeAccent(green, dark))
            assertNull(resolveThemeAccent(DefaultThemeConfig, dark))
        }

        assertEquals(Color.Black, resolveThemeScheme(null, red.copy(pureBlack = true), dark = true).surface)
    }
}
