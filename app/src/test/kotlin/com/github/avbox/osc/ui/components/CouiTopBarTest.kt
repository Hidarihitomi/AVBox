package com.github.avbox.osc.ui.components

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiCollapsingAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class CouiTopBarTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun glassButtonRemainsClickableWithoutMeshSupport() {
        var clicks = 0
        rule.setContent {
            CouiTheme {
                CouiTopBarScaffold(
                    titleContent = {},
                    navigationIcon = {
                        CouiBarIconButton(
                            onClick = { clicks++ },
                            modifier = Modifier.testTag("back"),
                        ) {}
                    },
                ) { _, _ -> }
            }
        }
        rule.onNodeWithTag("back").assertIsDisplayed().performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun compactBarKeepsItsPositionWhenStatusBarHides() = checkStatusBarInsets(collapsing = false)

    @Test
    fun collapsingBarKeepsItsPositionWhenStatusBarHides() = checkStatusBarInsets(collapsing = true)

    private fun checkStatusBarInsets(collapsing: Boolean) {
        lateinit var view: View
        var bodyPadding = 0.dp
        val icon: @Composable () -> Unit = { Box(Modifier.size(24.dp).testTag("navigation")) }
        rule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(rule.activity.window, false) }
        rule.setContent {
            view = LocalView.current
            CouiTheme {
                if (collapsing) {
                    CouiCollapsingListScaffold(title = "Title", navigationIcon = icon) { bodyPadding = it }
                } else {
                    CouiTopBarScaffold(titleContent = {}, navigationIcon = icon) { top, _ -> bodyPadding = top }
                }
            }
        }
        val barHeight = if (collapsing) CouiCollapsingAppBarDefaults.collapsedTitleHeight
            else CouiTopAppBarDefaults.height
        val statusHeight = 32.dp
        val statusInsets = Insets.of(0, with(rule.density) { statusHeight.roundToPx() }, 0, 0)
        fun setStatusBarVisible(visible: Boolean) {
            rule.runOnIdle {
                val type = WindowInsetsCompat.Type.statusBars()
                val insets = WindowInsetsCompat.Builder()
                    .setInsets(type, if (visible) statusInsets else Insets.NONE)
                    .setInsetsIgnoringVisibility(type, statusInsets)
                    .setVisible(type, visible)
                    .build()
                ViewCompat.dispatchApplyWindowInsets(view, insets)
            }
            rule.runOnIdle { assertEquals(statusHeight + barHeight, bodyPadding) }
        }
        fun iconTop() = rule.onNodeWithTag("navigation").fetchSemanticsNode().boundsInRoot.top
        setStatusBarVisible(true)
        val shownTop = iconTop()
        setStatusBarVisible(false)
        assertEquals(shownTop, iconTop(), 0.5f)
    }
}
