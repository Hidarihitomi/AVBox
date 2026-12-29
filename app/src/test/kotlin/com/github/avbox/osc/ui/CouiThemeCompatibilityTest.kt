package com.github.avbox.osc.ui

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.R
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.page.CouiThemeSettingsScreen
import com.github.avbox.osc.ui.settings.CouiAppTheme
import com.github.avbox.osc.ui.settings.CouiSharedControls
import com.github.avbox.osc.ui.settings.ThemeSettingsActions
import com.github.avbox.osc.ui.settings.couiWindowBackground
import com.github.avbox.osc.ui.theme.DefaultGlassConfig
import com.github.avbox.osc.ui.theme.DefaultThemeConfig
import com.github.avbox.osc.ui.theme.cardContainer
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_back
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [31, 34], application = TestApplication::class)
class CouiThemeCompatibilityTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun systemSplashMatchesDefaultDayAndNightPageBackgrounds() {
        for (night in listOf(false, true)) {
            val override = Configuration().apply {
                uiMode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            }
            val context = rule.activity.createConfigurationContext(override)
            assertEquals(DefaultThemeConfig.couiWindowBackground(night).toArgb(), context.getColor(R.color.window_background))
        }
    }

    @Test
    fun windowSharedPagesAndCardsFollowThemeChanges() {
        var config by mutableStateOf(DefaultThemeConfig.copy(mode = ThemeMode.DARK))
        lateinit var native: CouiColorScheme
        lateinit var shared: ColorScheme
        var foreground = Color.Unspecified
        var card = Color.Unspecified
        rule.setContent {
            CouiAppTheme(config, DefaultGlassConfig, manageStatusBarIcons = true) {
                native = CouiTheme.colorScheme
                CouiSharedControls {
                    shared = MaterialTheme.colorScheme
                    foreground = LocalContentColor.current
                    card = shared.cardContainer
                }
            }
        }
        fun verify() {
            val window = rule.activity.window.decorView.background as ColorDrawable
            assertEquals(native.background.toArgb(), window.color)
            assertEquals(native.background, shared.surfaceContainer)
            assertEquals(native.onSurface, foreground)
            assertEquals(native.card.compositeOver(native.background), card)
            assertEquals(card, shared.surfaceBright)
            assertNotEquals(shared.surfaceContainer, card)
        }
        rule.runOnIdle {
            verify()
            config = config.copy(pureBlack = true)
        }
        rule.runOnIdle {
            verify()
            assertEquals(Color.Black, shared.surfaceContainer)
            config = config.copy(mode = ThemeMode.LIGHT)
        }
        rule.runOnIdle { verify() }
    }

    @Test
    fun themeBackButtonHandlesOneTouchWithOrWithoutGlass() {
        var clicks = 0
        lateinit var backLabel: String
        rule.setContent {
            backLabel = stringResource(Res.string.common_back)
            CouiTheme(darkTheme = true) {
                CouiThemeSettingsScreen(DefaultThemeConfig, ThemeSettingsActions(), onNavigateBack = { clicks++ })
            }
        }
        rule.onNodeWithContentDescription(backLabel).assertIsDisplayed().performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, clicks) }
    }
}
