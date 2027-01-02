package com.github.avbox.osc.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.R
import com.github.avbox.osc.player.state.PlayerActions
import com.github.avbox.osc.player.state.PlayerUiState
import com.github.avbox.osc.testing.TestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.math.abs

private class NoopPlacementActions : PlayerActions {
    override fun toggleControls() = Unit
    override fun keepControlsAlive() = Unit
    override fun onNextClicked() = Unit
    override fun onPreClicked() = Unit
    override fun onPlayPauseClicked() = Unit
    override fun onScaleClicked() = Unit
    override fun onScaleLongClicked() = Unit
    override fun onSpeedClicked() = Unit
    override fun onSpeedLongClicked() = Unit
    override fun onPlayerClicked() = Unit
    override fun onPlayerLongClicked() = Unit
    override fun onTimeStartClicked() = Unit
    override fun onTimeStartLongClicked() = Unit
    override fun onTimeEndClicked() = Unit
    override fun onTimeEndLongClicked() = Unit
    override fun onTimeResetClicked() = Unit
    override fun onEpisodeClicked() = Unit
    val calls = mutableListOf<String>()
    override fun onCastClicked() { calls += "cast" }
    override fun onSubtitleClicked() { calls += "subtitle" }
    override fun onAudioTrackClicked() { calls += "audio" }
    override fun onVideoTrackClicked() { calls += "video" }
    override fun onDanmuSettingClicked() { calls += "danmu" }
    override fun onDanmuSettingLongClicked() { calls += "danmuLong" }
    override fun onDanmuSearchClicked() = Unit
    override fun onDanmuSearchLongClicked() = Unit
    override fun onRotateClicked() = Unit
    override fun onParamsClicked() = Unit
    override fun onInfoOsdClicked() = Unit
    override fun onBackClicked() = Unit
    override fun onLockClicked() = Unit
    override fun onParseSelected(position: Int) = Unit
    override fun onSeekStarted() = Unit
    override fun onSeekPreview(progress: Int) = Unit
    override fun onSeekFinished(progress: Int) = Unit
    override fun onSeekCancelled() = Unit
    override fun onSeekStep(dir: Int) = Unit
    override fun onSeekRelative(deltaMs: Long) = Unit
    override fun refreshSystemInfo() = Unit
    override fun hideSeekHint() = Unit
    override fun hideSlideHint() = Unit
}

private fun visibleChromeState(): PlayerUiState = PlayerUiState().apply {
    updateTopLeftVisible(true)
    updateTopRightVisible(true)
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class PlayerActionIconsPlacementTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    @Config(qualifiers = "w840dp-h1280dp-port-xxhdpi")
    fun portraitLargeScreenSpreadsActionIconsAcrossBottomBar() {
        rule.setContent {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("root"),
            ) {
                PlayerBottomBar(visibleChromeState(), NoopPlacementActions())
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val width = rule.onNodeWithTag("root").fetchSemanticsNode().size.width.toFloat()
        val castCenter = rule
            .onNodeWithContentDescription(castLabel(), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.center.x
        val videoCenter = rule
            .onNodeWithContentDescription(videoLabel(), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.center.x
        assertTrue(
            "投屏图标必须落在底部图标行左端, 实际 x=$castCenter / 屏宽=$width",
            castCenter < width * 0.35f,
        )
        assertTrue(
            "视频轨图标必须落在底部图标行右端, 实际 x=$videoCenter / 屏宽=$width",
            videoCenter > width * 0.65f,
        )
        val videoWidth = rule
            .onNodeWithContentDescription(videoLabel(), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width
        val playWidth = rule
            .onNodeWithTag(TRANSPORT_PLAY_PAUSE_TAG, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.width
        assertTrue(
            "功能按钮热区必须与底部动作行按钮等大, 实际 $videoWidth vs $playWidth",
            abs(videoWidth - playWidth) <= playWidth * 0.15f,
        )
        for (parent in listOf(hasContentDescription(videoLabel()), hasTestTag(TRANSPORT_PLAY_PAUSE_TAG))) {
            rule.onNode(hasTestTag(PLAYER_BUTTON_ICON_TAG) and hasAnyAncestor(parent), useUnmergedTree = true)
                .assertWidthIsEqualTo(40.dp)
                .assertHeightIsEqualTo(40.dp)
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h800dp-port-xhdpi")
    fun actionButtonsExposeClickAndLongClickAndAcceptTouchesOutsideTheGlyph() {
        val actions = NoopPlacementActions()
        rule.setContent { PlayerBottomBar(visibleChromeState(), actions) }
        val labels = listOf(
            R.string.common_cast,
            R.string.player_menu_subtitle,
            R.string.player_menu_danmu,
            R.string.player_menu_audio_track,
            R.string.player_menu_video_track,
        )
        for (label in labels) {
            val button = rule.onNodeWithContentDescription(rule.activity.getString(label))
                .assertHasClickAction()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
            button.performSemanticsAction(SemanticsActions.OnClick)
            if (label == R.string.player_menu_danmu) {
                button.performSemanticsAction(SemanticsActions.OnLongClick)
            } else {
                button.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnLongClick))
            }
        }
        rule.onNodeWithContentDescription(videoLabel()).performTouchInput { click(Offset(2f, centerY)) }
        rule.runOnIdle {
            assertEquals(listOf("cast", "subtitle", "danmu", "danmuLong", "audio", "video", "video"), actions.calls)
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h1280dp-port-xxhdpi")
    fun portraitLargeScreenLeavesTopBarWithoutActionIcons() {
        rule.setContent {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("root"),
            ) {
                PlayerTopBar(visibleChromeState(), NoopPlacementActions())
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        rule.onNodeWithContentDescription(castLabel(), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w1280dp-h840dp-land-xxhdpi")
    fun landscapeLargeScreenKeepsActionIconsInTopBar() {
        rule.setContent {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("root"),
            ) {
                PlayerTopBar(visibleChromeState(), NoopPlacementActions())
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        rule.onNodeWithContentDescription(castLabel(), useUnmergedTree = true)
            .assertExists().assertHasClickAction()
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    private fun castLabel(): String = rule.activity.getString(R.string.common_cast)

    private fun videoLabel(): String = rule.activity.getString(R.string.player_menu_video_track)
}
