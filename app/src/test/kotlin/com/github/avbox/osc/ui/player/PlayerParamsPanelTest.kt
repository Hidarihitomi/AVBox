package com.github.avbox.osc.ui.player

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.player.effect.PictureEffectUnavailableReason
import com.github.avbox.osc.player.effect.PicturePreset
import com.github.avbox.osc.player.effect.PictureProfile
import com.github.avbox.osc.player.state.ParamsChoice
import com.github.avbox.osc.player.state.ParamsSheetState
import com.github.avbox.osc.player.state.ParamsTab
import com.github.avbox.osc.player.state.PictureParamsState
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.components.settingsSwitchColors
import com.github.avbox.osc.ui.settings.CouiSharedControls
import com.github.avbox.osc.ui.settings.couiAppColorScheme
import com.github.avbox.osc.ui.theme.DefaultThemeConfig
import com.github.avbox.osc.ui.theme.LocalDefaultControlAccent
import com.github.avbox.osc.ui.theme.LocalThemeAccent
import com.github.avbox.osc.ui.theme.LocalThemeConfig
import com.github.avbox.osc.ui.theme.ThemeAccent
import com.github.avbox.osc.ui.theme.cardContainer
import com.github.avbox.osc.util.ThemeSource
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "en-rUS-w880dp-h400dp-land-mdpi")
class PlayerParamsPanelTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()
    private var dark by mutableStateOf(false)
    private var custom by mutableStateOf(false)
    private var backdrop by mutableStateOf(Color.Black)
    private var osd by mutableStateOf(false)
    private var tab by mutableStateOf(ParamsTab.Playback)
    private var show by mutableStateOf(true)
    private val events = mutableListOf<String>()
    private lateinit var view: View
    private lateinit var speedLabel: String
    private lateinit var pictureLabel: String
    private lateinit var playbackLabel: String
    private lateinit var resetLabel: String
    private lateinit var osdLabel: String
    private lateinit var searchLabel: String
    private var accent = Color.Unspecified
    private var onAccent = Color.Unspecified
    private var surface = Color.Unspecified
    private var focus = Color.Unspecified

    private fun mount(side: Boolean = true, height: Dp? = null, withPicture: Boolean = false, search: Boolean = true) {
        val choice = ParamsChoice(listOf("硬解码", "软解码"), 0) { events.add("decode:$it") }
        val picture = PictureParamsState(
            preset = PicturePreset.Custom, tuning = PictureProfile(),
            unavailableReason = PictureEffectUnavailableReason.None,
            anime4kTierText = Res.string.player_anime4k_title,
            anime4kEnabled = false, anime4kUnavailable = false, anime4kSharpen = 0f, anime4kDeblur = false,
            onAnime4kToggled = {}, onAnime4kSharpenChanged = {}, onAnime4kDeblurToggled = {},
            onPresetSelected = {}, onTuningChanged = {}, onReset = {}, onCompareChanged = {},
        )
        val sheet = ParamsSheetState(
            player = ParamsChoice(listOf("Media3"), 0) {},
            speed = ParamsChoice(listOf("0.75x", "1.0x", "1.25x", "1.5x", "1.75x", "2.0x", "3.0x"), 1) {
                events.add("speed:$it")
            },
            scale = ParamsChoice(listOf("默认", "16:9", "4:3", "填充", "原始", "裁剪"), 0) { events.add("scale:$it") },
            picture = if (withPicture) picture else null,
            timeStartText = "", timeEndText = "", onSetTimeStart = {}, onSetTimeEnd = {}, onResetTime = {},
            onSearchDanmu = if (search) ({ events.add("search"); Unit }) else null,
        )
        rule.setContent {
            view = LocalView.current
            osdLabel = stringResource(Res.string.player_info)
            searchLabel = stringResource(Res.string.player_menu_search_danmu)
            speedLabel = stringResource(Res.string.player_params_speed)
            pictureLabel = stringResource(Res.string.player_menu_picture)
            playbackLabel = stringResource(Res.string.player_menu_params)
            resetLabel = stringResource(Res.string.player_picture_reset)
            val config = DefaultThemeConfig.copy(
                source = if (custom) ThemeSource.CUSTOM else ThemeSource.SYSTEM,
                seedArgb = 0xffca144f.toInt(), pureBlack = dark,
            )
            val wallpaper = if (dark) ThemeAccent(Color(0xff90e6c0), Color(0xff003828))
                else ThemeAccent(Color(0xff006a49), Color.White)
            val palette = couiAppColorScheme(config, dark, wallpaper)
            accent = palette.accent
            onAccent = palette.onAccent
            CompositionLocalProvider(
                LocalThemeConfig provides config,
                LocalThemeAccent provides if (custom) ThemeAccent(accent, onAccent) else null,
                LocalDefaultControlAccent provides wallpaper,
            ) {
                CouiTheme(darkTheme = dark, colorScheme = palette) {
                    CouiSharedControls {
                        focus = settingsSwitchColors().focusOutline
                        surface = androidx.compose.material3.MaterialTheme.colorScheme.cardContainer
                        val size = if (height == null) Modifier else Modifier.height(height)
                        Box(size.fillMaxSize().background(backdrop).testTag("screen")) {
                            if (show) PlayerParamsSheet(
                                sheet, choice, tab, { tab = it }, osd, { osd = !osd }, side,
                                onDismiss = { events.add("dismiss"); show = false },
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun fullyVisible(text: String): Rect {
        val node = rule.onNodeWithText(text).assertIsDisplayed().fetchSemanticsNode()
        val bounds = node.boundsInRoot
        val root = rule.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
        assertTrue("$text clipped: $bounds, size=${node.size}", bounds.height >= node.size.height - 1f)
        assertTrue("$text outside $root: $bounds", bounds.top >= root.top && bounds.bottom <= root.bottom)
        return bounds
    }

    @Test fun landscapeKeepsActionsWholeAndCommitsTheSevenStopSpeedOnce() {
        mount()
        val info = fullyVisible(osdLabel)
        val search = fullyVisible(searchLabel)
        assertTrue(info.right <= search.left)
        rule.onNodeWithText(osdLabel).performTouchInput { click() }.assertIsSelected()
        rule.onNodeWithContentDescription(speedLabel).performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1.0x"))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(5f) }
        rule.onNodeWithText("2.0x").assertIsDisplayed()
        rule.onNodeWithText("裁剪").performScrollTo().performTouchInput { click() }
        assertEquals(info, fullyVisible(osdLabel))
        rule.onNodeWithText(searchLabel).performClick()
        rule.runOnIdle { assertEquals(listOf("speed:5", "scale:5", "search", "dismiss"), events) }
    }

    @Test fun pictureAndPlaybackKeepIndependentScrollAndTheTabsStayReachable() {
        mount(withPicture = true)
        val info = fullyVisible(osdLabel)
        rule.onNodeWithText(pictureLabel).performTouchInput { click() }
        rule.onNodeWithText(resetLabel).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(playbackLabel).assertIsDisplayed().performTouchInput { click() }
        rule.onNodeWithText("Media3").assertIsDisplayed()
        assertEquals(info, fullyVisible(osdLabel))
        rule.onNodeWithText(pictureLabel).performTouchInput { click() }
        rule.onNodeWithText(resetLabel).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "zh-rCN-w880dp-h400dp-land-xhdpi")
    fun screenshotAspectRatioFitsTheScaleButtonsBeforeThePinnedActions() {
        mount(withPicture = true)
        val last = fullyVisible("裁剪")
        val info = fullyVisible(osdLabel)
        assertTrue(last.bottom <= info.top)
        assertTrue(fullyVisible(searchLabel).left >= info.right)
        rule.onNodeWithText("默认").assertIsSelected()
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h720dp-port-mdpi")
    fun portraitTrackDrawerAvoidsHalfScreenSqueezeAndKeepsDismissArea() {
        rule.setContent {
            CouiTheme(darkTheme = false) {
                CouiSharedControls {
                    Box(Modifier.fillMaxSize().testTag("screen")) {
                        PlayerDialog(onDismiss = { events.add("dismiss") }, slideFromEnd = true) {
                            SheetPanel(220.dp, Modifier.testTag("tracks")) { SheetTitle("Audio") }
                        }
                    }
                }
            }
        }
        val root = rule.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
        val list = rule.onNodeWithTag("tracks").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("tracks=$list, viewport=$root", list.width >= 300f && list.left > root.left + 24f)
        rule.onNodeWithTag("screen").performTouchInput { click(centerLeft) }
        rule.runOnIdle { assertEquals(listOf("dismiss"), events) }
    }

    @Test fun shortPanelScrollsActionsWithBodyAndAllowsOutsideDismissal() {
        mount(height = 196.dp, withPicture = true)
        rule.onNodeWithText(searchLabel).performScrollTo()
        fullyVisible(searchLabel)
        rule.onNodeWithText("Media3").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("screen").performTouchInput { click(centerLeft) }
        rule.runOnIdle { assertEquals(listOf("dismiss"), events) }
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h700dp-port-mdpi")
    fun portraitBottomSheetWithOnlyInfoKeepsFullWidthAndCanScroll() {
        mount(side = false, search = false)
        rule.onNodeWithText(osdLabel).performScrollTo()
        assertTrue(fullyVisible(osdLabel).width > 260f)
        rule.onNodeWithText(searchLabel).assertDoesNotExist()
        rule.onNodeWithText("软解码").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(listOf("decode:1"), events) }
    }

    private fun render(): Bitmap = rule.runOnIdle {
        Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
    }

    private fun count(bitmap: Bitmap, area: Rect, color: Color): Int {
        var result = 0
        for (x in area.left.toInt() until area.right.toInt()) for (y in area.top.toInt() until area.bottom.toInt()) {
            if (bitmap.getPixel(x, y) == color.toArgb()) result++
        }
        return result
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun renderedAccentAndContrastMarksFollowThemeAndVideoDoesNotBleedIntoSurface() {
        mount(search = false)
        for ((night, userColor) in listOf(false to false, true to false, true to true, false to true)) {
            rule.runOnIdle { dark = night; custom = userColor; backdrop = Color.Black }
            rule.waitForIdle()
            val chip = fullyVisible("Media3")
            val slider = rule.onNodeWithContentDescription(speedLabel).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val image = render()
            assertEquals(accent.copy(alpha = 0.4f), focus)
            assertTrue("chip $chip, $accent", count(image, chip, accent) > 32)
            assertTrue("slider $slider, $accent", count(image, slider, accent) > 32)
            assertTrue("thumb/ticks $slider, $onAccent", count(image, slider, onAccent) > 12)
            val x = image.width - 6
            val y = image.height / 2
            assertEquals(surface.toArgb(), image.getPixel(x, y))
            rule.runOnIdle { backdrop = Color.White }
            val bright = render()
            assertEquals(surface.toArgb(), bright.getPixel(x, y))
            assertTrue(image.getPixel(6, y) != bright.getPixel(6, y))
        }
    }
}
