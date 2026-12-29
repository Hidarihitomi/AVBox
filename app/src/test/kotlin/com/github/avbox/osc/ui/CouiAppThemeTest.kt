package com.github.avbox.osc.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.settings.CouiAppTheme
import com.github.avbox.osc.ui.settings.CouiSharedControls
import com.github.avbox.osc.ui.settings.couiAppColorScheme
import com.github.avbox.osc.ui.settings.couiWindowBackground
import com.github.avbox.osc.ui.theme.DefaultGlassConfig
import com.github.avbox.osc.ui.theme.DefaultThemeConfig
import com.github.avbox.osc.ui.theme.LocalGlobalColorScheme
import com.github.avbox.osc.ui.theme.LocalThemeAccent
import com.github.avbox.osc.ui.theme.PaletteStyle
import com.github.avbox.osc.ui.theme.customScheme
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [31, 34], application = TestApplication::class)
class CouiAppThemeTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun rootThemeDrivesSharedControlsWithoutRequiringThemOnNativePages() {
        var config by mutableStateOf(DefaultThemeConfig.copy(mode = ThemeMode.LIGHT))
        lateinit var palette: CouiColorScheme
        var sharedAccent = Color.Unspecified
        var sharedSurface = Color.Unspecified
        var custom: Color? = null
        var dark = false
        var hasSharedThemeAtRoot = false
        rule.setContent {
            CouiAppTheme(config, DefaultGlassConfig, manageStatusBarIcons = true) {
                palette = CouiTheme.colorScheme
                dark = CouiTheme.isDark
                custom = LocalThemeAccent.current?.color
                hasSharedThemeAtRoot = LocalGlobalColorScheme.current != null
                CouiSharedControls {
                    sharedAccent = MaterialTheme.colorScheme.primary
                    sharedSurface = MaterialTheme.colorScheme.surface
                }
            }
        }
        fun checkShared() {
            assertEquals(false, hasSharedThemeAtRoot)
            assertEquals(palette.accent, sharedAccent)
            assertEquals(palette.background, sharedSurface)
            assertEquals(palette.background, config.couiWindowBackground())
        }
        rule.runOnIdle {
            checkShared()
            assertEquals(false, dark)
            assertNull(custom)
            assertEquals(Color(rule.activity.getColor(android.R.color.system_accent1_600)), palette.accent)
            config = config.copy(mode = ThemeMode.DARK, source = ThemeSource.CUSTOM)
        }
        rule.runOnIdle {
            checkShared()
            assertEquals(true, dark)
            assertEquals(CouiPresets.Dark.surface, palette.background)
            assertEquals(customScheme(config.seedArgb, true, config.style).primary, palette.accent)
            assertEquals(palette.accent, custom)
            config = config.copy(pureBlack = true, source = ThemeSource.SYSTEM)
        }
        rule.runOnIdle {
            checkShared()
            assertEquals(Color.Black, palette.background)
            assertEquals(Color(rule.activity.getColor(android.R.color.system_accent1_200)), palette.accent)
            assertNull(custom)
        }
    }

    @Test
    @Config(sdk = [34])
    fun allSavedStylesKeepTheirAccentAndForegroundInBothModes() {
        for (style in PaletteStyle.entries) {
            val config = DefaultThemeConfig.copy(source = ThemeSource.CUSTOM, style = style, seedArgb = 0xFF107482.toInt())
            for (dark in listOf(false, true)) {
                val scheme = customScheme(config.seedArgb, dark, style)
                val colors = couiAppColorScheme(config, dark)
                assertEquals(scheme.primary, colors.accent)
                assertEquals(scheme.onPrimary, colors.onAccent)
            }
        }
    }
}
