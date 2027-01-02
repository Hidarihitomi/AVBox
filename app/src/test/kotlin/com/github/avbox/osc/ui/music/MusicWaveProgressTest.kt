package com.github.avbox.osc.ui.music

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.settings.CouiSharedControls
import com.itos.coui.theme.CouiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "en-rUS-w360dp-h800dp-port-xhdpi")
class MusicWaveProgressTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()
    private val seeks = mutableListOf<Long>()

    private fun showPlayer(duration: Long): SemanticsNodeInteraction {
        val state = MusicPlayerState().apply { applyTick(5_000L, duration, buffering = false, playing = false) }
        rule.setContent {
            CouiTheme(darkTheme = false) {
                CouiSharedControls {
                    MusicPlayerScreen(
                        state = state,
                        onTogglePlay = {}, onPrevious = {}, onNext = {},
                        onSeek = { seeks += it; state.updatePosition(it) },
                        onSelectQueue = {}, onCyclePlayMode = {}, onToggleCollect = {}, onCast = {},
                    )
                }
            }
        }
        return rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test
    fun noLyricsStillAllowsAccessibleSeekingAndClampedArrowSteps() {
        val bar = showPlayer(30_000L)
        bar.assertRangeInfoEquals(ProgressBarRangeInfo(5_000f, 0f..30_000f))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "0:05 / 0:30"))
            .performSemanticsAction(SemanticsActions.SetProgress) { assertFalse(it(Float.NaN)) }
            .performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(25_000f)) }
        bar.assertRangeInfoEquals(ProgressBarRangeInfo(25_000f, 0f..30_000f))
            .requestFocus().assertIsFocused()
        bar.performKeyInput { pressKey(Key.DirectionRight) }
        bar.performKeyInput { pressKey(Key.DirectionLeft) }
        bar.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(-1f)) }
        rule.runOnIdle { assertEquals(listOf(25_000L, 30_000L, 20_000L, 0L), seeks) }
    }

    @Test
    fun unknownDurationOffersNoSeekActionOrTouchSeek() {
        val bar = showPlayer(0L)
        bar.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
            .performTouchInput { click(); swipeRight() }
        rule.runOnIdle { assertTrue(seeks.isEmpty()) }
    }
}
