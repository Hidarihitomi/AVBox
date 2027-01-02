package com.github.avbox.osc.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.components.*
import com.github.avbox.osc.ui.theme.*
import com.github.avbox.osc.util.ThemeSource
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.CouiPageColors
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.theme.LocalCouiTextStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "w360dp-h800dp-port-mdpi")
class AccentThemeRegressionTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private fun textColor(text: String): Color {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single().layoutInput.style.color
    }

    @Test
    fun disabledSettingsRowsDimTitlesAndSummariesAndRestoreTheirNormalRoles() {
        var enabled by mutableStateOf(false)
        lateinit var colors: CouiPageColors
        rule.setContent {
            CouiTheme(darkTheme = false) {
                colors = couiSettingsColors()
                Column {
                    CouiOptionRow("Option", "Value", subtitle = "Option note", enabled = enabled, onClick = {})
                    CouiSwitchRow("Switch", subtitle = "Switch note", checked = true, enabled = enabled, onCheckedChange = {})
                    CouiSliderRow("Slider", 0.5f, "50%", 0f..1f, enabled = enabled, onValueChange = {}, onValueChangeFinished = {})
                }
            }
        }
        listOf("Option", "Option note", "Switch", "Switch note", "Slider").forEach {
            assertEquals(colors.disabled, textColor(it))
        }
        rule.runOnIdle { enabled = true }
        listOf("Option", "Switch", "Slider").forEach { assertEquals(colors.title, textColor(it)) }
        listOf("Option note", "Switch note").forEach { assertEquals(colors.summary, textColor(it)) }
    }

    @Test
    fun posterThemeKeepsItsSurfacesButUsesControlTintAndSuppressesItInPureBlack() {
        var pureBlack by mutableStateOf(false)
        val config = DefaultThemeConfig.copy(source = ThemeSource.CUSTOM, seedArgb = 0xFF7722CC.toInt())
        val poster = darkColorScheme(
            primary = Color(0xFFEE9900), surfaceTint = Color(0xFFEE9900),
            surface = Color(0xFF1D2027), onSurface = Color(0xFFF5F3FA),
        )
        var actual = poster
        rule.setContent {
            val activeConfig = config.copy(pureBlack = pureBlack)
            val palette = couiAppColorScheme(activeConfig, dark = false)
            CompositionLocalProvider(
                LocalThemeConfig provides activeConfig,
                LocalThemeAccent provides resolveThemeAccent(activeConfig, false),
            ) {
                CouiTheme(darkTheme = false, colorScheme = palette) {
                    CouiPosterTheme(poster, dark = true) { actual = MaterialTheme.colorScheme }
                }
            }
        }
        rule.runOnIdle {
            assertEquals(poster.surface, actual.surface)
            assertEquals(poster.onSurface, actual.onSurface)
            assertEquals(resolveThemeAccent(config, true)!!.color, actual.primary)
            assertEquals(actual.primary, actual.surfaceTint)
        }
        rule.runOnIdle { pureBlack = true }
        rule.runOnIdle {
            assertEquals(Color.Black, actual.surfaceTint)
            assertEquals(poster.surface, actual.surface)
        }
    }

    @Test
    fun episodeAndQualityLabelsUseTheLightSheetHostRatherThanTheDarkPoster() {
        val config = DefaultThemeConfig.copy(source = ThemeSource.CUSTOM, seedArgb = 0xff00875a.toInt())
        val light = requireNotNull(resolveThemeAccent(config, false))
        val info = com.github.avbox.osc.bean.VodInfo(
            playFlag = "test",
            seriesMap = linkedMapOf("test" to mutableListOf(com.github.avbox.osc.bean.VodInfo.VodSeries("Episode A"))),
        )
        val state = com.github.avbox.osc.ui.DetailUiState(
            info = info, episodeSheetOpen = true, qualityOptions = listOf("HD", "SD"),
        )
        val host = object : com.github.avbox.osc.ui.DetailHost {}
        rule.setContent {
            CompositionLocalProvider(LocalThemeConfig provides config, LocalThemeAccent provides light) {
                CouiTheme(darkTheme = false, colorScheme = couiAppColorScheme(config, false)) {
                    CouiSharedControls {
                        SheetHostScaffold {
                            CouiPosterTheme(darkColorScheme(), dark = true) {
                                com.github.avbox.osc.ui.EpisodeSheet(state, host, slideFromEnd = false, showQuality = true)
                            }
                        }
                    }
                }
            }
        }
        assertEquals(light.contentColor, textColor("Episode A"))
        assertEquals(light.contentColor, textColor("HD"))
    }

    @Test
    fun nativeCapsuleProvidesTheSameAnimatedContentLocalsToCouiAndMaterialChildren() {
        var enabled by mutableStateOf(true)
        var coui = Color.Unspecified
        var material = Color.Unspecified
        var stylesMatch = false
        rule.setContent {
            CouiTheme(darkTheme = false) {
                CouiCapsuleButton(onClick = {}, enabled = enabled, style = CouiButtonStyle.Primary) {
                    coui = LocalCouiContentColor.current
                    material = LocalContentColor.current
                    stylesMatch = LocalCouiTextStyle.current == LocalTextStyle.current
                    CouiText(text = "Action", kind = com.itos.coui.text.CouiTextKind.Button)
                }
            }
        }
        rule.runOnIdle {
            assertEquals(coui, material)
            assertEquals(true, stylesMatch)
        }
        rule.runOnIdle { enabled = false }
        rule.waitForIdle()
        rule.runOnIdle {
            assertEquals(coui, material)
            assertEquals(true, stylesMatch)
        }
    }
}
