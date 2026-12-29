package com.github.avbox.osc.ui.player

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.player_ic_params_compare
import com.itos.coui.theme.CouiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [31], application = TestApplication::class)
class CouiPlayerSheetTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private val presses = mutableListOf<Boolean>()
    private var clicks = 0
    private var mounted by mutableStateOf(true)
    private var selected by mutableStateOf(false)
    private var buttonHeight = Dp.Unspecified

    private fun showPanel(side: Boolean = false) {
        rule.setContent {
            CouiTheme(darkTheme = true) {
                CompositionLocalProvider(LocalPlayerSidePanel provides side) {
                    SheetPanel(220.dp, Modifier.testTag("panel")) {
                        SheetTitle("Options")
                        buttonHeight = playerDim(PlayerDims.VS_40)
                        if (mounted) {
                            SheetButton(
                                text = "Compare",
                                modifier = Modifier.fillMaxWidth().testTag("compare"),
                                iconRes = Res.drawable.player_ic_params_compare,
                                selected = selected,
                                onPressChange = {
                                    selected = it
                                    presses.add(it)
                                },
                                onClick = { clicks++ },
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun pressAndReleaseKeepPanelDimensionsAndClickOnce() {
        showPanel()
        rule.onNodeWithTag("panel").assertWidthIsEqualTo(220.dp)
        rule.onNodeWithText("Options").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        val button = rule.onNodeWithTag("compare")
        button.assertHeightIsEqualTo(buttonHeight).assertIsNotSelected().assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        button.performTouchInput { down(center) }
        button.assertIsSelected()
        rule.runOnIdle {
            assertEquals(listOf(true), presses)
            assertEquals(0, clicks)
        }
        button.performTouchInput { up() }
        button.assertIsNotSelected()
        rule.runOnIdle {
            assertEquals(listOf(true, false), presses)
            assertEquals(1, clicks)
        }
        button.performClick()
        rule.runOnIdle { assertEquals(2, clicks) }
    }

    @Test
    @Config(sdk = [34])
    fun cancelAndDisposalEndCompareWithoutClick() {
        showPanel()
        val button = rule.onNodeWithTag("compare")
        button.performTouchInput { down(center) }
        button.assertIsSelected()
        button.performTouchInput { cancel() }
        button.assertIsNotSelected()
        button.performTouchInput { down(center) }
        button.assertIsSelected()
        rule.runOnIdle { mounted = false }
        button.assertDoesNotExist()
        rule.runOnIdle {
            assertEquals(listOf(true, false, true, false), presses)
            assertEquals(0, clicks)
        }
    }

    @Test
    fun sidePanelStillFillsItsParentAndRespondsToTap() {
        showPanel(side = true)
        rule.onNodeWithTag("panel").assertWidthIsAtLeast(221.dp)
        rule.onNodeWithTag("compare").performTouchInput { click() }
        rule.runOnIdle {
            assertEquals(listOf(true, false), presses)
            assertEquals(1, clicks)
        }
    }
}
