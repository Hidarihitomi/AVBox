@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.github.avbox.osc.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.R
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.components.LoadState
import com.github.avbox.osc.ui.components.LoadStateBox
import com.github.avbox.osc.ui.components.SettingsTestButton
import com.github.avbox.osc.ui.page.AVBoxLogo
import com.github.avbox.osc.ui.page.HomePullRefreshIndicator
import com.github.avbox.osc.ui.platform.PlatformLinearProgress
import com.github.avbox.osc.ui.player.SheetLoading
import com.github.avbox.osc.ui.settings.CouiAppTheme
import com.github.avbox.osc.ui.settings.CouiPosterTheme
import com.github.avbox.osc.ui.settings.CouiSharedControls
import com.github.avbox.osc.ui.theme.DefaultGlassConfig
import com.github.avbox.osc.ui.theme.DefaultPaletteStyle
import com.github.avbox.osc.ui.theme.DefaultThemeConfig
import com.github.avbox.osc.ui.theme.customScheme
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.ic_warning
import com.itos.coui.theme.CouiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [31, 34], application = TestApplication::class)
class CouiContentControlsTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun appForegroundKeepsItsThreeSlotsAcrossThemeChanges() {
        var dark by mutableStateOf(false)
        val sizes = listOf(26, 44, 72)
        rule.setContent {
            CouiTheme(darkTheme = dark) {
                Column {
                    sizes.forEach { size ->
                        AVBoxLogo(painterResource(R.drawable.ic_launcher_foreground), size.dp, Modifier.testTag("logo$size"))
                    }
                }
            }
        }
        repeat(2) {
            for (size in sizes) {
                rule.onNodeWithTag("logo$size").assertIsDisplayed()
                    .assertWidthIsEqualTo(size.dp).assertHeightIsEqualTo(size.dp)
            }
            rule.runOnIdle { dark = true }
        }
    }

    @Test
    fun loadingErrorRetryAndEmptyContentKeepTheirOwnActions() {
        var state by mutableStateOf<LoadState>(LoadState.Loading)
        var retries = 0
        rule.setContent {
            CouiTheme(darkTheme = true) {
                LoadStateBox(
                    state = state,
                    emptyText = "Empty",
                    errorText = "Fallback",
                    retryText = "Retry",
                    errorIconRes = Res.drawable.ic_warning,
                    onRetry = { retries++ },
                    emptyAction = { SettingsTestButton(text = "Add", onClick = {}) },
                )
            }
        }
        rule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertIsDisplayed()
        rule.runOnIdle { state = LoadState.Error("Unavailable") }
        rule.onNodeWithText("Unavailable").assertIsDisplayed()
        rule.onNodeWithText("Retry").performClick()
        rule.runOnIdle { assertEquals(1, retries); state = LoadState.Error() }
        rule.onNodeWithText("Fallback").assertIsDisplayed()
        rule.runOnIdle { state = LoadState.Empty }
        rule.onNodeWithText("Empty").assertIsDisplayed()
        rule.onNodeWithText("Add").assertHasClickAction()
        rule.onNodeWithText("Retry").assertDoesNotExist()
    }

    @Test
    fun loadingDisablesTestActionAndAllProgressIsExposed() {
        var busy by mutableStateOf(false)
        var count = 0
        rule.setContent {
            CouiTheme(darkTheme = false) {
                Column {
                    SettingsTestButton(text = "Test", onClick = { busy = true; count++ }, loading = busy)
                    PlatformLinearProgress()
                    Box(Modifier.size(50.dp)) { SheetLoading(30.dp) }
                }
            }
        }
        val loading = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)
        rule.onAllNodes(loading, useUnmergedTree = true).assertCountEquals(2)
        rule.onNodeWithText("Test").performClick().assertIsNotEnabled()
        rule.onAllNodes(loading, useUnmergedTree = true).assertCountEquals(3)
        rule.runOnIdle { assertEquals(1, count); busy = false }
        rule.onNodeWithText("Test").assertIsEnabled()
    }

    @Test
    fun pullUsesClampedProgressAndRemovesIdleIndicator() {
        var distance by mutableFloatStateOf(0f)
        rule.setContent {
            val state = rememberPullToRefreshState()
            LaunchedEffect(distance) { state.snapTo(distance) }
            CouiTheme(darkTheme = true) {
                HomePullRefreshIndicator(state, 5.dp, Modifier.testTag("pull"))
            }
        }
        rule.onNodeWithTag("pull").assertDoesNotExist()
        rule.runOnIdle { distance = 0.5f }
        rule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(0.5f, 0f..1f))).assertIsDisplayed()
        rule.runOnIdle { distance = 1.4f }
        rule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(1f, 0f..1f))).assertIsDisplayed()
        rule.runOnIdle { distance = 0f }
        rule.onNodeWithTag("pull").assertDoesNotExist()
    }

    @Test
    fun flatPosterKeepsControlHueAndDarkTextContrastWhenAppIsLight() {
        val config = DefaultThemeConfig.copy(mode = ThemeMode.LIGHT, source = ThemeSource.CUSTOM, seedArgb = 0xff117744.toInt())
        var dark by mutableStateOf(true)
        var nativeAccent = Color.Unspecified
        var sharedAccent = Color.Unspecified
        var foreground = Color.Unspecified
        val seed = 0xffbc3211.toInt()
        rule.setContent {
            CouiAppTheme(config, DefaultGlassConfig, manageStatusBarIcons = false) {
                CouiSharedControls {
                    CouiPosterTheme(customScheme(seed, dark, DefaultPaletteStyle), dark) {
                        nativeAccent = CouiTheme.colorScheme.accent
                        sharedAccent = MaterialTheme.colorScheme.primary
                        foreground = CouiTheme.colorScheme.onSurface
                    }
                }
            }
        }
        for (night in listOf(true, false)) {
            rule.runOnIdle { dark = night }
            rule.runOnIdle {
                assertEquals(customScheme(config.seedArgb, night, config.style).primary, nativeAccent)
                assertEquals(nativeAccent, sharedAccent)
                assertEquals(customScheme(seed, night, DefaultPaletteStyle).onSurface, foreground)
            }
        }
    }
}
