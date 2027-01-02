package com.github.avbox.osc.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.util.ThemeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentContrastTest {
    private val seeds = listOf(
        0xFF000000.toInt(), 0xFF777777.toInt(), 0xFFFFFFFF.toInt(),
        0xFFFFFF00.toInt(), 0xFF00FF00.toInt(), 0xFFAA00FF.toInt(),
        0xFF1B6EF3.toInt(),
    )

    @Test
    fun contrastUsesRenderedAlphaRatherThanOpaqueForeground() {
        assertEquals(21f, accentContrastRatio(Color.White, Color.Black), 0.001f)
        assertEquals(1f, accentContrastRatio(Color.Black, Color.Black), 0.001f)
        assertEquals(1f, accentContrastRatio(Color.Transparent, Color.White), 0.001f)
        val translucent = Color.Black.copy(alpha = 0.4f)
        assertEquals(
            accentContrastRatio(translucent.compositeOver(Color.White), Color.White),
            accentContrastRatio(translucent, Color.White),
            0.001f,
        )
        assertTrue(accentContrastRatio(translucent, Color.White) < 4.5f)
    }

    @Test
    fun readableTintIsPreservedAndUnusableFallbackIsRepairedAcrossGrayRamp() {
        assertEquals(Color.White, readableAccentColor(Color.White, Color.Black, Color.Black))
        assertEquals(Color.Black, readableAccentColor(Color.Black, Color.White, Color.White))
        for (gray in 0..255) {
            val background = Color(gray, gray, gray)
            for (seed in seeds) {
                val preferred = Color(seed)
                val result = readableAccentColor(preferred, background, background)
                assertReadable("gray=$gray seed=$seed", result, background)
                if (accentContrastRatio(preferred, background) >= 4.5f) assertEquals(preferred, result)
                assertReadable(
                    "translucent gray=$gray seed=$seed",
                    readableAccentColor(preferred.copy(alpha = 0.3f), background, Color.Transparent),
                    background,
                )
            }
        }
    }

    @Test
    fun allPaletteAccentsKeepReadableControlPairsAndLeaveOtherRolesUntouched() {
        for (style in PaletteStyle.entries) {
            for (seed in seeds) {
                val config = DefaultThemeConfig.copy(source = ThemeSource.CUSTOM, seedArgb = seed, style = style)
                for (dark in listOf(false, true)) {
                    val accent = requireNotNull(resolveThemeAccent(config, dark))
                    val ordinary = if (dark) darkColorScheme() else lightColorScheme()
                    val poster = customScheme(0xFFBDAC17.toInt(), dark, style)
                    val bases = listOf(ordinary, poster) + if (dark) listOf(poster.toPureBlack()) else emptyList()
                    for (base in bases) {
                        val controls = base.withControlAccent(accent)
                        val context = "$style seed=$seed dark=$dark surface=${base.surface}"
                        assertEquals(accent.color, controls.primary)
                        assertEquals(accent.contentColor, controls.onPrimary)
                        assertEquals(controls.primary, controls.secondary)
                        assertEquals(controls.primary, controls.tertiary)
                        assertEquals(controls.onPrimary, controls.onSecondary)
                        assertEquals(controls.onPrimary, controls.onTertiary)
                        assertEquals(controls.primaryContainer, controls.secondaryContainer)
                        assertEquals(controls.primaryContainer, controls.tertiaryContainer)
                        assertEquals(controls.onPrimaryContainer, controls.onSecondaryContainer)
                        assertEquals(controls.onPrimaryContainer, controls.onTertiaryContainer)
                        assertReadable(context, controls.onPrimary, controls.primary)
                        assertReadable(context, controls.onPrimaryContainer, controls.primaryContainer)
                        assertReadable(context, controls.inversePrimary, controls.inverseSurface)
                        assertOrdinaryRolesUnchanged(base, controls)
                    }
                }
            }
        }
    }

    @Test
    fun explicitCardIsUsedAndReadableOriginalMixDoesNotDrift() {
        val accent = ThemeAccent(Color(0xFF6750A4), Color.White)
        val base = lightColorScheme()
        val card = Color(0xFFFAF0D8)
        val controls = base.withControlAccent(accent, card)
        val container = lerp(card, accent.color, 0.16f)
        val preferredLabel = lerp(accent.color, base.onSurface, 0.4f)
        assertEquals(container, controls.primaryContainer)
        assertTrue(accentContrastRatio(preferredLabel, container) >= 4.5f)
        assertEquals(preferredLabel, controls.onPrimaryContainer)
        assertOrdinaryRolesUnchanged(base, controls)
    }

    @Test
    fun selectedChipKeepsBackgroundAndContentAsOnePair() {
        val custom = ThemeAccent(Color.Yellow, Color.Black)
        for (base in listOf(lightColorScheme(), darkColorScheme(), darkColorScheme().toPureBlack())) {
            val controls = base.withControlAccent(custom)
            assertEquals(custom, controls.selectedChipAccent(custom))
            assertEquals(
                ThemeAccent(controls.primaryContainer, controls.onPrimaryContainer),
                controls.selectedChipAccent(null),
            )
            assertReadable("selected chip", controls.selectedChipAccent(null).contentColor, controls.selectedChipAccent(null).color)
        }
    }

    @Test
    fun desktopDefaultAccentFollowsTargetDarkModeNotPosterSeed() {
        val light = defaultControlAccent(false)
        val dark = defaultControlAccent(true)
        assertNotEquals(light, dark)
        for (targetDark in listOf(false, true)) {
            val preset = defaultControlAccent(targetDark)
            val expected = customScheme(BlueSeedArgb, targetDark, DefaultPaletteStyle)
            assertEquals(ThemeAccent(expected.primary, expected.onPrimary), preset)
            for (seed in seeds) {
                val poster = customScheme(seed, targetDark, PaletteStyle.Expressive)
                val controls = poster.withControlAccent(preset)
                assertEquals(preset.color, controls.primary)
                assertEquals(preset.contentColor, controls.onPrimary)
                assertOrdinaryRolesUnchanged(poster, controls)
            }
        }
    }

    private fun assertReadable(context: String, foreground: Color, background: Color) {
        val ratio = accentContrastRatio(foreground, background)
        assertTrue("$context: contrast=$ratio foreground=$foreground background=$background", ratio >= 4.5f)
    }

    private fun assertOrdinaryRolesUnchanged(base: ColorScheme, controls: ColorScheme) {
        // ColorScheme is not a data class. Inspect all packed-color role getters,
        // including newer fixed roles, so newly added roles cannot silently drift.
        val accentRoles = setOf(
            "Primary", "OnPrimary", "PrimaryContainer", "OnPrimaryContainer", "InversePrimary",
            "Secondary", "OnSecondary", "SecondaryContainer", "OnSecondaryContainer",
            "Tertiary", "OnTertiary", "TertiaryContainer", "OnTertiaryContainer",
        )
        val ordinaryRoles = ColorScheme::class.java.methods.filter {
            it.name.startsWith("get") && it.parameterCount == 0 && it.returnType == java.lang.Long.TYPE &&
                it.name.removePrefix("get").substringBefore('-') !in accentRoles
        }
        assertTrue("Expected actual ColorScheme role getters", ordinaryRoles.size >= 20)
        for (role in ordinaryRoles) assertEquals(role.name, role.invoke(base), role.invoke(controls))
    }
}
