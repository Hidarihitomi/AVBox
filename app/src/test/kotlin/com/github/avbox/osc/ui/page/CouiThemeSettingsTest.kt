package com.github.avbox.osc.ui.page

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.components.CouiSwitchRow
import com.github.avbox.osc.ui.components.CouiWindowBackdropHost
import com.github.avbox.osc.ui.components.couiSettingsColors
import com.github.avbox.osc.ui.settings.ThemeSettingsActions
import com.github.avbox.osc.ui.settings.couiAppColorScheme
import com.github.avbox.osc.ui.theme.DefaultThemeConfig
import com.github.avbox.osc.ui.theme.PaletteStyle
import com.github.avbox.osc.ui.theme.ThemeAccent
import com.github.avbox.osc.ui.theme.customScheme
import com.github.avbox.osc.ui.theme.isDark
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.material3.enhanceHctColor
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class CouiThemeSettingsTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun themeModeTabsSwitchAndFollowSystemChanges() {
        var config by mutableStateOf(DefaultThemeConfig)
        var systemDark by mutableStateOf(false)
        var renderedDark = false
        lateinit var follow: String
        lateinit var light: String
        lateinit var dark: String
        rule.setContent {
            follow = stringResource(Res.string.settings_language_system)
            light = stringResource(Res.string.theme_mode_light)
            dark = stringResource(Res.string.theme_mode_dark)
            CouiTheme(darkTheme = config.isDark(systemDark)) {
                renderedDark = CouiTheme.isDark
                CouiThemeSettingsScreen(
                    theme = config,
                    themeActions = ThemeSettingsActions(setMode = { config = config.copy(mode = it) }),
                    onNavigateBack = {},
                )
            }
        }
        fun tab(label: String) = rule.onNode(
            hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
        )
        tab(follow).assertIsSelected()
        tab(dark).performClick()
        tab(dark).assertIsSelected()
        rule.runOnIdle {
            assertEquals(ThemeMode.DARK, config.mode)
            assertEquals(true, renderedDark)
            systemDark = true
        }
        tab(light).performClick()
        tab(light).assertIsSelected()
        rule.runOnIdle {
            assertEquals(ThemeMode.LIGHT, config.mode)
            assertEquals(false, renderedDark)
        }
        tab(follow).performClick()
        tab(follow).assertIsSelected()
        rule.runOnIdle {
            assertEquals(ThemeMode.FOLLOW_SYSTEM, config.mode)
            assertEquals(true, renderedDark)
            systemDark = false
        }
        rule.runOnIdle { assertEquals(false, renderedDark) }
    }

    @Test
    fun pureBlackSwitchExposesStateAndDispatchesOncePerTap() {
        var config by mutableStateOf(DefaultThemeConfig)
        val updates = mutableListOf<Boolean>()
        lateinit var label: String
        rule.setContent {
            label = stringResource(Res.string.theme_pure_black)
            CouiTheme(darkTheme = true) {
                CouiThemeSettingsScreen(
                    theme = config,
                    themeActions = ThemeSettingsActions(setPureBlack = {
                        updates.add(it)
                        config = config.copy(pureBlack = it)
                    }),
                    onNavigateBack = {},
                )
            }
        }
        val toggle = rule.onNodeWithText(label)
        toggle.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        toggle.assertIsOff().performClick()
        toggle.assertIsOn().performClick()
        toggle.assertIsOff()
        rule.runOnIdle { assertEquals(listOf(true, false), updates) }
    }

    @Test
    fun disabledSwitchAnnouncesStateWithoutDispatching() {
        val updates = mutableListOf<Boolean>()
        rule.setContent {
            CouiTheme(darkTheme = false) {
                CouiSwitchRow(title = "Audio", checked = true, enabled = false) { updates.add(it) }
            }
        }
        rule.onNodeWithText("Audio").assertIsNotEnabled().assertIsOn().performClick()
        rule.runOnIdle { assertEquals(emptyList<Boolean>(), updates) }
    }

    @Test
    @Config(sdk = [32])
    fun customSeedEnablesStyleSelectionAndSystemSeedHidesIt() {
        var theme by mutableStateOf(DefaultThemeConfig.copy(seedArgb = 0xFF0000FF.toInt()))
        lateinit var red: String
        lateinit var modeTitle: String
        lateinit var system: String
        lateinit var style: String
        lateinit var vibrant: String
        rule.setContent {
            red = stringResource(Res.string.theme_seed_red)
            modeTitle = stringResource(Res.string.theme_mode)
            system = stringResource(Res.string.theme_seed_system)
            style = stringResource(Res.string.theme_palette_style)
            vibrant = stringResource(Res.string.theme_style_vibrant)
            CouiTheme(darkTheme = false) {
                CouiThemeSettingsScreen(
                    theme = theme,
                    themeActions = ThemeSettingsActions(
                        setSeed = { theme = theme.copy(seedArgb = it) },
                        setSource = { theme = theme.copy(source = it) },
                        setStyle = { theme = theme.copy(style = it) },
                    ),
                    onNavigateBack = {},
                )
            }
        }
        rule.onNodeWithText(style).assertDoesNotExist()
        rule.onNodeWithText(red).performScrollTo().performClick()
        rule.onNodeWithText(red).assertIsSelected()
        rule.runOnIdle {
            assertEquals(ThemeSource.CUSTOM, theme.source)
            assertEquals(0xFFD02020.toInt(), theme.seedArgb)
        }
        rule.onNodeWithText(style).performScrollTo().performClick()
        val option = rule.onNode(hasText(vibrant) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        option.performClick()
        option.assertDoesNotExist()
        rule.runOnIdle { assertEquals(PaletteStyle.Vibrant, theme.style) }
        rule.onNodeWithText(vibrant).assertExists()
        // Scroll back past the pinned header so a touch hits the row, just as on a phone.
        rule.onNodeWithText(modeTitle).performScrollTo()
        rule.onNodeWithText(system).assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals(ThemeSource.SYSTEM, theme.source) }
        rule.onNodeWithText(system).assertIsSelected()
        rule.onNodeWithText(style).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [32, 34])
    fun colorPickerDiscardsCancelledDraftAndCommitsOnlyConfirmedColor() {
        val initial = DefaultThemeConfig.copy(seedArgb = 0xFFFF0000.toInt())
        var theme by mutableStateOf(initial)
        val sources = mutableListOf<Int>()
        val seeds = mutableListOf<Int>()
        lateinit var custom: String
        lateinit var hue: String
        lateinit var saturation: String
        lateinit var brightness: String
        lateinit var cancel: String
        lateinit var confirm: String
        rule.setContent {
            custom = stringResource(Res.string.theme_seed_custom)
            hue = stringResource(Res.string.player_picture_hue)
            saturation = stringResource(Res.string.player_picture_saturation)
            brightness = stringResource(Res.string.live_brightness)
            cancel = stringResource(Res.string.common_cancel)
            confirm = stringResource(Res.string.common_confirm)
            CouiTheme(darkTheme = false, colorScheme = couiAppColorScheme(theme, dark = false)) {
                CouiWindowBackdropHost(overlay = {}) {
                    CouiThemeSettingsScreen(
                        theme = theme,
                        themeActions = ThemeSettingsActions(
                            setSource = {
                                sources.add(it)
                                theme = theme.copy(source = it)
                            },
                            setSeed = {
                                seeds.add(it)
                                theme = theme.copy(seedArgb = it)
                            },
                        ),
                        onNavigateBack = {},
                    )
                }
            }
        }
        val choice = rule.onNodeWithText(custom)
        fun slider(label: String) = rule.onNodeWithContentDescription(label)
        fun adjust(label: String, value: Float) {
            slider(label).performSemanticsAction(SemanticsActions.SetProgress) { check(it(value)) }
        }
        slider(hue).assertDoesNotExist()
        choice.performScrollTo().performClick()
        adjust(saturation, 0.5f)
        adjust(brightness, 0.25f)
        rule.onNodeWithText("#402020").assertExists()
        rule.onNodeWithText(cancel).assertIsDisplayed().performClick()
        slider(hue).assertDoesNotExist()
        rule.runOnIdle {
            assertEquals(initial, theme)
            assertEquals(emptyList<Int>(), sources)
            assertEquals(emptyList<Int>(), seeds)
        }
        choice.performScrollTo().performClick()
        val full = SemanticsMatcher.expectValue(
            SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(1f, 0f..1f),
        )
        slider(saturation).assert(full)
        slider(brightness).assert(full)
        adjust(hue, 120f)
        rule.onNodeWithText("#00FF00").assertExists()
        rule.onNodeWithText(confirm).assertIsDisplayed().performClick()
        slider(hue).assertDoesNotExist()
        rule.runOnIdle {
            assertEquals(listOf(ThemeSource.CUSTOM), sources)
            assertEquals(listOf(0xFF00FF00.toInt()), seeds)
        }
        choice.assertIsSelected().performScrollTo().performClick()
        slider(hue).assert(SemanticsMatcher.expectValue(
            SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(120f, 0f..360f),
        ))
        rule.onNodeWithText(cancel).assertIsDisplayed().performClick()
    }

    @Test
    fun appPaletteFollowsDarkModePureBlackAndCustomAccent() {
        var dark by mutableStateOf(true)
        var config by mutableStateOf(DefaultThemeConfig.copy(source = ThemeSource.CUSTOM))
        var systemAccent by mutableStateOf<ThemeAccent?>(null)
        lateinit var palette: CouiColorScheme
        var background = Color.Unspecified
        rule.setContent {
            CouiTheme(darkTheme = dark, colorScheme = couiAppColorScheme(config, dark, systemAccent)) {
                palette = CouiTheme.colorScheme
                background = couiSettingsColors().background
            }
        }
        rule.runOnIdle {
            val custom = customScheme(config.seedArgb, dark, config.style)
            assertEquals(CouiPresets.Dark.surface, background)
            assertEquals(custom.primary, palette.accent)
            assertEquals(custom.onPrimary, palette.onAccent)
            assertEquals(custom.primary, palette.accentOnSurface)
            assertEquals(enhanceHctColor(custom.primary, 49.0), palette.controlAccent)
            assertEquals(palette.controlAccent, palette.checkboxAccent)
            assertEquals(palette.controlAccent, palette.menuCheckboxAccent)
            config = config.copy(pureBlack = true)
        }
        rule.runOnIdle {
            assertEquals(Color.Black, background)
            dark = false
        }
        rule.runOnIdle {
            val custom = customScheme(config.seedArgb, dark, config.style)
            assertEquals(CouiPresets.Light.background, background)
            assertEquals(enhanceHctColor(custom.primary, 45.0), palette.controlAccent)
            config = config.copy(source = ThemeSource.SYSTEM)
        }
        val wallpaper = ThemeAccent(Color(0xFF006B5A), Color.White)
        rule.runOnIdle {
            assertEquals(CouiPresets.Light, palette)
            systemAccent = wallpaper
        }
        rule.runOnIdle {
            assertEquals(wallpaper.color, palette.accent)
            assertEquals(wallpaper.contentColor, palette.onAccent)
            assertEquals(enhanceHctColor(wallpaper.color, 45.0), palette.controlAccent)
        }
    }
}
